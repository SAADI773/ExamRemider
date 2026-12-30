package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ExamThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private fun messagesForRoute(routeKey: String): List<String> = when {
    routeKey == "welcome" -> listOf(
        "Welcome to Exam Reminder! Ready to get organized?",
        "Tap Explore Demo Account to preview sample exams right away.",
        "Tap Create New Account to save your real exam schedule.",
        "Use the top-right toggle to switch between Day and Night."
    )
    routeKey == "exams" -> listOf(
        "This is your Dashboard — your next exam countdown lives at the top.",
        "Check the 7-Day Exam Load chart to spot busy study days.",
        "Tap any day in the Next 7 Days strip to filter your exams.",
        "Open the top-left menu sidebar to browse upcoming exams or add a new one.",
        "Tap a card to view room, seat, notes, and reminder switches."
    )
    routeKey == "alerts" -> listOf(
        "Alerts shows every 3d, 2d, 1d, and 1h reminder in time order.",
        "Use the switches here to mute or enable any individual reminder.",
        "Tap Test Alert to preview how notifications appear on your phone.",
        "Make sure Exact Alarm Timing is enabled so alerts ring on time."
    )
    routeKey == "todo" -> listOf(
        "This is your To-Do List — keep daily study goals simple and clear.",
        "Type a task in the quick bar above or tap Details to set priority.",
        "Filter between All, Active, and Done tasks anytime.",
        "Deleted a task by mistake? Tap Undo in the snackbar right away."
    )
    routeKey == "folders" -> listOf(
        "Welcome to Study Folders — group your materials by subject.",
        "Tap New to create a folder for each exam or course.",
        "Inside any folder you can save Notes, Formulas, Links, and Checklists.",
        "Web links validate automatically and open safely in your browser."
    )
    routeKey == "settings" -> listOf(
        "In Settings you can switch Day, Night, or Auto theme modes.",
        "Pick from 6 dynamic color palettes to tint the whole app.",
        "Check Alert Delivery Health to keep notifications working smoothly.",
        "You can turn me on or off anytime using the Study Cat switch here."
    )
    routeKey.startsWith("exam_detail") -> listOf(
        "Exam Detail keeps your room, seat, and notes together in one spot.",
        "Toggle 3d, 2d, 1d, or 1h reminders individually with exact ring times.",
        "Tap Edit to change details, or Mark Complete when the exam is done."
    )
    routeKey.startsWith("add_edit") -> listOf(
        "Add your exam title, subject, date, and start time here.",
        "Preview all four alert times before tapping Save."
    )
    else -> listOf(
        "Tap me anytime for a helpful tip about this page.",
        "Stay steady — small review sessions add up fast."
    )
}

/**
 * Full-screen non-blocking overlay featuring Mochi, a kawaii anime cat that roams freely
 * across the entire screen and pops up route-specific English tips straight from her mouth.
 * Only the cat sprite itself handles taps so the UI behind stays responsive.
 */
