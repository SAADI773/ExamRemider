package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReminderStage
import com.example.ui.theme.ExamThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AmbientParticle(
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedFactor: Float,
    val alpha: Float
)

@Composable
fun StarterSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ExamThemeTokens.accentPalette
    val stageColors = ExamThemeTokens.stageColors
    val density = LocalDensity.current.density

    val cardTiltY = remember { Animatable(-62f) }
    val cardTiltX = remember { Animatable(28f) }
    val cardScale = remember { Animatable(0.45f) }
    val contentAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(38f) }
    val progressBar = remember { Animatable(0f) }
    val chipProgress = remember { List(4) { Animatable(0f) } }

    val particles = remember {
        listOf(
            AmbientParticle(0.12f, 0.18f, 2.2f, 1.0f, 0.45f),
            AmbientParticle(0.84f, 0.15f, 2.8f, 0.7f, 0.55f),
            AmbientParticle(0.24f, 0.78f, 3.0f, 1.2f, 0.35f),
            AmbientParticle(0.76f, 0.72f, 2.0f, 0.9f, 0.50f),
            AmbientParticle(0.08f, 0.52f, 1.8f, 1.4f, 0.40f),
            AmbientParticle(0.92f, 0.46f, 2.6f, 0.8f, 0.42f),
            AmbientParticle(0.38f, 0.12f, 1.7f, 1.1f, 0.38f),
            AmbientParticle(0.62f, 0.86f, 2.5f, 1.0f, 0.44f),
            AmbientParticle(0.19f, 0.36f, 1.6f, 0.6f, 0.32f),
            AmbientParticle(0.81f, 0.33f, 2.1f, 1.3f, 0.46f),
            AmbientParticle(0.48f, 0.89f, 1.9f, 0.8f, 0.36f),
            AmbientParticle(0.66f, 0.21f, 1.5f, 1.5f, 0.50f)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "driftPhase"
    )
    val radarWave1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarWave1"
    )
    val radarWave2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, delayMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarWave2"
    )
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val bellWobble by infiniteTransition.animateFloat(
        initialValue = -12f,
        targetValue = 12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellWobble"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    LaunchedEffect(Unit) {
        launch { contentAlpha.animateTo(1f, tween(420)) }
        launch { progressBar.animateTo(1f, tween(durationMillis = 2850, easing = FastOutSlowInEasing)) }
        launch {
            titleOffsetY.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 170f)
            )
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            cardTiltY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = 125f
                )
            )
        }
        launch {
            cardTiltX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 135f
                )
            )
        }
        launch {
            delay(320L)
            chipProgress.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 120L)
                    anim.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 260f)
                    )
                }
            }
        }
        delay(2950L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.heroEnd, palette.heroStart, Color(0xFF040812)),
                    radius = 1650f
                )
            )
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onFinished
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Floating ambient parallax particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEachIndexed { index, p ->
                val phase = driftPhase * p.speedFactor + index * 0.9f
                val px = size.width * p.xFraction + cos(phase) * 18.dp.toPx()
                val py = size.height * p.yFraction + sin(phase) * 24.dp.toPx()
                val twinkle = (0.55f + 0.45f * sin(phase * 2f)).coerceIn(0.2f, 1f)
                drawCircle(
                    color = Color.White.copy(alpha = p.alpha * twinkle * contentAlpha.value),
                    radius = p.radiusDp.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }

        // Expanding radar pulse waves behind emblem
        Canvas(modifier = Modifier.size(360.dp)) {
            val maxR = size.minDimension * 0.48f
            val baseR = 54.dp.toPx()
            listOf(radarWave1, radarWave2).forEach { wave ->
                val radius = baseR + (maxR - baseR) * wave
                val waveAlpha = (1f - wave) * 0.34f * contentAlpha.value
                drawCircle(
                    color = Color.White.copy(alpha = waveAlpha),
                    radius = radius,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        // Rotating 3D-tilted primary orbital ring with stage-colored arc & beacons
        Canvas(
            modifier = Modifier
                .size(340.dp)
                .graphicsLayer {
                    rotationX = 58f
                    rotationZ = orbitAngle
                    cameraDistance = 14f * density
                    alpha = contentAlpha.value * 0.78f
                }
        ) {
            val stroke = 2.dp.toPx()
            val outerR = size.minDimension * 0.48f
            drawCircle(
                color = Color.White.copy(alpha = 0.20f),
                radius = outerR,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = stageColors.accent1d.copy(alpha = 0.9f),
                startAngle = 0f,
                sweepAngle = 72f,
                useCenter = false,
                style = Stroke(width = stroke * 2.4f, cap = StrokeCap.Round)
            )
            drawArc(
                color = stageColors.accent2d.copy(alpha = 0.85f),
                startAngle = 140f,
                sweepAngle = 56f,
                useCenter = false,
                style = Stroke(width = stroke * 2f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.minDimension * 0.35f,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = Color(0xFF93C5FD).copy(alpha = 0.85f),
                startAngle = 220f,
                sweepAngle = 64f,
                useCenter = false,
                style = Stroke(width = stroke * 2.1f, cap = StrokeCap.Round)
            )
            // Orbiting beacon node
            drawCircle(
                color = stageColors.accent1d,
                radius = 5.5.dp.toPx(),
                center = Offset(size.width / 2f + outerR, size.height / 2f)
            )
        }

        // Secondary perpendicular tilted orbital dot ring
        Canvas(
            modifier = Modifier
                .size(270.dp)
                .graphicsLayer {
                    rotationY = 54f
                    rotationZ = -orbitAngle * 1.35f
                    cameraDistance = 14f * density
                    alpha = contentAlpha.value * 0.56f
                }
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.24f),
                radius = size.minDimension * 0.46f,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = stageColors.accent1h,
                radius = 5.dp.toPx(),
                center = Offset(size.width / 2f, size.height * 0.04f)
            )
            drawCircle(
                color = stageColors.accent3d,
                radius = 4.5.dp.toPx(),
                center = Offset(size.width / 2f, size.height * 0.96f)
            )
        }

        // Top-right Skip (X) button
        Surface(
            color = Color.White.copy(alpha = 0.14f),
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
        ) {
            IconButton(
                onClick = onFinished,
                modifier = Modifier.testTag("splash_close_x_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Skip intro animation",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center 3D Floating Emblem Card + Brand Copy
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .graphicsLayer {
                        rotationY = cardTiltY.value
                        rotationX = cardTiltX.value
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        cameraDistance = 16f * density
                        alpha = contentAlpha.value
                    }
            ) {
                // Soft aura glow behind emblem
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .graphicsLayer {
                            scaleX = glowPulse
                            scaleY = glowPulse
                        }
                        .clip(RoundedCornerShape(40.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.15f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.38f)),
                    shadowElevation = 20.dp,
                    modifier = Modifier.size(112.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Diagonal specular shimmer sweep
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val startX = shimmerShift * size.width
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.24f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - 40.dp.toPx(), 0f),
                                    end = Offset(startX + 40.dp.toPx(), size.height)
                                ),
                                cornerRadius = CornerRadius(32.dp.toPx(), 32.dp.toPx()),
                                size = Size(size.width, size.height)
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(56.dp)
                                .graphicsLayer { rotationZ = bellWobble }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                modifier = Modifier.graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = titleOffsetY.value
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Study calm. Arrive on time.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = titleOffsetY.value * 0.6f
                }
            )

            Spacer(modifier = Modifier.height(26.dp))

            // 4 staggered reminder beacons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val beacons = listOf(
                    ReminderStage.THREE_DAYS to stageColors.accent3d,
                    ReminderStage.TWO_DAYS to stageColors.accent2d,
                    ReminderStage.ONE_DAY to stageColors.accent1d,
                    ReminderStage.ONE_HOUR to stageColors.accent1h
                )
                beacons.forEachIndexed { idx, (stage, color) ->
                    val p = chipProgress[idx].value
                    Surface(
                        color = color.copy(alpha = 0.28f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.82f)),
                        modifier = Modifier.graphicsLayer {
                            alpha = p
                            scaleX = 0.55f + 0.45f * p
                            scaleY = 0.55f + 0.45f * p
                            translationY = (1f - p) * 26f
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text(
                                text = stage.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Bottom loading progress bar + subtle skip hint
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .alpha(contentAlpha.value)
        ) {
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressBar.value.coerceIn(0f, 1f))
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    stageColors.accent3d,
                                    stageColors.accent2d,
                                    stageColors.accent1d,
                                    stageColors.accent1h
                                )
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Tap anywhere or × to continue",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.55f)
            )
        }
    }
}
