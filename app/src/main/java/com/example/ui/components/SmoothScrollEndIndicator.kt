package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Coordinates elastic rubber-band overscroll feedback and bottom-reached pulse animations
 * across scrollable lists and pages.
 */
@Stable
class EndBounceController internal constructor() {
    internal val offsetY = Animatable(0f)
    var bottomPulseTick by mutableIntStateOf(0)
        internal set
    var isPullingBottom by mutableIntStateOf(0)
        internal set

    internal fun bumpBottomPulse() {
        bottomPulseTick += 1
    }
}

@Composable
fun rememberEndBounceController(): EndBounceController = remember { EndBounceController() }

/**
 * Tracks whether a [LazyListState] has reached its maximum vertical scroll offset.
 * Uses [derivedStateOf] to prevent unnecessary recompositions during 60fps flings.
 */
@Composable
fun rememberIsAtScrollEnd(state: LazyListState): State<Boolean> = remember(state) {
    derivedStateOf { !state.canScrollForward }
}

/**
 * Tracks whether a [ScrollState] has reached its maximum vertical scroll offset.
 */
@Composable
fun rememberIsAtScrollEnd(state: ScrollState): State<Boolean> = remember(state) {
    derivedStateOf { !state.canScrollForward }
}

/**
 * Applies smooth elastic rubber-band bounce physics when the user drags or flings past
 * the top or bottom scroll boundary, and signals [controller.bottomPulseTick] when hitting
 * the maximum bottom scroll so [EndOfPageFooter] animates clearly.
 */
fun Modifier.smoothEndBounceOverscroll(
    controller: EndBounceController,
    maxOverscrollDp: Float = 42f
): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val maxPx = with(LocalDensity.current) { maxOverscrollDp.dp.toPx() }
    val triggerThresholdPx = with(LocalDensity.current) { 10.dp.toPx() }

    val connection = remember(controller, maxPx, triggerThresholdPx) {
        var accumulatedBottomPull = 0f
        var pulsedThisDrag = false

        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val current = controller.offsetY.value
                // When user reverses direction, smoothly unwind any active overscroll first
                if (current != 0f && source == NestedScrollSource.UserInput) {
                    val sameDirection = (current > 0f && available.y > 0f) || (current < 0f && available.y < 0f)
                    if (!sameDirection) {
                        val consumedY = if (abs(available.y) >= abs(current)) -current else available.y
                        val next = current + consumedY
                        scope.launch { controller.offsetY.snapTo(next) }
                        return Offset(0f, consumedY)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y != 0f) {
                    val raw = controller.offsetY.value + available.y * 0.42f
                    val damped = (tanh(raw / (maxPx * 1.35f)) * maxPx).coerceIn(-maxPx, maxPx)
                    scope.launch { controller.offsetY.snapTo(damped) }

                    // Detect pulling past the bottom boundary (negative Y = scrolling down further)
                    if (available.y < 0f) {
                        accumulatedBottomPull += abs(available.y)
                        controller.isPullingBottom = 1
                        if (!pulsedThisDrag && accumulatedBottomPull >= triggerThresholdPx) {
                            pulsedThisDrag = true
                            controller.bumpBottomPulse()
                            if (source == NestedScrollSource.UserInput) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (available.y < -180f) {
                    // Momentum reached the bottom end — brief elastic dip + spring rebound
                    controller.bumpBottomPulse()
                    val dip = -(abs(available.y) / 90f).coerceIn(8f, maxPx * 0.65f)
                    controller.offsetY.animateTo(
                        targetValue = dip,
                        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                    )
                } else if (available.y > 180f) {
                    val bump = (abs(available.y) / 90f).coerceIn(8f, maxPx * 0.65f)
                    controller.offsetY.animateTo(
                        targetValue = bump,
                        animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)
                    )
                }
                accumulatedBottomPull = 0f
                pulsedThisDrag = false
                controller.isPullingBottom = 0
                controller.offsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
                return available
            }
        }
    }

    this
        .nestedScroll(connection)
        .graphicsLayer {
            translationY = controller.offsetY.value
        }
}

