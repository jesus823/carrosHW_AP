package com.example.ui

import android.content.Context
import android.graphics.Color
import android.graphics.SurfaceTexture
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.MediaPlayer
import android.view.Gravity
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R

/**
 * Full-screen seamless black startup splash playing the trimmed widescreen intro video
 * (`res/raw/splash_intro.mp4`) edge-to-edge with zero border or colored flash.
 * Shows the exact extracted first frame underneath/over until hardware decoding renders
 * the first live video frame, making startup look instantaneous.
 */
class NativeBootSplashView(
    context: Context,
    private val onFirstVideoFrame: (() -> Unit)? = null
) : FrameLayout(context), TextureView.SurfaceTextureListener {

    private val density = resources.displayMetrics.density
    private val videoFrame: FrameLayout
    private val videoTextureView: TextureView
    private val firstFrameView: ImageView
    private val bottomContainer: LinearLayout
    private val progressBar: ProgressBar

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var isDismissing = false
    private var isReleased = false
    private var firstFrameNotified = false
    private var playbackStarted = false
    private var currentProgress = 12

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.app_name)
        setBackgroundColor(Color.BLACK)

        // Seamless edge-to-edge 16:9 video container (zero border, zero corner radius, zero colored backdrop)
        videoFrame = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
        }

        videoTextureView = TextureView(context).apply {
            isOpaque = true
            surfaceTextureListener = this@NativeBootSplashView
        }
        videoFrame.addView(
            videoTextureView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )

        // Exact frame 0 of splash_intro.mp4 shown instantaneously until live decoder renders frame 1
        firstFrameView = ImageView(context).apply {
            setImageResource(R.drawable.splash_first_frame)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.BLACK)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        videoFrame.addView(
            firstFrameView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )

        // Soft top & bottom black feathering so the video dissolves seamlessly into the screen
        val featherH = (28f * density).toInt().coerceAtLeast(18)
        val topFeather = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.BLACK, Color.TRANSPARENT)
            )
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val bottomFeather = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(Color.BLACK, Color.TRANSPARENT)
            )
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        videoFrame.addView(topFeather, LayoutParams(LayoutParams.MATCH_PARENT, featherH, Gravity.TOP))
        videoFrame.addView(bottomFeather, LayoutParams(LayoutParams.MATCH_PARENT, featherH, Gravity.BOTTOM))

        addView(
            videoFrame,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        )

        // Minimalist bottom progress bar + subtitle
        bottomContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            val hPad = (36f * density).toInt()
            setPadding(hPad, 0, hPad, (28f * density).toInt())
        }

        val trackBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 99f * density
            setColor(Color.argb(38, 255, 255, 255))
        }
        val fillGradient = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(
                Color.parseColor("#38BDF8"),
                Color.parseColor("#F5C77E"),
                Color.parseColor("#FF5722")
            )
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = 99f * density
        }
        val progressDrawable = LayerDrawable(
            arrayOf(
                trackBg,
                ClipDrawable(fillGradient, Gravity.START, ClipDrawable.HORIZONTAL)
            )
        ).apply {
            setId(0, android.R.id.background)
            setId(1, android.R.id.progress)
        }

        progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = currentProgress
            this.progressDrawable = progressDrawable
        }
        val barWidth = (280f * density).toInt()
        val barHeight = (3.5f * density).toInt().coerceAtLeast(3)
        bottomContainer.addView(
            progressBar,
            LinearLayout.LayoutParams(barWidth, barHeight)
        )

        val subtitleView = TextView(context).apply {
            text = context.getString(R.string.splash_subtitle)
            setTextColor(Color.argb(180, 243, 244, 246))
            textSize = 12.5f
            gravity = Gravity.CENTER
            typeface = runCatching {
                ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
            }.getOrNull()
            setPadding(0, (10f * density).toInt(), 0, 0)
        }
        bottomContainer.addView(
            subtitleView,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        addView(
            bottomContainer,
            LayoutParams(
                LayoutParams.MATCH_PARENT,
                LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            )
        )

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val hPad = (36f * density).toInt()
            bottomContainer.setPadding(
                hPad,
                0,
                hPad,
                sysBars.bottom + (26f * density).toInt()
            )
            insets
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val availableW = MeasureSpec.getSize(widthMeasureSpec)
        val availableH = MeasureSpec.getSize(heightMeasureSpec)
        if (availableW > 0 && availableH > 0) {
            // Edge-to-edge full width matching letterbox-free 720:596 splash video (nearly 2x taller than 16:9 letterboxed!)
            val maxCardH = (availableH * 0.72f).toInt().coerceAtLeast(120)
            var cardW = availableW
            var cardH = (cardW * 596) / 720
            if (cardH > maxCardH) {
                cardH = maxCardH
                cardW = (cardH * 720) / 596
            }
            val lp = videoFrame.layoutParams as LayoutParams
            if (lp.width != cardW || lp.height != cardH) {
                lp.width = cardW
                lp.height = cardH
                videoFrame.layoutParams = lp
            }
            val maxBarW = minOf((280f * density).toInt(), (availableW - (72f * density).toInt()).coerceAtLeast(120))
            val barLp = progressBar.layoutParams
            if (barLp is ViewGroup.LayoutParams && barLp.width != maxBarW) {
                barLp.width = maxBarW
                progressBar.layoutParams = barLp
            }
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    fun setProgress(progress: Int) {
        currentProgress = progress.coerceIn(10, 100)
        post {
            progressBar.progress = currentProgress
        }
    }

    fun dismissSmoothly(onFinished: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        animate()
            .alpha(0f)
            .setDuration(280L)
            .withEndAction {
                releasePlayer()
                onFinished()
            }
            .start()
    }

    private fun revealLiveVideoFrame() {
        if (firstFrameNotified) return
        firstFrameNotified = true
        post {
            firstFrameView.visibility = View.GONE
            onFirstVideoFrame?.invoke()
        }
    }

    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        startPlayback(surfaceTexture)
    }

    override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
        if (playbackStarted && !firstFrameNotified) {
            revealLiveVideoFrame()
        }
    }

    private fun startPlayback(surfaceTexture: SurfaceTexture) {
        if (isReleased || isDismissing) return
        releasePlayer()
        isReleased = false
        playbackStarted = false
        val surface = Surface(surfaceTexture)
        videoSurface = surface

        runCatching {
            val mp = MediaPlayer()
            context.resources.openRawResourceFd(R.raw.splash_intro).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setSurface(surface)
            mp.setVolume(0f, 0f)
            mp.isLooping = false
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    revealLiveVideoFrame()
                    true
                } else {
                    false
                }
            }
            mp.setOnPreparedListener { player ->
                if (!isReleased && !isDismissing) {
                    playbackStarted = true
                    runCatching { player.start() }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                releasePlayer()
                revealLiveVideoFrame()
                true
            }
            mp.prepareAsync()
            mediaPlayer = mp
        }.onFailure {
            releasePlayer()
            revealLiveVideoFrame()
        }
    }

    private fun releasePlayer() {
        isReleased = true
        playbackStarted = false
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.setSurface(null) }
            runCatching { mp.release() }
        }
        mediaPlayer = null
        videoSurface?.let { s ->
            runCatching { s.release() }
        }
        videoSurface = null
    }

    override fun onDetachedFromWindow() {
        releasePlayer()
        super.onDetachedFromWindow()
    }
}
