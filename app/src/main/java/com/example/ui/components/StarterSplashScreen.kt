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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReminderStage
import com.example.ui.theme.ExamThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StarterSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = ExamThemeTokens.accentPalette
    val stageColors = ExamThemeTokens.stageColors
    val density = LocalDensity.current.density

    val cardTiltY = remember { Animatable(-48f) }
    val cardTiltX = remember { Animatable(24f) }
    val cardScale = remember { Animatable(0.55f) }
    val contentAlpha = remember { Animatable(0f) }
    val chipProgress = remember { List(4) { Animatable(0f) } }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_orbit")
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val bellWobble by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellWobble"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(1f, tween(420))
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
                    stiffness = 140f
                )
            )
        }
        launch {
            cardTiltX.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 140f
                )
            )
        }
        launch {
            delay(360L)
            chipProgress.forEachIndexed { idx, anim ->
                launch {
                    delay(idx * 130L)
                    anim.animateTo(
                        1f,
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 280f)
                    )
                }
            }
        }
        delay(2450L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(palette.heroEnd, palette.heroStart, Color(0xFF060B16)),
                    radius = 1500f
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
        // Rotating 3D-tilted orbital rings on Canvas
        Canvas(
            modifier = Modifier
                .size(340.dp)
                .graphicsLayer {
                    rotationX = 58f
                    rotationZ = orbitAngle
                    cameraDistance = 14f * density
                    alpha = contentAlpha.value * 0.65f
                }
        ) {
            val stroke = 2.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.20f),
                radius = size.minDimension * 0.48f,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = Color(0xFFFBBF24).copy(alpha = 0.85f),
                startAngle = 0f,
                sweepAngle = 72f,
                useCenter = false,
                style = Stroke(width = stroke * 2.2f, cap = StrokeCap.Round)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.minDimension * 0.35f,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = Color(0xFF60A5FA).copy(alpha = 0.8f),
                startAngle = 180f,
                sweepAngle = 64f,
                useCenter = false,
                style = Stroke(width = stroke * 2f, cap = StrokeCap.Round)
            )
        }

        // Secondary perpendicular tilted orbital dot ring
        Canvas(
            modifier = Modifier
                .size(260.dp)
                .graphicsLayer {
                    rotationY = 52f
                    rotationZ = -orbitAngle * 1.3f
                    cameraDistance = 14f * density
                    alpha = contentAlpha.value * 0.45f
                }
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = size.minDimension * 0.46f,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFF87171),
                radius = 5.dp.toPx(),
                center = Offset(size.width / 2f, size.height * 0.04f)
            )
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
                        .size(132.dp)
                        .graphicsLayer {
                            scaleX = glowPulse
                            scaleY = glowPulse
                        }
                        .clip(RoundedCornerShape(36.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.26f), Color.Transparent)
                            )
                        )
                )

                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.35f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier.size(108.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(54.dp)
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
                    translationY = (1f - contentAlpha.value) * 32f
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Study calm. Arrive on time.",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.graphicsLayer { alpha = contentAlpha.value }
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
                        color = color.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, color.copy(alpha = 0.75f)),
                        modifier = Modifier.graphicsLayer {
                            alpha = p
                            scaleX = 0.6f + 0.4f * p
                            scaleY = 0.6f + 0.4f * p
                            translationY = (1f - p) * 24f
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

        // Subtle skip hint
        Text(
            text = "Tap anywhere to continue",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.50f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .alpha(contentAlpha.value)
        )
    }
}