/**
 * Animated end-of-page landmark displayed at the bottom of every scrollable screen.
 * Clearly communicates "no more content below" with expanding hairline dividers,
 * a spring-popping badge, breathing dots, and a gentle shimmer sweep when the user
 * hits maximum scroll or pulls past the bottom edge.
 */
@Composable
fun EndOfPageFooter(
    isAtEnd: Boolean,
    endPulseTick: Int = 0,
    title: String = "You've reached the end",
    subtitle: String = "No more content below",
    onScrollToTop: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val popScale = remember { Animatable(1f) }
    val shimmerSweep = remember { Animatable(-0.6f) }

    // Trigger spring bounce & light sweep whenever the user hits or pulls past the bottom edge
    LaunchedEffect(isAtEnd, endPulseTick) {
        if (isAtEnd || endPulseTick > 0) {
            launch {
                popScale.snapTo(0.92f)
                popScale.animateTo(
                    targetValue = 1.045f,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                )
                popScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            }
            launch {
                shimmerSweep.snapTo(-0.5f)
                shimmerSweep.animateTo(
                    targetValue = 1.6f,
                    animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    val dividerProgress by animateFloatAsState(
        targetValue = if (isAtEnd) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "end_divider_width"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isAtEnd) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(320),
        label = "end_badge_bg"
    )
    val badgeBorder by animateColorAsState(
        targetValue = if (isAtEnd) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(320),
        label = "end_badge_border"
    )
    val contentTint by animateColorAsState(
        targetValue = if (isAtEnd) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(320),
        label = "end_badge_tint"
    )

    val infinite = rememberInfiniteTransition(label = "end_dots_pulse")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200),
            repeatMode = RepeatMode.Restart
        ),
        label = "end_dots_phase"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp)
            .testTag("end_of_page_indicator"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Expanding gradient lines flanking the end badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.5.dp)
                    .graphicsLayer {
                        scaleX = dividerProgress
                        alpha = 0.35f + 0.65f * dividerProgress
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isAtEnd) 0.55f else 0.25f)
                            )
                        )
                    )
            )

            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, badgeBorder),
                onClick = { onScrollToTop?.invoke() },
                enabled = onScrollToTop != null,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = popScale.value
                        scaleY = popScale.value
                    }
            ) {
                Box(modifier = Modifier.clip(RoundedCornerShape(999.dp))) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = if (isAtEnd && onScrollToTop != null) {
                                Icons.Rounded.KeyboardDoubleArrowUp
                            } else {
                                Icons.Rounded.DoneAll
                            },
                            contentDescription = null,
                            tint = if (isAtEnd) MaterialTheme.colorScheme.primary else contentTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = contentTint,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }

                    // Shimmer light sweep across the pill when reaching the end
                    if (shimmerSweep.value in -0.45f..1.55f) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val cx = shimmerSweep.value * size.width
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.32f),
                                        Color.Transparent
                                    ),
                                    start = Offset(cx - 42.dp.toPx(), 0f),
                                    end = Offset(cx + 42.dp.toPx(), size.height)
                                )
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.5.dp)
                    .graphicsLayer {
                        scaleX = dividerProgress
                        alpha = 0.35f + 0.65f * dividerProgress
                    }
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isAtEnd) 0.55f else 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // Animated breathing dots + subtitle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { idx ->
                val wave = if (isAtEnd) 0.5f + 0.5f * sin(phase - idx * 0.9f) else 0.25f
                Box(
                    modifier = Modifier
                        .size((5f + 2f * wave).dp)
                        .graphicsLayer {
                            translationY = if (isAtEnd) -wave * 3f else 0f
                            alpha = 0.35f + 0.65f * wave
                        }
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
            Spacer(modifier = Modifier.width(2.dp))
            Text(
                text = if (onScrollToTop != null && isAtEnd) "$subtitle · Tap to top" else subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isAtEnd) 0.95f else 0.72f),
                textAlign = TextAlign.Center
            )
        }
    }
}
