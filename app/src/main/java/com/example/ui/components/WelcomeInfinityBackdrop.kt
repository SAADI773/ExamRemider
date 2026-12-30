package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExamThemeTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class InfinityBokehParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val swayAmp: Float,
    val phase: Float,
    val colorSlot: Int
)

/**
 * Continuous, GPU-friendly looping infinity animation backdrop for the Welcome screen:
 * drifting aurora orbs, glowing lemniscate (∞) ribbon with dual comet trails,
 * expanding radar pulse rings, rotating orbital arcs, and twinkling upward particles.
 */
@Composable
fun WelcomeInfinityBackdrop(
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = ExamThemeTokens.accentPalette
    val stageColors = ExamThemeTokens.stageColors

    val infinite = rememberInfiniteTransition(label = "welcome_infinity_bg")

    val loopPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loop_phase"
    )

    val fastComet by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fast_comet"
    )

    val pulseWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_wave"
    )

    val particles = remember {
        List(22) { idx ->
            InfinityBokehParticle(
                xFraction = ((idx * 37 + 13) % 100) / 100f,
                yOffset = ((idx * 53 + 7) % 100) / 100f,
                speed = 0.65f + (idx % 5) * 0.22f,
                radiusDp = 2f + (idx % 4) * 1.4f,
                swayAmp = 0.018f + (idx % 3) * 0.010f,
                phase = idx * 0.85f,
                colorSlot = idx % 3
            )
        }
    }

    val infinityPath = remember { Path() }
    val trailPathA = remember { Path() }
    val trailPathB = remember { Path() }

    val primary = if (isDarkTheme) palette.darkPrimary else palette.lightPrimary
    val secondary = stageColors.accent2d
    val tertiary = stageColors.accent1d
    val alphaScale = if (isDarkTheme) 1f else 0.72f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val cx = w * 0.5f
        val cy = h * 0.38f

        // 1. Three drifting aurora glow orbs along figure-8 / elliptical paths
        val orb1 = Offset(
            x = w * (0.22f + 0.14f * cos(loopPhase)),
            y = h * (0.18f + 0.09f * sin(loopPhase * 2f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primary.copy(alpha = 0.24f * alphaScale), Color.Transparent),
                center = orb1,
                radius = minDim * 0.65f
            ),
            radius = minDim * 0.65f,
            center = orb1
        )

        val orb2 = Offset(
            x = w * (0.80f + 0.12f * sin(loopPhase)),
            y = h * (0.72f + 0.11f * cos(loopPhase * 2f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(secondary.copy(alpha = 0.20f * alphaScale), Color.Transparent),
                center = orb2,
                radius = minDim * 0.62f
            ),
            radius = minDim * 0.62f,
            center = orb2
        )

        val orb3 = Offset(
            x = w * (0.50f + 0.22f * sin(loopPhase + 1.4f)),
            y = h * (0.42f + 0.10f * cos(loopPhase + 1.4f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tertiary.copy(alpha = 0.14f * alphaScale), Color.Transparent),
                center = orb3,
                radius = minDim * 0.55f
            ),
            radius = minDim * 0.55f,
            center = orb3
        )

        // 2. Expanding concentric sonar/alert pulse rings
        for (i in 0 until 3) {
            val t = (pulseWave + i / 3f) % 1f
            val r = minDim * (0.18f + 0.72f * t)
            val ringAlpha = (1f - t) * (1f - t) * 0.18f * alphaScale
            drawCircle(
                color = primary.copy(alpha = ringAlpha),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6.dp.toPx())
            )
        }

        // 3. Slow counter-rotating dashed orbital arcs
        val deg = fastComet * 360f
        rotate(degrees = deg, pivot = Offset(cx, cy)) {
            val arcRadius = minDim * 0.44f
            drawArc(
                color = primary.copy(alpha = 0.16f * alphaScale),
                startAngle = 0f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(cx - arcRadius, cy - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f), 0f)
                )
            )
            drawArc(
                color = secondary.copy(alpha = 0.14f * alphaScale),
                startAngle = 180f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(cx - arcRadius, cy - arcRadius),
                size = Size(arcRadius * 2f, arcRadius * 2f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        rotate(degrees = -deg * 0.7f, pivot = Offset(cx, cy)) {
            val outerR = minDim * 0.56f
            drawArc(
                color = tertiary.copy(alpha = 0.11f * alphaScale),
                startAngle = 40f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - outerR, cy - outerR),
                size = Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 4. True Infinity (∞) lemniscate track + dual racing comet trails
        val ampX = minDim * 0.48f
        val ampY = minDim * 0.21f
        val baseY = h * 0.38f

        fun lemniscate(t: Float): Offset {
            val s = sin(t)
            val c = cos(t)
            val denom = 1f + s * s
            return Offset(
                x = cx + (ampX * c) / denom,
                y = baseY + (ampY * s * c) / denom
            )
        }

        infinityPath.reset()
        val steps = 96
        for (i in 0..steps) {
            val p = lemniscate((i.toFloat() / steps) * (2f * PI).toFloat())
            if (i == 0) infinityPath.moveTo(p.x, p.y) else infinityPath.lineTo(p.x, p.y)
        }
        infinityPath.close()

        // Base subtle infinity ribbon
        drawPath(
            path = infinityPath,
            brush = Brush.horizontalGradient(
                listOf(
                    primary.copy(alpha = 0.16f * alphaScale),
                    secondary.copy(alpha = 0.18f * alphaScale),
                    tertiary.copy(alpha = 0.16f * alphaScale)
                )
            ),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )

        // Glowing comet trail helper
        fun drawComet(headFraction: Float, color: Color, pathBuffer: Path) {
            val tailSpan = 0.17f
            val tailSteps = 22
            pathBuffer.reset()
            var headPos = Offset.Zero
            for (i in 0..tailSteps) {
                val frac = (headFraction - tailSpan * (1f - i.toFloat() / tailSteps) + 1f) % 1f
                val pt = lemniscate(frac * (2f * PI).toFloat())
                if (i == 0) pathBuffer.moveTo(pt.x, pt.y) else pathBuffer.lineTo(pt.x, pt.y)
                if (i == tailSteps) headPos = pt
            }
            drawPath(
                path = pathBuffer,
                color = color.copy(alpha = 0.55f * alphaScale),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Soft outer glow + bright core dot
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.65f * alphaScale), Color.Transparent),
                    center = headPos,
                    radius = 18.dp.toPx()
                ),
                radius = 18.dp.toPx(),
                center = headPos
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.90f * alphaScale),
                radius = 3.4.dp.toPx(),
                center = headPos
            )
        }

        drawComet(fastComet, primary, trailPathA)
        drawComet((fastComet + 0.5f) % 1f, secondary, trailPathB)

        // 5. Gently rising, twinkling ambient bokeh particles
        particles.forEach { p ->
            val progress = (p.yOffset - fastComet * p.speed + 10f) % 1f
            val px = (p.xFraction + p.swayAmp * sin(loopPhase * 2f + p.phase)) * w
            val py = progress * h
            val twinkle = 0.35f + 0.65f * (0.5f + 0.5f * sin(loopPhase * 3f + p.phase))
            val edgeFade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
            val tint = when (p.colorSlot) {
                0 -> primary
                1 -> secondary
                else -> tertiary
            }
            val r = p.radiusDp.dp.toPx()
            drawCircle(
                color = tint.copy(alpha = 0.28f * twinkle * edgeFade * alphaScale),
                radius = r * 1.9f,
                center = Offset(px, py)
            )
            drawCircle(
                color = tint.copy(alpha = 0.62f * twinkle * edgeFade * alphaScale),
                radius = r * 0.72f,
                center = Offset(px, py)
            )
        }
    }
}