@Composable
fun RunningAnimeCatOverlay(
    enabled: Boolean,
    routeKey: String = "exams",
    bottomPadding: Dp = 12.dp,
    dynamicMessage: String? = null,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isDark = ExamThemeTokens.isDark
    val palette = ExamThemeTokens.accentPalette
    val scarfColor = if (isDark) palette.darkPrimary else palette.lightPrimary
    val bellGold = Color(0xFFFFCA4F)

    val messagePool = remember(routeKey, dynamicMessage) {
        val routeTips = messagesForRoute(routeKey)
        if (!dynamicMessage.isNullOrBlank()) {
            buildList {
                add(dynamicMessage)
                addAll(routeTips)
            }
        } else {
            routeTips
        }
    }

    var facingRight by remember { mutableStateOf(true) }
    var isRunning by remember { mutableStateOf(true) }
    var showBubble by remember { mutableStateOf(false) }
    var messageIndex by remember(routeKey) { mutableIntStateOf(0) }
    var tapToken by remember { mutableIntStateOf(0) }

    // Briefly introduce each newly opened page in English
    LaunchedEffect(routeKey, enabled) {
        if (enabled) {
            delay(450L)
            messageIndex = 0
            showBubble = true
            delay(2800L)
            showBubble = false
        }
    }

    val xFraction = remember { Animatable(0.10f) }
    val yFraction = remember { Animatable(0.78f) }
    val hopOffset = remember { Animatable(0f) }

    // High-FPS continuous animations for gait, tail, ears, scarf, and natural eye blinks
    val infinite = rememberInfiniteTransition(label = "anime_cat_loop")
    val runCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 460, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cat_run_cycle"
    )
    val slowWave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cat_tail_wave"
    )
    val blinkClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cat_blink_clock"
    )
    val isBlinking = blinkClock > 0.93f

    // Full-screen 2D patrol waypoints visiting corners, top, center, sides, and bottom!
    val waypoints = remember {
        listOf(
            0.84f to 0.72f,
            0.14f to 0.34f,
            0.80f to 0.16f,
            0.46f to 0.50f,
            0.10f to 0.84f,
            0.78f to 0.44f,
            0.22f to 0.18f,
            0.86f to 0.88f,
            0.40f to 0.28f,
            0.12f to 0.60f
        )
    }

    LaunchedEffect(enabled) {
        var wpIndex = 0
        while (true) {
            val (targetX, targetY) = waypoints[wpIndex % waypoints.size]
            facingRight = targetX >= xFraction.value
            isRunning = true

            val dx = targetX - xFraction.value
            val dy = targetY - yFraction.value
            val dist = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(0.18f)
            val travelMs = (dist * 3900f).toInt().coerceIn(1900, 4200)

            // Move smoothly along X and Y across the full viewport simultaneously
            val jobX = launch {
                xFraction.animateTo(
                    targetValue = targetX,
                    animationSpec = tween(durationMillis = travelMs, easing = FastOutSlowInEasing)
                )
            }
            val jobY = launch {
                yFraction.animateTo(
                    targetValue = targetY,
                    animationSpec = tween(durationMillis = travelMs, easing = FastOutSlowInEasing)
                )
            }
            jobX.join()
            jobY.join()

            // Pause at the spot and pop up a friendly message from her mouth
            isRunning = false
            messageIndex = (messageIndex + 1) % messagePool.size
            showBubble = true
            delay(2700L)
            showBubble = false
            delay(450L)

            wpIndex += 1
        }
    }

    // Auto-hide speech bubble shortly after manual taps if not already changed
    LaunchedEffect(tapToken) {
        if (tapToken > 0) {
            showBubble = true
            delay(2900L)
            showBubble = false
        }
    }

    val catWidth = 68.dp
    val catHeight = 62.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 8.dp, bottom = bottomPadding)
    ) {
        val maxW = maxWidth
        val maxH = maxHeight
        val usableWidthPx = with(density) { (maxW - catWidth).coerceAtLeast(1.dp).toPx() }
        val usableHeightPx = with(density) { (maxH - catHeight).coerceAtLeast(1.dp).toPx() }
        val catXPx = (xFraction.value * usableWidthPx).roundToInt()
        val catYPx = (yFraction.value * usableHeightPx).roundToInt()
        val hopYPx = with(density) { hopOffset.value.dp.toPx() }.roundToInt()

        val nearRightEdge = xFraction.value > 0.56f
        val nearTopEdge = yFraction.value < 0.24f
        val currentMessage = messagePool[messageIndex % messagePool.size]

        // Speech bubble positioned directly above (or below when near top!) Mochi's mouth
        val bubbleWidth = 178.dp
        val bubbleOffsetXPx = with(density) {
            val catCenterPx = catXPx + (catWidth.toPx() * 0.5f)
            val mouthX = if (facingRight) catCenterPx + 14.dp.toPx() else catCenterPx - 14.dp.toPx()
            val desiredLeft = if (nearRightEdge) {
                mouthX - bubbleWidth.toPx() + 26.dp.toPx()
            } else {
                mouthX - 26.dp.toPx()
            }
            val minLeft = 10.dp.toPx()
            val maxLeft = (maxW.toPx() - bubbleWidth.toPx() - 10.dp.toPx()).coerceAtLeast(minLeft)
            desiredLeft.coerceIn(minLeft, maxLeft).roundToInt()
        }

        val bubbleOffsetYPx = with(density) {
            if (nearTopEdge) {
                // Place bubble cleanly below Mochi's mouth when near top of screen
                catYPx + hopYPx + (catHeight - 6.dp).toPx().roundToInt()
            } else {
                // Place bubble directly above Mochi's mouth
                (catYPx + hopYPx - 54.dp.toPx().roundToInt()).coerceAtLeast(4.dp.toPx().roundToInt())
            }
        }

        val pointerFraction = with(density) {
            val catCenterPx = catXPx + (catWidth.toPx() * 0.5f)
            val mouthX = if (facingRight) catCenterPx + 16.dp.toPx() else catCenterPx - 16.dp.toPx()
            ((mouthX - bubbleOffsetXPx) / bubbleWidth.toPx()).coerceIn(0.16f, 0.84f)
        }

        // Animated comic speech bubble popping out from Mochi's mouth
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(x = bubbleOffsetXPx, y = bubbleOffsetYPx) }
        ) {
            AnimatedVisibility(
                visible = showBubble,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.45f,
                    transformOrigin = TransformOrigin(pointerFraction, if (nearTopEdge) 0f else 1f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(160)) + scaleOut(
                    targetScale = 0.55f,
                    transformOrigin = TransformOrigin(pointerFraction, if (nearTopEdge) 0f else 1f),
                    animationSpec = tween(160, easing = FastOutSlowInEasing)
                )
            ) {
                MouthSpeechBubble(
                    message = currentMessage,
                    pointerFraction = pointerFraction,
                    pointUpward = nearTopEdge,
                    accentColor = scarfColor,
                    isDark = isDark,
                    modifier = Modifier.width(bubbleWidth)
                )
            }
        }

        // Running Anime Cat sprite (only this small box intercepts clicks!)
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset { IntOffset(x = catXPx, y = catYPx + hopYPx) }
                .size(width = catWidth, height = catHeight)
                .semantics {
                    contentDescription = "Mochi the study cat. Tap for an encouraging message."
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    messageIndex = (messageIndex + 1) % messagePool.size
                    tapToken += 1
                    scope.launch {
                        hopOffset.snapTo(0f)
                        hopOffset.animateTo(-18f, tween(130, easing = FastOutSlowInEasing))
                        hopOffset.animateTo(
                            0f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
                .testTag("anime_cat_companion")
        ) {
            AnimeCatCanvas(
                runCycle = runCycle,
                slowWave = slowWave,
                isRunning = isRunning,
                facingRight = facingRight,
                isBlinking = isBlinking,
                isSpeaking = showBubble,
                isDark = isDark,
                scarfColor = scarfColor,
                bellColor = bellGold,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MouthSpeechBubble(
    message: String,
    pointerFraction: Float,
    pointUpward: Boolean,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val bubbleBg = if (isDark) Color(0xF01C2438) else Color(0xFAFFFFFF)
    val borderColor = accentColor.copy(alpha = if (isDark) 0.72f else 0.55f)
    val textColor = if (isDark) Color(0xFFF3F6FF) else Color(0xFF1A2238)

    val tail: @Composable () -> Unit = {
        Canvas(
            modifier = Modifier
                .width(178.dp)
                .height(8.dp)
        ) {
            val tipX = size.width * pointerFraction
            val baseHalf = 5.5.dp.toPx()
            val tailPath = Path().apply {
                if (pointUpward) {
                    moveTo(tipX - baseHalf, size.height)
                    lineTo(tipX, 0f)
                    lineTo(tipX + baseHalf, size.height)
                } else {
                    moveTo(tipX - baseHalf, 0f)
                    lineTo(tipX, size.height)
                    lineTo(tipX + baseHalf, 0f)
                }
                close()
            }
            drawPath(path = tailPath, color = bubbleBg)
            if (pointUpward) {
                drawLine(borderColor, Offset(tipX - baseHalf, size.height), Offset(tipX, 0f), 1.5.dp.toPx(), StrokeCap.Round)
                drawLine(borderColor, Offset(tipX, 0f), Offset(tipX + baseHalf, size.height), 1.5.dp.toPx(), StrokeCap.Round)
            } else {
                drawLine(borderColor, Offset(tipX - baseHalf, 0f), Offset(tipX, size.height), 1.5.dp.toPx(), StrokeCap.Round)
                drawLine(borderColor, Offset(tipX, size.height), Offset(tipX + baseHalf, 0f), 1.5.dp.toPx(), StrokeCap.Round)
            }
        }
    }

    Column(modifier = modifier) {
        if (pointUpward) tail()
        Surface(
            color = bubbleBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, borderColor),
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 178.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = textColor,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
            )
        }
        if (!pointUpward) tail()
    }
}

/**
 * Compact static/idle anime cat portrait used inside Settings so the toggle row feels alive.
 */
@Composable
fun AnimeCatBadgeAvatar(
    isDark: Boolean,
    scarfColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "cat_avatar_wave")
    val wave by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar_wave"
    )
    val blink by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "avatar_blink"
    )

    AnimeCatCanvas(
        runCycle = 0f,
        slowWave = wave,
        isRunning = false,
        facingRight = true,
        isBlinking = blink > 0.94f,
        isSpeaking = false,
        isDark = isDark,
        scarfColor = scarfColor,
        bellColor = Color(0xFFFFCA4F),
        modifier = modifier
    )
}

