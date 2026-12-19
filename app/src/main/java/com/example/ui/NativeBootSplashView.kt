package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.graphics.SweepGradient
import android.os.SystemClock
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.TextureView
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.withClip
import androidx.core.graphics.withScale
import androidx.core.graphics.withTranslation
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R
import kotlin.math.pow
import kotlin.math.sin

/**
 * Off-main-thread TextureView splash renderer:
 * Draws at a locked 60fps on a dedicated render thread so mounting ComposeView and
 * initializing Chromium WebView on the UI thread never causes any animation pause or stutter.
 */
class NativeBootSplashView(context: Context) : TextureView(context),
    TextureView.SurfaceTextureListener {

    private data class LightMote(
        val xFrac: Float,
        val startYFrac: Float,
        val speed: Float,
        val radiusDp: Float,
        val alpha: Float,
        val color: Int,
        val twinkleOffset: Float
    )

    private val density = resources.displayMetrics.density
    private val scaledDensity = resources.displayMetrics.scaledDensity

    private val colorObsidian = Color.parseColor("#04060C")
    private val colorNebula = Color.parseColor("#0B1020")
    private val colorCyan = Color.parseColor("#38BDF8")
    private val colorSimpsonsBlue = Color.parseColor("#0082C8")
    private val colorViolet = Color.parseColor("#8B5CF6")
    private val colorAmber = Color.parseColor("#FF7A18")
    private val colorGold = Color.parseColor("#F5C77E")
    private val colorLooneyYellow = Color.parseColor("#FFD84D")
    private val colorOrange = Color.parseColor("#FF5722")

    private val motes = List(28) { i ->
        val palette = intArrayOf(Color.WHITE, colorGold, colorCyan, colorAmber)
        LightMote(
            xFrac = ((i * 37 + 13) % 100) / 100f,
            startYFrac = ((i * 53 + 7) % 100) / 100f,
            speed = 0.055f + (i % 5) * 0.018f,
            radiusDp = 0.9f + (i % 4) * 0.55f,
            alpha = 0.30f + (i % 4) * 0.14f,
            color = palette[i % palette.size],
            twinkleOffset = i * 0.7f
        )
    }

    private val decodeOpts = BitmapFactory.Options().apply { inScaled = false }
    private val simpsonsRaw: Bitmap? = BitmapFactory.decodeResource(
        resources,
        R.drawable.img_simpsons_hd,
        decodeOpts
    )
    private val camaroRaw: Bitmap? = BitmapFactory.decodeResource(
        resources,
        R.drawable.img_camaro_hd,
        decodeOpts
    )

    private val looneyTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.titan_one)
    }.getOrNull()
    private val subtitleTypeface = runCatching {
        ResourcesCompat.getFont(context, R.font.plus_jakarta_sans)
    }.getOrNull()

    private val looneyTitleText = context.getString(R.string.splash_looney_title)
    private val subtitleText = context.getString(R.string.splash_subtitle)

    private val motePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flarePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val simpsonsPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
    }
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(34, 255, 255, 255)
        style = Paint.Style.FILL
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorLooneyYellow
        textSize = 26f * scaledDensity
        typeface = looneyTypeface
        setShadowLayer(8f * density, 2.5f * density, 4f * density, Color.argb(230, 0, 0, 0))
    }

    private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(180, 243, 244, 246)
        textSize = 12.5f * scaledDensity
        typeface = subtitleTypeface
        textAlign = Paint.Align.CENTER
    }

    private val simpsonsRect = RectF()
    private val simpsonsPath = Path()
    private val cardRect = RectF()
    private val cardPath = Path()
    private val arcRect = RectF()
    private val progressRect = RectF()

    private val assetLock = Any()
    private var surfaceWidth = 0
    private var surfaceHeight = 0
    private var cachedBgBitmap: Bitmap? = null
    private var simpsonsScaled: Bitmap? = null
    private var camaroScaled: Bitmap? = null
    private var titleLayout: StaticLayout? = null

    @Volatile
    private var topInset = 0

    @Volatile
    private var bottomInset = 0

    @Volatile
    private var progressPercent = 12

    @Volatile
    private var isRunning = false

    private var isDismissing = false
    private var renderThread: Thread? = null

    init {
        isOpaque = true
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.splash_camaro_patent_content_description)
        surfaceTextureListener = this

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topInset = sysBars.top
            bottomInset = sysBars.bottom
            insets
        }
    }

    fun setProgress(progress: Int) {
        progressPercent = progress.coerceIn(10, 100)
    }

    fun dismissSmoothly(onFinished: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        animate()
            .alpha(0f)
            .setDuration(350L)
            .withEndAction {
                stopRenderThread()
                onFinished()
            }
            .start()
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        prepareScaledAssets(width, height)
        startRenderThread()
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        prepareScaledAssets(width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        stopRenderThread()
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    private fun prepareScaledAssets(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        synchronized(assetLock) {
            surfaceWidth = w
            surfaceHeight = h

            // Pre-render static radial gradient background for ultra-fast blitting
            val bg = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val bgCanvas = Canvas(bg)
            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    w * 0.5f,
                    h * 0.44f,
                    maxOf(w, h) * 0.78f,
                    colorNebula,
                    colorObsidian,
                    Shader.TileMode.CLAMP
                )
            }
            bgCanvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
            cachedBgBitmap?.recycle()
            cachedBgBitmap = bg

            // Pre-scale Simpsons car image at crisp 92% width (up to 380dp) with exact 4:3 ratio
            val simpsonsW = minOf(w * 0.92f, 380f * density).toInt().coerceAtLeast(100)
            val simpsonsH = (simpsonsW * 0.75f).toInt().coerceAtLeast(75)
            simpsonsScaled?.recycle()
            simpsonsScaled = simpsonsRaw?.let {
                Bitmap.createScaledBitmap(it, simpsonsW, simpsonsH, true)
            }

            // Pre-scale Camaro blueprint at crisp 166dp x 207.5dp (4:5)
            val cardW = (166f * density).toInt().coerceAtLeast(80)
            val cardH = (cardW / 0.8f).toInt().coerceAtLeast(100)
            camaroScaled?.recycle()
            camaroScaled = camaroRaw?.let {
                Bitmap.createScaledBitmap(it, cardW, cardH, true)
            }

            val maxTitleWidth = (w - (48f * density)).toInt().coerceAtLeast(100)
            titleLayout = StaticLayout.Builder
                .obtain(looneyTitleText, 0, looneyTitleText.length, titlePaint, maxTitleWidth)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(2f * density, 1f)
                .build()
        }
    }

    private fun startRenderThread() {
        stopRenderThread()
        isRunning = true
        val startMs = SystemClock.elapsedRealtime()
        renderThread = Thread({
            while (isRunning) {
                val frameStart = SystemClock.elapsedRealtime()
                val elapsed = frameStart - startMs
                val canvas = lockCanvas()
                if (canvas != null) {
                    try {
                        synchronized(assetLock) {
                            renderFrame(canvas, elapsed)
                        }
                    } finally {
                        unlockCanvasAndPost(canvas)
                    }
                }
                val frameCost = SystemClock.elapsedRealtime() - frameStart
                val sleepMs = (16L - frameCost).coerceAtLeast(1L)
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "SplashRenderThread").apply { start() }
    }

    private fun stopRenderThread() {
        isRunning = false
        renderThread?.let { t ->
            t.interrupt()
            runCatching { t.join(250L) }
        }
        renderThread = null
    }

    override fun onDetachedFromWindow() {
        stopRenderThread()
        super.onDetachedFromWindow()
    }

    private fun renderFrame(canvas: Canvas, elapsedMs: Long) {
        val w = surfaceWidth.toFloat()
        val h = surfaceHeight.toFloat()
        if (w <= 0f || h <= 0f) return

        val tSec = elapsedMs / 1000f
        val safeTop = topInset.toFloat()
        val safeBottom = h - bottomInset.toFloat()
        val centerX = w * 0.5f

        // 1. Pre-rendered obsidian radial background
        cachedBgBitmap?.let { bg ->
            canvas.drawBitmap(bg, 0f, 0f, null)
        } ?: canvas.drawColor(colorObsidian)

        // 2. Floating metallic bokeh motes
        for (mote in motes) {
            val yFrac = (mote.startYFrac - tSec * mote.speed) % 1f
            val wrappedY = if (yFrac < 0f) yFrac + 1f else yFrac
            val swayX = sin(tSec * 1.5f + mote.twinkleOffset) * 10f * density
            val twinkle = 0.55f + 0.45f * sin(tSec * 3.0f + mote.twinkleOffset)
            motePaint.color = withAlpha(mote.color, mote.alpha * twinkle)
            canvas.drawCircle(
                w * mote.xFrac + swayX,
                h * wrappedY,
                mote.radiusDp * density,
                motePaint
            )
        }

        // Phase 1 (0..1250ms): Razor-sharp, unclipped, full-width Simpsons car image
        val simpsonsFadeIn = easeOutCubic(elapsedMs / 160f)
        val simpsonsFadeOut = if (elapsedMs < 950L) {
            1f
        } else {
            (1f - (elapsedMs - 950f) / 300f).coerceIn(0f, 1f)
        }
        val simpsonsAlpha = simpsonsFadeIn * simpsonsFadeOut

        if (simpsonsAlpha > 0.01f) {
            simpsonsScaled?.let { bmp ->
                val simpsonsCenterY = safeTop + (safeBottom - safeTop) * 0.45f
                val simpsonsW = bmp.width.toFloat()
                val simpsonsH = bmp.height.toFloat()
                val simpsonsScale = 0.95f + 0.06f * easeOutCubic(elapsedMs / 1000f)
                val cornerR = 22f * density

                val glowRadius = simpsonsW * 0.68f
                auraPaint.shader = RadialGradient(
                    centerX,
                    simpsonsCenterY,
                    glowRadius,
                    intArrayOf(
                        withAlpha(colorSimpsonsBlue, 0.34f * simpsonsAlpha),
                        withAlpha(colorLooneyYellow, 0.14f * simpsonsAlpha),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(centerX, simpsonsCenterY, glowRadius, auraPaint)

                simpsonsRect.set(
                    centerX - simpsonsW * 0.5f,
                    simpsonsCenterY - simpsonsH * 0.5f,
                    centerX + simpsonsW * 0.5f,
                    simpsonsCenterY + simpsonsH * 0.5f
                )
                simpsonsPaint.alpha = (simpsonsAlpha * 255f).toInt()

                canvas.withScale(simpsonsScale, simpsonsScale, centerX, simpsonsCenterY) {
                    simpsonsPath.reset()
                    simpsonsPath.addRoundRect(simpsonsRect, cornerR, cornerR, Path.Direction.CW)
                    withClip(simpsonsPath) {
                        drawBitmap(bmp, null, simpsonsRect, simpsonsPaint)
                    }

                    borderPaint.shader = LinearGradient(
                        simpsonsRect.left,
                        simpsonsRect.top,
                        simpsonsRect.right,
                        simpsonsRect.bottom,
                        intArrayOf(
                            withAlpha(colorCyan, 0.85f * simpsonsAlpha),
                            withAlpha(colorLooneyYellow, 0.85f * simpsonsAlpha),
                            withAlpha(colorAmber, 0.75f * simpsonsAlpha)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    drawRoundRect(simpsonsRect, cornerR, cornerR, borderPaint)
                }
            }
        }

        // Phase 2 (950ms+): PS5-style Camaro Patent + Looney Tunes Title animation
        val animMs = elapsedMs - 950L
        if (animMs > 0L) {
            val phase2Alpha = easeOutCubic(animMs / 320f)
            val flareReveal = 0.25f + 0.75f * easeOutCubic(animMs / 480f)
            val flareFade = if (animMs < 750L) 1f else (1f - (animMs - 750f) / 850f).coerceIn(0f, 1f)
            val cardScale = 0.88f + 0.12f * easeOutBack(animMs / 480f)
            val titlePop = 0.88f + 0.12f * easeOutBack(animMs / 520f)
            val lineReveal = 0.35f + 0.65f * easeOutCubic(animMs / 440f)
            val breathing = 0.78f + 0.22f * sin((animMs / 1000f) * 2.2f)
            val ringRotation = (animMs * 0.080f) % 360f
            val sheenProgress = (animMs % 1900L) / 1900f

            val centerY = safeTop + (safeBottom - safeTop) * 0.40f

            if (flareFade > 0.01f) {
                val halfSpan = w * 0.48f * flareReveal
                val startX = centerX - halfSpan
                val endX = centerX + halfSpan
                flarePaint.strokeWidth = (2.8f * flareFade + 0.6f) * density
                flarePaint.shader = LinearGradient(
                    startX,
                    centerY,
                    endX,
                    centerY,
                    intArrayOf(
                        Color.TRANSPARENT,
                        withAlpha(colorCyan, 0.85f * flareFade * phase2Alpha),
                        withAlpha(Color.WHITE, 0.95f * flareFade * phase2Alpha),
                        withAlpha(colorGold, 0.90f * flareFade * phase2Alpha),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.28f, 0.5f, 0.72f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawLine(startX, centerY, endX, centerY, flarePaint)
            }

            val auraRadius = 180f * density
            auraPaint.shader = RadialGradient(
                centerX,
                centerY,
                auraRadius,
                intArrayOf(
                    withAlpha(colorGold, 0.24f * breathing * phase2Alpha),
                    withAlpha(colorCyan, 0.14f * breathing * phase2Alpha),
                    withAlpha(colorViolet, 0.10f * breathing * phase2Alpha),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(centerX, centerY, auraRadius, auraPaint)

            val outerR = 142f * density
            val innerR = 132f * density

            arcPaint.strokeWidth = 1.8f * density
            arcPaint.shader = SweepGradient(
                centerX,
                centerY,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(colorGold, 0.88f * phase2Alpha),
                    withAlpha(Color.WHITE, phase2Alpha),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.18f, 0.34f, 0.42f)
            )
            arcRect.set(centerX - outerR, centerY - outerR, centerX + outerR, centerY + outerR)
            canvas.save()
            canvas.rotate(ringRotation, centerX, centerY)
            canvas.drawArc(arcRect, 0f, 140f, false, arcPaint)
            canvas.restore()

            arcPaint.strokeWidth = 1.5f * density
            arcPaint.shader = SweepGradient(
                centerX,
                centerY,
                intArrayOf(
                    Color.TRANSPARENT,
                    withAlpha(colorCyan, 0.80f * phase2Alpha),
                    withAlpha(colorAmber, 0.65f * phase2Alpha),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.16f, 0.30f, 0.38f)
            )
            arcRect.set(centerX - innerR, centerY - innerR, centerX + innerR, centerY + innerR)
            canvas.save()
            canvas.rotate(-ringRotation * 1.35f + 180f, centerX, centerY)
            canvas.drawArc(arcRect, 0f, 120f, false, arcPaint)
            canvas.restore()

            val cardW = (camaroScaled?.width ?: (166f * density).toInt()).toFloat()
            val cardH = (camaroScaled?.height ?: (cardW / 0.8f).toInt()).toFloat()
            val cornerR = 18f * density
            cardRect.set(
                centerX - cardW * 0.5f,
                centerY - cardH * 0.5f,
                centerX + cardW * 0.5f,
                centerY + cardH * 0.5f
            )
            bitmapPaint.alpha = (phase2Alpha * 255f).toInt()

            canvas.withScale(cardScale, cardScale, centerX, centerY) {
                cardPath.reset()
                cardPath.addRoundRect(cardRect, cornerR, cornerR, Path.Direction.CW)

                withClip(cardPath) {
                    camaroScaled?.let { bmp ->
                        drawBitmap(bmp, null, cardRect, bitmapPaint)
                    }

                    val sweepX = cardRect.left + (-0.6f + sheenProgress * 2.2f) * cardW
                    val bandW = cardW * 0.42f
                    sheenPaint.strokeWidth = bandW * 0.5f
                    sheenPaint.shader = LinearGradient(
                        sweepX,
                        cardRect.top,
                        sweepX + bandW,
                        cardRect.bottom,
                        intArrayOf(
                            Color.TRANSPARENT,
                            Color.argb((64 * phase2Alpha).toInt(), 255, 255, 255),
                            Color.TRANSPARENT
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    drawLine(
                        sweepX - bandW * 0.2f,
                        cardRect.top - 20f,
                        sweepX + bandW * 0.6f,
                        cardRect.bottom + 20f,
                        sheenPaint
                    )
                }

                borderPaint.shader = LinearGradient(
                    cardRect.left,
                    cardRect.top,
                    cardRect.right,
                    cardRect.bottom,
                    intArrayOf(
                        withAlpha(colorGold, 0.85f * phase2Alpha),
                        withAlpha(Color.WHITE, 0.45f * phase2Alpha),
                        withAlpha(colorCyan, 0.70f * phase2Alpha)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                drawRoundRect(cardRect, cornerR, cornerR, borderPaint)
            }

            val titleTop = centerY + cardH * 0.5f + 22f * density
            titlePaint.alpha = (phase2Alpha * 255f).toInt()
            titleLayout?.let { layout ->
                val layoutLeft = centerX - layout.width * 0.5f
                val layoutCenterY = titleTop + layout.height * 0.5f
                canvas.withScale(titlePop, titlePop, centerX, layoutCenterY) {
                    withTranslation(layoutLeft, titleTop) {
                        layout.draw(this)
                    }
                }

                val barHalfW = (68f * lineReveal) * density
                val barTop = titleTop + layout.height + 12f * density
                val barH = 2.2f * density
                linePaint.shader = LinearGradient(
                    centerX - barHalfW,
                    barTop,
                    centerX + barHalfW,
                    barTop,
                    intArrayOf(
                        Color.TRANSPARENT,
                        withAlpha(colorCyan, phase2Alpha),
                        withAlpha(Color.WHITE, phase2Alpha),
                        withAlpha(colorGold, phase2Alpha),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(
                    centerX - barHalfW,
                    barTop,
                    centerX + barHalfW,
                    barTop + barH,
                    barH * 0.5f,
                    barH * 0.5f,
                    linePaint
                )
            }
        }

        // Minimalist bottom progress rail
        val railMaxW = minOf(320f * density, w - 72f * density)
        val railLeft = centerX - railMaxW * 0.5f
        val railH = 3.2f * density
        val subtitleY = safeBottom - 28f * density
        val railTop = subtitleY - 22f * density

        progressRect.set(railLeft, railTop, railLeft + railMaxW, railTop + railH)
        canvas.drawRoundRect(progressRect, railH * 0.5f, railH * 0.5f, trackPaint)

        val fillW = railMaxW * (progressPercent.coerceIn(10, 100) / 100f)
        progressPaint.shader = LinearGradient(
            railLeft,
            railTop,
            railLeft + railMaxW,
            railTop,
            intArrayOf(colorCyan, colorGold, colorOrange),
            null,
            Shader.TileMode.CLAMP
        )
        progressRect.set(railLeft, railTop, railLeft + fillW, railTop + railH)
        canvas.drawRoundRect(progressRect, railH * 0.5f, railH * 0.5f, progressPaint)

        canvas.drawText(subtitleText, centerX, subtitleY, subtitlePaint)
    }

    private fun easeOutCubic(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        return 1f - (1f - c).pow(3)
    }

    private fun easeOutBack(t: Float): Float {
        val c = t.coerceIn(0f, 1f)
        val c1 = 1.70158f
        val c3 = c1 + 1f
        return 1f + c3 * (c - 1f).pow(3) + c1 * (c - 1f).pow(2)
    }

    private fun withAlpha(color: Int, alphaFrac: Float): Int {
        val a = (alphaFrac.coerceIn(0f, 1f) * 255f).toInt()
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }
}
