package com.example.ui

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.media.MediaPlayer
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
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
 * Full-screen seamless black startup splash playing the letterbox-free 720x596 intro video
 * (`res/raw/splash_intro.mp4`, Constrained Baseline, zero B-frames, 1s GOP) on a dedicated
 * hardware-overlay [SurfaceView] so Chromium/Compose initialization underneath never stalls
 * or drops video frames.
 */
class NativeBootSplashView(
    context: Context,
    private val onFirstVideoFrame: (() -> Unit)? = null
) : FrameLayout(context), SurfaceHolder.Callback {

    private val density = resources.displayMetrics.density
    private val videoFrame: FrameLayout
    private val videoSurfaceView: SurfaceView
    private val firstFrameView: ImageView
    private val topFeather: View
    private val bottomFeather: View
    private val bottomContainer: LinearLayout
    private val progressBar: ProgressBar
    private val fadeCurtainView: View

    private var mediaPlayer: MediaPlayer? = null
    private var activeHolder: SurfaceHolder? = null
    private var isDismissing = false
    private var isReleased = false
    private var firstFrameNotified = false
    private var currentProgress = 12

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.app_name)
        setBackgroundColor(Color.BLACK)

        // Dedicated hardware-overlay SurfaceView avoids RenderThread/UI jank while WebView boots
        videoFrame = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
        }

        videoSurfaceView = SurfaceView(context).apply {
            setZOrderOnTop(false)
            setZOrderMediaOverlay(false)
            holder.setFormat(PixelFormat.OPAQUE)
            holder.addCallback(this@NativeBootSplashView)
        }
        videoFrame.addView(
            videoSurfaceView,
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
        topFeather = View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.BLACK, Color.TRANSPARENT)
            )
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        bottomFeather = View(context).apply {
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

        // Black curtain used exclusively during exit so SurfaceView never pops during alpha fade
        fadeCurtainView = View(context).apply {
            setBackgroundColor(Color.BLACK)
            alpha = 0f
            visibility = View.GONE
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        addView(
            fadeCurtainView,
            LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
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
        // Step 1: fade a black curtain over the SurfaceView plane
        fadeCurtainView.alpha = 0f
        fadeCurtainView.visibility = View.VISIBLE
        fadeCurtainView.animate()
            .alpha(1f)
            .setDuration(170L)
            .withEndAction {
                // Step 2: tear down SurfaceView hole cleanly while fully black, then fade into app
                releasePlayer()
                videoSurfaceView.visibility = View.GONE
                firstFrameView.visibility = View.GONE
                topFeather.visibility = View.GONE
                bottomFeather.visibility = View.GONE
                bottomContainer.visibility = View.GONE
                animate()
                    .alpha(0f)
                    .setDuration(220L)
                    .withEndAction {
                        onFinished()
                    }
                    .start()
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

    override fun surfaceCreated(holder: SurfaceHolder) {
        activeHolder = holder
        startPlayback(holder)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        activeHolder = holder
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        if (activeHolder == holder) {
            activeHolder = null
        }
        releasePlayer()
    }

    private fun startPlayback(holder: SurfaceHolder) {
        if (isDismissing) return
        releasePlayer()
        isReleased = false

        runCatching {
            val mp = MediaPlayer()
            context.resources.openRawResourceFd(R.raw.splash_intro).use { afd ->
                mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            }
            mp.setDisplay(holder)
            mp.setScreenOnWhilePlaying(true)
            mp.setVolume(0f, 0f)
            mp.isLooping = false
            mp.setVideoScalingMode(MediaPlayer.VIDEO_SCALING_MODE_SCALE_TO_FIT)
            mp.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                    revealLiveVideoFrame()
                    true
                } else {
                    false
                }
            }
            mp.setOnPreparedListener { player ->
                if (!isReleased && !isDismissing && activeHolder != null) {
                    runCatching {
                        player.start()
                        // Safety reveal in case a vendor ROM omits MEDIA_INFO_VIDEO_RENDERING_START
                        postDelayed({ revealLiveVideoFrame() }, 220L)
                    }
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
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.setDisplay(null) }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    override fun onDetachedFromWindow() {
        releasePlayer()
        super.onDetachedFromWindow()
    }
}