@Composable
private fun AnimeCatCanvas(
    runCycle: Float,
    slowWave: Float,
    isRunning: Boolean,
    facingRight: Boolean,
    isBlinking: Boolean,
    isSpeaking: Boolean,
    isDark: Boolean,
    scarfColor: Color,
    bellColor: Color,
    modifier: Modifier = Modifier
) {
    val furColor = if (isDark) Color(0xFFFFF8EE) else Color(0xFFFFFFFF)
    val furShade = if (isDark) Color(0xFFEBD9C5) else Color(0xFFF3E5D5)
    val patchColor = if (isDark) Color(0xFFFFB27D) else Color(0xFFFFA56A)
    val outlineColor = if (isDark) Color(0xFF281F2D) else Color(0xFF332638)
    val earPink = Color(0xFFFFA6BC)
    val blushPink = Color(0xFFFF8AA6)
    val eyeColor = Color(0xFF2B2338)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h) / 64f // Normalized 64×64 chibi artboard

        // Soft ground shadow directly beneath her paws
        val bounce = if (isRunning) abs(sin(runCycle)) * 4.2f * s else sin(slowWave) * 1.1f * s
        val shadowScale = if (isRunning) (1f - abs(sin(runCycle)) * 0.22f) else 1f
        drawOval(
            color = (if (isDark) Color.Black else outlineColor).copy(alpha = 0.20f),
            topLeft = Offset(
                x = w * 0.5f - 18f * s * shadowScale,
                y = h - 7.5f * s
            ),
            size = Size(36f * s * shadowScale, 5.2f * s)
        )

        // Flip sprite cleanly along X when running left
        scale(
            scaleX = if (facingRight) 1f else -1f,
            scaleY = 1f,
            pivot = Offset(w * 0.5f, h * 0.5f)
        ) {
            // Subtle running dust puffs behind back paws
            if (isRunning) {
                for (i in 0..1) {
                    val p = ((runCycle / (2f * PI.toFloat())) + i * 0.5f) % 1f
                    val puffAlpha = (1f - p) * 0.48f
                    val puffR = (2.4f + p * 3.8f) * s
                    drawCircle(
                        color = (if (isDark) Color.White else scarfColor).copy(alpha = puffAlpha),
                        radius = puffR,
                        center = Offset(
                            x = (14f - p * 12f) * s,
                            y = (h - 7.5f * s) - p * 4.5f * s
                        )
                    )
                }
            }

            val bodyBob = -bounce
            val strokeW = 1.9f * s
            val bodyCx = 30f * s
            val bodyCy = 41f * s + bodyBob

            // 1. Fluffy animated tail curving upward behind the body
            val tailWag = if (isRunning) sin(runCycle * 1.5f) * 5.5f * s else sin(slowWave * 2f) * 4.5f * s
            val tailPath = Path().apply {
                moveTo(16.5f * s, bodyCy + 1f * s)
                cubicTo(
                    7f * s, bodyCy - 2f * s + tailWag * 0.4f,
                    5f * s, bodyCy - 17f * s + tailWag,
                    12.5f * s, bodyCy - 18f * s + tailWag
                )
            }
            drawPath(
                path = tailPath,
                color = outlineColor,
                style = Stroke(width = 7.4f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = tailPath,
                color = furColor,
                style = Stroke(width = 4.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Warm ginger tip on tail
            drawCircle(
                color = patchColor,
                radius = 2.6f * s,
                center = Offset(12.2f * s, bodyCy - 17.8f * s + tailWag)
            )

            // 2. Flowing accent scarf tail streaming behind neck
            val scarfWave = if (isRunning) sin(runCycle + 0.9f) * 3.8f * s else sin(slowWave * 1.6f) * 1.8f * s
            val scarfLen = if (isRunning) 17f * s else 9f * s
            val scarfPath = Path().apply {
                moveTo(32f * s, bodyCy - 7.5f * s)
                quadraticTo(
                    22f * s, bodyCy - 6f * s + scarfWave * 0.7f,
                    (32f * s - scarfLen), bodyCy - 3.5f * s + scarfWave
                )
            }
            drawPath(
                path = scarfPath,
                color = outlineColor,
                style = Stroke(width = 6.2f * s, cap = StrokeCap.Round)
            )
            drawPath(
                path = scarfPath,
                color = scarfColor,
                style = Stroke(width = 4.0f * s, cap = StrokeCap.Round)
            )

            // 3. Back legs (running swing)
            val stride = if (isRunning) sin(runCycle) * 7.2f * s else 0f
            val liftBack = if (isRunning) (-sin(runCycle)).coerceAtLeast(0f) * 3.5f * s else 0f
            val liftFront = if (isRunning) sin(runCycle).coerceAtLeast(0f) * 3.5f * s else 0f

            drawCatPaw(
                x = 22f * s - stride,
                y = 49.5f * s + bodyBob * 0.45f - liftBack,
                fur = furShade,
                outline = outlineColor,
                s = s
            )
            drawCatPaw(
                x = 34.5f * s + stride * 0.9f,
                y = 49.5f * s + bodyBob * 0.45f - liftFront,
                fur = furShade,
                outline = outlineColor,
                s = s
            )

            // 4. Plump chibi torso
            val torsoWidth = 27f * s
            val torsoHeight = 19f * s
            drawRoundRect(
                color = furColor,
                topLeft = Offset(bodyCx - torsoWidth * 0.5f, bodyCy - torsoHeight * 0.48f),
                size = Size(torsoWidth, torsoHeight),
                cornerRadius = CornerRadius(10f * s, 10f * s)
            )
            // Cute orange tabby patch on back
            drawOval(
                color = patchColor,
                topLeft = Offset(bodyCx - 9f * s, bodyCy - 8.5f * s),
                size = Size(10.5f * s, 7f * s)
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(bodyCx - torsoWidth * 0.5f, bodyCy - torsoHeight * 0.48f),
                size = Size(torsoWidth, torsoHeight),
                cornerRadius = CornerRadius(10f * s, 10f * s),
                style = Stroke(width = strokeW)
            )

            // 5. Front legs (opposite phase for lively anime sprint)
            drawCatPaw(
                x = 25f * s + stride * 0.95f,
                y = 51f * s + bodyBob * 0.4f - liftFront,
                fur = furColor,
                outline = outlineColor,
                s = s
            )
            drawCatPaw(
                x = 37f * s - stride,
                y = 51f * s + bodyBob * 0.4f - liftBack,
                fur = furColor,
                outline = outlineColor,
                s = s
            )

            // 6. Collar scarf ring + shining golden bell
            val neckY = bodyCy - 7.5f * s
            drawRoundRect(
                color = scarfColor,
                topLeft = Offset(27.5f * s, neckY - 2.2f * s),
                size = Size(15.5f * s, 5.2f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s)
            )
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(27.5f * s, neckY - 2.2f * s),
                size = Size(15.5f * s, 5.2f * s),
                cornerRadius = CornerRadius(3f * s, 3f * s),
                style = Stroke(width = strokeW * 0.8f)
            )
            drawCircle(
                color = bellColor,
                radius = 2.8f * s,
                center = Offset(39.5f * s, neckY + 2.8f * s)
            )
            drawCircle(
                color = outlineColor,
                radius = 2.8f * s,
                center = Offset(39.5f * s, neckY + 2.8f * s),
                style = Stroke(width = strokeW * 0.65f)
            )

            // 7. Big adorable chibi anime head
            val headCx = 39f * s
            val headCy = 25.5f * s + bodyBob * 1.15f
            val earBounce = if (isRunning) sin(runCycle + 0.5f) * 1.6f * s else sin(slowWave) * 0.8f * s

            // Left (back) ear
            drawCatEar(
                baseLeft = Offset(headCx - 11.5f * s, headCy - 5.5f * s),
                tip = Offset(headCx - 13.5f * s, headCy - 18.5f * s + earBounce),
                baseRight = Offset(headCx - 2.5f * s, headCy - 10f * s),
                outerColor = patchColor,
                innerColor = earPink,
                outlineColor = outlineColor,
                strokeW = strokeW
            )
            // Right (front) ear
            drawCatEar(
                baseLeft = Offset(headCx + 1.5f * s, headCy - 10f * s),
                tip = Offset(headCx + 10.5f * s, headCy - 19f * s - earBounce * 0.6f),
                baseRight = Offset(headCx + 12f * s, headCy - 4.5f * s),
                outerColor = furColor,
                innerColor = earPink,
                outlineColor = outlineColor,
                strokeW = strokeW
            )

            // Head shape (slightly wider chibi oval)
            val headW = 29f * s
            val headH = 24f * s
            drawOval(
                color = furColor,
                topLeft = Offset(headCx - headW * 0.5f, headCy - headH * 0.5f),
                size = Size(headW, headH)
            )
            // Cute calico forehead patch
            drawOval(
                color = patchColor,
                topLeft = Offset(headCx - 12f * s, headCy - 11.5f * s),
                size = Size(10f * s, 8f * s)
            )
            drawOval(
                color = outlineColor,
                topLeft = Offset(headCx - headW * 0.5f, headCy - headH * 0.5f),
                size = Size(headW, headH),
                style = Stroke(width = strokeW)
            )

            // 8. Rosy anime blush cheeks
            drawOval(
                color = blushPink.copy(alpha = 0.58f),
                topLeft = Offset(headCx - 11f * s, headCy + 2.2f * s),
                size = Size(5.4f * s, 3.2f * s)
            )
            drawOval(
                color = blushPink.copy(alpha = 0.58f),
                topLeft = Offset(headCx + 6.5f * s, headCy + 2.2f * s),
                size = Size(5.4f * s, 3.2f * s)
            )

            // 9. Sparkling anime eyes (with blink animation)
            val eyeY = headCy - 0.5f * s
            val leftEyeX = headCx - 4.2f * s
            val rightEyeX = headCx + 6.8f * s
            if (isBlinking) {
                drawLine(
                    color = eyeColor,
                    start = Offset(leftEyeX - 2.6f * s, eyeY + 0.5f * s),
                    end = Offset(leftEyeX + 2.6f * s, eyeY + 0.5f * s),
                    strokeWidth = 1.9f * s,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = eyeColor,
                    start = Offset(rightEyeX - 2.6f * s, eyeY + 0.5f * s),
                    end = Offset(rightEyeX + 2.6f * s, eyeY + 0.5f * s),
                    strokeWidth = 1.9f * s,
                    cap = StrokeCap.Round
                )
            } else {
                drawAnimeEye(Offset(leftEyeX, eyeY), eyeColor, s)
                drawAnimeEye(Offset(rightEyeX, eyeY), eyeColor, s)
            }

            // 10. Tiny pink nose & cute anime mouth (opens slightly while speaking!)
            val noseX = headCx + 2.4f * s
            val noseY = headCy + 2.2f * s
            drawCircle(color = earPink, radius = 1.35f * s, center = Offset(noseX, noseY))

            if (isSpeaking) {
                // Happy talking "o/D" mouth
                drawOval(
                    color = Color(0xFFE56B8A),
                    topLeft = Offset(noseX - 2.1f * s, noseY + 1.5f * s),
                    size = Size(4.2f * s, 3.4f * s)
                )
                drawOval(
                    color = outlineColor,
                    topLeft = Offset(noseX - 2.1f * s, noseY + 1.5f * s),
                    size = Size(4.2f * s, 3.4f * s),
                    style = Stroke(width = 1.1f * s)
                )
            } else {
                // Classic cute "w" cat smile
                val smilePath = Path().apply {
                    moveTo(noseX - 3.2f * s, noseY + 1.8f * s)
                    quadraticTo(noseX - 1.6f * s, noseY + 4.1f * s, noseX, noseY + 1.8f * s)
                    quadraticTo(noseX + 1.6f * s, noseY + 4.1f * s, noseX + 3.2f * s, noseY + 1.8f * s)
                }
                drawPath(
                    path = smilePath,
                    color = outlineColor,
                    style = Stroke(width = 1.3f * s, cap = StrokeCap.Round)
                )
            }

            // 11. Whiskers
            val whiskerColor = outlineColor.copy(alpha = 0.65f)
            drawLine(whiskerColor, Offset(headCx + 10.5f * s, headCy + 1.5f * s), Offset(headCx + 16f * s, headCy + 0.5f * s), strokeWidth = 1.0f * s, cap = StrokeCap.Round)
            drawLine(whiskerColor, Offset(headCx + 10.5f * s, headCy + 3.6f * s), Offset(headCx + 16f * s, headCy + 4.4f * s), strokeWidth = 1.0f * s, cap = StrokeCap.Round)
            drawLine(whiskerColor, Offset(headCx - 9.5f * s, headCy + 1.8f * s), Offset(headCx - 15f * s, headCy + 0.8f * s), strokeWidth = 1.0f * s, cap = StrokeCap.Round)
            drawLine(whiskerColor, Offset(headCx - 9.5f * s, headCy + 3.8f * s), Offset(headCx - 15f * s, headCy + 4.7f * s), strokeWidth = 1.0f * s, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawCatPaw(
    x: Float,
    y: Float,
    fur: Color,
    outline: Color,
    s: Float
) {
    val pw = 6.2f * s
    val ph = 7.4f * s
    drawRoundRect(
        color = fur,
        topLeft = Offset(x - pw * 0.5f, y - ph * 0.6f),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(3.1f * s, 3.1f * s)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(x - pw * 0.5f, y - ph * 0.6f),
        size = Size(pw, ph),
        cornerRadius = CornerRadius(3.1f * s, 3.1f * s),
        style = Stroke(width = 1.6f * s)
    )
}

private fun DrawScope.drawCatEar(
    baseLeft: Offset,
    tip: Offset,
    baseRight: Offset,
    outerColor: Color,
    innerColor: Color,
    outlineColor: Color,
    strokeW: Float
) {
    val outer = Path().apply {
        moveTo(baseLeft.x, baseLeft.y)
        lineTo(tip.x, tip.y)
        lineTo(baseRight.x, baseRight.y)
        close()
    }
    drawPath(path = outer, color = outerColor)
    drawPath(
        path = outer,
        color = outlineColor,
        style = Stroke(width = strokeW, join = StrokeJoin.Round)
    )
    val cx = (baseLeft.x + tip.x + baseRight.x) / 3f
    val cy = (baseLeft.y + tip.y + baseRight.y) / 3f
    val inner = Path().apply {
        moveTo(cx + (baseLeft.x - cx) * 0.56f, cy + (baseLeft.y - cy) * 0.56f)
        lineTo(cx + (tip.x - cx) * 0.62f, cy + (tip.y - cy) * 0.62f)
        lineTo(cx + (baseRight.x - cx) * 0.56f, cy + (baseRight.y - cy) * 0.56f)
        close()
    }
    drawPath(path = inner, color = innerColor)
}

private fun DrawScope.drawAnimeEye(
    center: Offset,
    eyeColor: Color,
    s: Float
) {
    drawOval(
        color = eyeColor,
        topLeft = Offset(center.x - 2.9f * s, center.y - 3.3f * s),
        size = Size(5.8f * s, 6.6f * s)
    )
    // Bright top anime sparkle
    drawCircle(
        color = Color.White,
        radius = 1.45f * s,
        center = Offset(center.x - 0.9f * s, center.y - 1.3f * s)
    )
    // Tiny secondary twinkle
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = 0.72f * s,
        center = Offset(center.x + 1.1f * s, center.y + 1.2f * s)
    )
}
