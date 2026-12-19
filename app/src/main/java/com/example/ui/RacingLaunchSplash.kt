package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.BlueprintGold
import com.example.ui.theme.DeepNebula
import com.example.ui.theme.LooneyYellow
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.Ps5Cyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.SilverChrome
import com.example.ui.theme.TitanOneFontFamily
import com.example.ui.theme.WarmAmber
import kotlin.math.pow
import kotlin.math.sin

private data class LightMote(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val radiusDp: Float,
    val alpha: Float,
    val color: Color,
    val twinkleOffset: Float
)

private val BOOT_MOTES = List(28) { i ->
    val palette = listOf(Color.White, BlueprintGold, Ps5Cyan, WarmAmber)
    LightMote(
        xFrac = ((i * 37 + 13) % 100) / 100f,
        startYFrac = ((i * 53 + 7) % 100) / 100f,
        speed = 0.055f + (i % 5) * 0.018f,
        radiusDp = 0.9f + (i % 4) * 0.55f,
        alpha = 0.28f + (i % 4) * 0.14f,
        color = palette[i % palette.size],
        twinkleOffset = i * 0.7f
    )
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

@Composable
fun RacingLaunchSplash(
    loadingProgress: Int
) {
    // VSync-driven timeline immune to system animation scale and free of delay() jitter
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var startNs = 0L
        while (true) {
            withFrameNanos { frameTimeNs ->
                if (startNs == 0L) {
                    startNs = frameTimeNs
                }
                elapsedMs = (frameTimeNs - startNs) / 1_000_000L
            }
        }
    }

    val tSec = elapsedMs / 1000f
    val flareReveal = 0.18f + 0.82f * easeOutCubic(elapsedMs / 500f)
    val flareFade = if (elapsedMs < 700L) 1f else (1f - (elapsedMs - 700f) / 850f).coerceIn(0f, 1f)
    val cardAlpha = 0.86f + 0.14f * easeOutCubic(elapsedMs / 200f)
    val cardScale = 0.90f + 0.10f * easeOutBack(elapsedMs / 460f)
    val titleAlpha = 0.80f + 0.20f * easeOutCubic(elapsedMs / 240f)
    val titlePop = 0.90f + 0.10f * easeOutBack(elapsedMs / 500f)
    val lineReveal = 0.42f + 0.58f * easeOutCubic(elapsedMs / 420f)
    val breathing = 0.78f + 0.22f * sin(tSec * 2.2f)
    val ringRotation = (elapsedMs * 0.065f) % 360f
    val sheenProgress = (elapsedMs % 2000L) / 2000f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(DeepNebula, ObsidianVoid),
                    radius = 1600f
                )
            )
            .testTag("launch_splash_overlay")
    ) {
        // 1. PS5-Style Volumetric Atmosphere, Floating Light Motes & Anamorphic Lens Flare
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ps5_boot_canvas")
        ) {
            val center = Offset(size.width * 0.5f, size.height * 0.41f)

            BOOT_MOTES.forEach { mote ->
                val yFrac = (mote.startYFrac - tSec * mote.speed) % 1f
                val wrappedY = if (yFrac < 0f) yFrac + 1f else yFrac
                val swayX = sin(tSec * 1.5f + mote.twinkleOffset) * 10.dp.toPx()
                val twinkle = 0.55f + 0.45f * sin(tSec * 3.0f + mote.twinkleOffset)
                drawCircle(
                    color = mote.color.copy(alpha = mote.alpha * twinkle),
                    radius = mote.radiusDp.dp.toPx(),
                    center = Offset(
                        x = size.width * mote.xFrac + swayX,
                        y = size.height * wrappedY
                    )
                )
            }

            if (flareFade > 0.01f) {
                val halfSpan = size.width * 0.48f * flareReveal
                val startX = center.x - halfSpan
                val endX = center.x + halfSpan
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Ps5Cyan.copy(alpha = 0.85f * flareFade),
                            Color.White.copy(alpha = 0.95f * flareFade),
                            BlueprintGold.copy(alpha = 0.90f * flareFade),
                            Color.Transparent
                        ),
                        startX = startX,
                        endX = endX
                    ),
                    start = Offset(startX, center.y),
                    end = Offset(endX, center.y),
                    strokeWidth = (2.8f * flareFade + 0.6f).dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // 2. Single-pass Center Showcase & Looney Tunes Title (no BoxWithConstraints subcomposition delay)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Blueprint Card + Centered Aura & Rotating Orbital Light Rings
                Box(
                    modifier = Modifier.size(296.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width * 0.5f, size.height * 0.5f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BlueprintGold.copy(alpha = 0.24f * breathing * cardAlpha),
                                    Ps5Cyan.copy(alpha = 0.14f * breathing * cardAlpha),
                                    NeonViolet.copy(alpha = 0.10f * breathing * cardAlpha),
                                    Color.Transparent
                                ),
                                center = center,
                                radius = size.minDimension * 0.62f
                            ),
                            radius = size.minDimension * 0.62f,
                            center = center
                        )

                        val outerRadius = size.minDimension * 0.475f
                        val innerRadius = size.minDimension * 0.44f
                        val arcStroke = 1.6.dp.toPx()

                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    BlueprintGold.copy(alpha = 0.85f * cardAlpha),
                                    Color.White.copy(alpha = 0.95f * cardAlpha),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = ringRotation,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                            size = Size(outerRadius * 2f, outerRadius * 2f),
                            style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                        )

                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Ps5Cyan.copy(alpha = 0.78f * cardAlpha),
                                    WarmAmber.copy(alpha = 0.62f * cardAlpha),
                                    Color.Transparent
                                ),
                                center = center
                            ),
                            startAngle = -ringRotation * 1.35f + 180f,
                            sweepAngle = 120f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                            size = Size(innerRadius * 2f, innerRadius * 2f),
                            style = Stroke(width = arcStroke * 0.85f, cap = StrokeCap.Round)
                        )
                    }

                    // Framed 4:5 Camaro U.S. Patent Blueprint with Diagonal Glass Sheen Sweep
                    Box(
                        modifier = Modifier
                            .width(164.dp)
                            .aspectRatio(0.8f)
                            .graphicsLayer {
                                scaleX = cardScale
                                scaleY = cardScale
                                alpha = cardAlpha
                            }
                            .clip(RoundedCornerShape(18.dp))
                            .border(
                                width = 1.4.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        BlueprintGold.copy(alpha = 0.85f),
                                        Color.White.copy(alpha = 0.45f),
                                        Ps5Cyan.copy(alpha = 0.7f)
                                    )
                                ),
                                shape = RoundedCornerShape(18.dp)
                            )
                            .testTag("splash_camaro_blueprint")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_splash_camaro_patent),
                            contentDescription = stringResource(R.string.splash_camaro_patent_content_description),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )

                        // Diagonal metallic glass sheen sweep
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sweepX = (-0.6f + sheenProgress * 2.2f) * size.width
                            val bandW = size.width * 0.42f
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sweepX, 0f),
                                    end = Offset(sweepX + bandW, size.height)
                                ),
                                start = Offset(sweepX - bandW * 0.2f, -20f),
                                end = Offset(sweepX + bandW * 0.6f, size.height + 20f),
                                strokeWidth = bandW * 0.5f
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Classic Looney Tunes Catchphrase Title
                Text(
                    text = stringResource(R.string.splash_looney_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = TitanOneFontFamily,
                        fontSize = 26.sp,
                        lineHeight = 32.sp,
                        letterSpacing = 0.6.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.9f),
                            offset = Offset(3f, 5f),
                            blurRadius = 8f
                        )
                    ),
                    color = LooneyYellow,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .graphicsLayer {
                            alpha = titleAlpha
                            scaleX = titlePop
                            scaleY = titlePop
                        }
                        .testTag("splash_looney_title_text")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Glowing Center-Out Hairline Accent Bar
                Box(
                    modifier = Modifier
                        .width((136f * lineReveal).dp)
                        .height(2.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Ps5Cyan,
                                    Color.White,
                                    BlueprintGold,
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // 3. Minimalist Bottom Progress Rail
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 36.dp, vertical = 28.dp)
                    .graphicsLayer {
                        alpha = titleAlpha
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val visualFraction = (loadingProgress.coerceIn(10, 100)) / 100f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(visualFraction)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Ps5Cyan, BlueprintGold, RacingOrange)
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.splash_subtitle),
                    style = MaterialTheme.typography.labelMedium,
                    color = SilverChrome.copy(alpha = 0.65f)
                )
            }
        }
    }
}
