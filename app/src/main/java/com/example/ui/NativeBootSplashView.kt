package com.example.ui

import android.content.Context
import android.graphics.Color
import android.graphics.Outline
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
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R

/**
 * Full-screen obsidian startup splash playing the trimmed widescreen intro video
 * (`res/raw/splash_intro.mp4`) in a sleek 16:9 cinema frame with a minimalist
 * bottom progress rail while Compose and WebView load smoothly underneath.
 */
class NativeBootSplashView(context: Context) : FrameLayout(context),
    TextureView.SurfaceTextureListener {

    private val density = resources.displayMetrics.density
    private val videoTextureView: TextureView
    private val videoFrame: FrameLayout
    private val bottomContainer: LinearLayout
    private val progressBar: ProgressBar

    private var mediaPlayer: MediaPlayer? = null
    private var videoSurface: Surface? = null
    private var isDismissing = false
    private var isReleased = false
    private var currentProgress = 12

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.app_name)

        // Deep obsidian radial backdrop matching the app launch theme
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            colors = intArrayOf(
                Color.parseColor("#0B1020"),
                Color.parseColor("#04060C")
            )
            gradientRadius = 1100f * density
            setGradientCenter(0.5f, 0.45f)
        }

        // Subtle glowing outer border frame sized dynamically to 16:9
        val frameCornerPx = 18f * density
        videoFrame = FrameLayout(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    Color.parseColor("#CC38BDF8"),
                    Color.parseColor("#99FFFFFF"),
                    Color.parseColor("#CCF5C77E")
                )
            ).apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = frameCornerPx
            }
            val borderPad = (1.8f * density).toInt().coerceAtLeast(2)
            setPadding(borderPad, borderPad, borderPad, borderPad)
            elevation = 16f * density
        }

        // Inner rounded TextureView for crisp hardware-accelerated video playback
        val innerCornerPx = 16.5f * density
        videoTextureView = TextureView(context).apply {
            isOpaque = false
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, innerCornerPx)
                }
            }
            clipToOutline = true
            surfaceTextureListener = this@NativeBootSplashView
        }
        videoFrame.addView(
            videoTextureView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        )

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
            setColor(Color.argb(36, 255, 255, 255))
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
            val sideMargin = (14f * density).toInt()
            val maxCardW = (availableW - sideMargin * 2).coerceAtLeast(160)
            val maxCardH = (availableH * 0.62f).toInt().coerceAtLeast(90)
            var cardW = maxCardW
            var cardH = (cardW * 9) / 16
            if (cardH > maxCardH) {
                cardH = maxCardH
                cardW = (cardH * 16) / 9
            }
            val lp = videoFrame.layoutParams as LayoutParams
            if (lp.width != cardW || lp.height != cardH) {
                lp.width = cardW
                lp.height = cardH
                lp.bottomMargin = (18f * density).toInt()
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
            .setDuration(320L)
            .withEndAction {
                releasePlayer()
                onFinished()
            }
            .start()
    }

    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
        startPlayback(surfaceTexture)
    }

    override fun onSurfaceTextureSizeChanged(surfaceTexture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
        releasePlayer()
        return true
    }

    override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit

    private fun startPlayback(surfaceTexture: SurfaceTexture) {
        if (isReleased || isDismissing) return
        releasePlayer()
        isReleased = false
        val surface = Surface(surfaceTexture)
        videoSurface = surface

        runCatching {
            val mp = MediaPlayer()
            context.resources.openRawResourceFd(R.raw.splash_intro).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setSurface(surface)
            mp.setVolume(0f, 0f)
            mp.isLooping = true
            mp.setOnPreparedListener { player ->
                if (!isReleased && !isDismissing) {
                    runCatching { player.start() }
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                releasePlayer()
                true
            }
            mp.prepareAsync()
            mediaPlayer = mp
        }.onFailure {
            releasePlayer()
        }
    }

    private fun releasePlayer() {
        isReleased = true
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
