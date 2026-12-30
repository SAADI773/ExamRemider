package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExamThemeTokens
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Seamless 60fps looping animated "study room video" scene showing a wooden study table,
 * ergonomic chair, live-ticking analog wall clock synced to device time, glowing desk lamp,
 * fluttering open book pages, steaming coffee mug, and Day/Night animated window sky.
 */
@Composable
fun StudyDeskAnimatedScene(
    nowMillis: Long,
    isDarkTheme: Boolean = ExamThemeTokens.isDark,
    showLiveBadge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = ExamThemeTokens.accentPalette
    val accent = if (isDarkTheme) palette.darkPrimary else palette.lightPrimary

    val infinite = rememberInfiniteTransition(label = "study_desk_video")
    val slowLoop by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 10_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "desk_slow_loop"
    )
    val steamLoop by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "desk_steam_loop"
    )
    val lampPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "desk_lamp_pulse"
    )
    val pageFlip by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "desk_page_flip"
    )
    val secondSmooth by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "clock_second_sweep"
    )
    val liveDotAlpha by infinite.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot"
    )

    val (hourAngle, minuteAngle, secondAngle, clockLabel) = remember(nowMillis / 1000L, secondSmooth) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val sec = cal.get(Calendar.SECOND) + (cal.get(Calendar.MILLISECOND) / 1000f)
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = (cal.get(Calendar.HOUR) % 12) + min / 60f
        val label = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(nowMillis))
        ClockAngles(
            hourDeg = hr * 30f - 90f,
            minuteDeg = min * 6f - 90f,
            secondDeg = sec * 6f - 90f,
            timeText = label
        )
    }

    val dustMotes = remember {
        List(16) { i ->
            Triple(
                ((i * 37 + 11) % 100) / 100f,
                ((i * 53 + 17) % 100) / 100f,
                1.4f + (i % 3) * 0.9f
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.4f)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Gentle Ken Burns camera pan so the whole room feels alive like a looping video
            val camX = sin(slowLoop) * w * 0.009f
            val camY = cos(slowLoop) * h * 0.006f

            // ── 1. Room Wall & Floor Backdrop ───────────────────────────
            val wallTop = if (isDarkTheme) Color(0xFF151E33) else Color(0xFFEDE7DC)
            val wallBottom = if (isDarkTheme) Color(0xFF1E2942) else Color(0xFFF6F2EA)
            drawRect(
                brush = Brush.verticalGradient(listOf(wallTop, wallBottom)),
                size = Size(w, h * 0.78f)
            )
            val floorTop = if (isDarkTheme) Color(0xFF111827) else Color(0xFFD9CBB8)
            val floorBottom = if (isDarkTheme) Color(0xFF0B111E) else Color(0xFFCBBBA4)
            drawRect(
                brush = Brush.verticalGradient(listOf(floorTop, floorBottom)),
                topLeft = Offset(0f, h * 0.78f),
                size = Size(w, h * 0.22f)
            )
            // Baseboard trim
            drawRect(
                color = if (isDarkTheme) Color(0xFF283552) else Color(0xFFE3DACB),
                topLeft = Offset(0f, h * 0.755f),
                size = Size(w, h * 0.028f)
            )

            // ── 2. Animated Day/Night Window (Left Wall) ────────────────
            val winLeft = w * 0.06f + camX * 0.6f
            val winTop = h * 0.11f + camY * 0.5f
            val winW = w * 0.34f
            val winH = h * 0.44f
            val skyBrush = if (isDarkTheme) {
                Brush.verticalGradient(listOf(Color(0xFF0A1228), Color(0xFF1B2E59), Color(0xFF2D3F73)))
            } else {
                Brush.verticalGradient(listOf(Color(0xFF72B6F7), Color(0xFFAED7FC), Color(0xFFFFF2D4)))
            }
            drawRoundRect(
                brush = skyBrush,
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(10f, 10f)
            )

            if (isDarkTheme) {
                // Crescent moon + twinkling stars
                val moonCenter = Offset(winLeft + winW * 0.72f, winTop + winH * 0.28f)
                drawCircle(Color(0xFFFFEAB5).copy(alpha = 0.22f), radius = winW * 0.16f, center = moonCenter)
                drawCircle(Color(0xFFFFF1C7), radius = winW * 0.09f, center = moonCenter)
                drawCircle(Color(0xFF101D3B), radius = winW * 0.075f, center = Offset(moonCenter.x + winW * 0.035f, moonCenter.y - winW * 0.02f))
                for (i in 0 until 10) {
                    val sx = winLeft + ((i * 29 + 7) % 90 + 5) / 100f * winW
                    val sy = winTop + ((i * 19 + 9) % 62 + 8) / 100f * winH
                    val twinkle = 0.3f + 0.7f * (0.5f + 0.5f * sin(slowLoop * 3f + i * 1.3f))
                    drawCircle(Color.White.copy(alpha = twinkle), radius = 1.6f + (i % 2), center = Offset(sx, sy))
                }
            } else {
                // Warm sun glow + gently drifting clouds
                val sunCenter = Offset(winLeft + winW * 0.74f, winTop + winH * 0.26f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFE89E).copy(alpha = 0.75f), Color.Transparent),
                        center = sunCenter,
                        radius = winW * 0.32f
                    ),
                    radius = winW * 0.32f,
                    center = sunCenter
                )
                drawCircle(Color(0xFFFFF5CC), radius = winW * 0.095f, center = sunCenter)

                // Drifting clouds
                val cloudDrift = ((steamLoop + slowLoop / (2f * PI.toFloat())) % 1f)
                val cloudX1 = winLeft + winW * (0.15f + 0.65f * ((cloudDrift) % 1f))
                val cloudY1 = winTop + winH * 0.42f
                drawOval(Color.White.copy(alpha = 0.78f), Offset(cloudX1 - winW * 0.12f, cloudY1), Size(winW * 0.24f, winH * 0.12f))
                drawOval(Color.White.copy(alpha = 0.78f), Offset(cloudX1 - winW * 0.06f, cloudY1 - winH * 0.05f), Size(winW * 0.15f, winH * 0.11f))
            }

            // Distant soft hills
            val hillPath = Path().apply {
                moveTo(winLeft, winTop + winH)
                lineTo(winLeft, winTop + winH * 0.78f)
                quadraticTo(winLeft + winW * 0.3f, winTop + winH * 0.62f, winLeft + winW * 0.6f, winTop + winH * 0.78f)
                quadraticTo(winLeft + winW * 0.85f, winTop + winH * 0.68f, winLeft + winW, winTop + winH * 0.80f)
                lineTo(winLeft + winW, winTop + winH)
                close()
            }
            drawPath(
                hillPath,
                color = if (isDarkTheme) Color(0xFF0E172E) else Color(0xFF83B28E).copy(alpha = 0.65f)
            )

            // Window mullions & wooden frame
            val frameColor = if (isDarkTheme) Color(0xFF33415F) else Color(0xFFFCFAF5)
            drawRoundRect(
                color = frameColor,
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(10f, 10f),
                style = Stroke(width = 7f)
            )
            drawLine(frameColor, Offset(winLeft + winW * 0.5f, winTop), Offset(winLeft + winW * 0.5f, winTop + winH), strokeWidth = 5f)
            drawLine(frameColor, Offset(winLeft, winTop + winH * 0.54f), Offset(winLeft + winW, winTop + winH * 0.54f), strokeWidth = 5f)
            // Window sill
            drawRoundRect(
                color = frameColor,
                topLeft = Offset(winLeft - 8f, winTop + winH - 3f),
                size = Size(winW + 16f, 10f),
                cornerRadius = CornerRadius(4f, 4f)
            )

            // Soft diagonal sunlight / moonlight rays onto the desk
            val rayPath = Path().apply {
                moveTo(winLeft + winW * 0.25f, winTop + winH)
                lineTo(winLeft + winW, winTop + winH)
                lineTo(w * 0.78f, h * 0.90f)
                lineTo(w * 0.26f, h * 0.90f)
                close()
            }
            drawPath(
                path = rayPath,
                brush = Brush.verticalGradient(
                    listOf(
                        (if (isDarkTheme) Color(0xFF93B8FF) else Color(0xFFFFF3C4)).copy(alpha = if (isDarkTheme) 0.06f else 0.16f),
                        Color.Transparent
                    )
                )
            )

            // ── 3. Live-Ticking Analog Wall Clock (Right Upper Wall) ────
            val clockCx = w * 0.66f + camX * 0.7f
            val clockCy = h * 0.26f + camY * 0.6f
            val clockR = h * 0.165f

            // Subtle ambient ring around clock
            drawCircle(
                color = accent.copy(alpha = if (isDarkTheme) 0.18f else 0.12f),
                radius = clockR * (1.16f + 0.05f * lampPulse),
                center = Offset(clockCx, clockCy)
            )
            // Clock shadow
            drawCircle(
                color = Color.Black.copy(alpha = if (isDarkTheme) 0.35f else 0.12f),
                radius = clockR,
                center = Offset(clockCx + 3f, clockCy + 5f)
            )
            // Clock face
            drawCircle(
                color = if (isDarkTheme) Color(0xFF1F2A44) else Color(0xFFFFFEFB),
                radius = clockR,
                center = Offset(clockCx, clockCy)
            )
            // Outer rim colored with active theme accent
            drawCircle(
                color = accent,
                radius = clockR,
                center = Offset(clockCx, clockCy),
                style = Stroke(width = 5.5f)
            )
            // 12 hour tick marks
            for (i in 0 until 12) {
                val a = (i * 30.0) * PI / 180.0
                val inner = if (i % 3 == 0) clockR * 0.72f else clockR * 0.80f
                val outer = clockR * 0.89f
                drawLine(
                    color = (if (isDarkTheme) Color(0xFFDDE5F8) else Color(0xFF28324B)).copy(
                        alpha = if (i % 3 == 0) 0.9f else 0.45f
                    ),
                    start = Offset(clockCx + (cos(a) * inner).toFloat(), clockCy + (sin(a) * inner).toFloat()),
                    end = Offset(clockCx + (cos(a) * outer).toFloat(), clockCy + (sin(a) * outer).toFloat()),
                    strokeWidth = if (i % 3 == 0) 3.2f else 1.8f,
                    cap = StrokeCap.Round
                )
            }
            // Real live hour, minute & sweeping second hands
            val hrRad = hourAngle * PI / 180.0
            val minRad = minuteAngle * PI / 180.0
            val secRad = secondAngle * PI / 180.0
            drawLine(
                color = if (isDarkTheme) Color.White else Color(0xFF1F2940),
                start = Offset(clockCx, clockCy),
                end = Offset(clockCx + (cos(hrRad) * clockR * 0.46f).toFloat(), clockCy + (sin(hrRad) * clockR * 0.46f).toFloat()),
                strokeWidth = 4.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = if (isDarkTheme) Color(0xFFE6ECFA) else Color(0xFF2C3A5A),
                start = Offset(clockCx, clockCy),
                end = Offset(clockCx + (cos(minRad) * clockR * 0.68f).toFloat(), clockCy + (sin(minRad) * clockR * 0.68f).toFloat()),
                strokeWidth = 3.0f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFEF5350),
                start = Offset(clockCx - (cos(secRad) * clockR * 0.16f).toFloat(), clockCy - (sin(secRad) * clockR * 0.16f).toFloat()),
                end = Offset(clockCx + (cos(secRad) * clockR * 0.74f).toFloat(), clockCy + (sin(secRad) * clockR * 0.74f).toFloat()),
                strokeWidth = 1.9f,
                cap = StrokeCap.Round
            )
            drawCircle(accent, radius = 4.2f, center = Offset(clockCx, clockCy))
            drawCircle(Color.White, radius = 1.7f, center = Offset(clockCx, clockCy))

            // ── 4. Ergonomic Study Chair (Left-Center Behind Desk) ──────
            val chairSway = sin(slowLoop * 1.4f) * 2.5f
            val chairX = w * 0.36f + camX + chairSway
            val chairY = h * 0.50f + camY

            // Chair shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(chairX - w * 0.08f, h * 0.875f),
                size = Size(w * 0.16f, h * 0.055f)
            )
            // Metal pole & wheel base
            val metalColor = if (isDarkTheme) Color(0xFF64748B) else Color(0xFF475569)
            drawLine(metalColor, Offset(chairX, chairY + h * 0.22f), Offset(chairX, h * 0.865f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(metalColor, Offset(chairX - w * 0.068f, h * 0.885f), Offset(chairX + w * 0.068f, h * 0.885f), strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(Color(0xFF1F2937), radius = 5.5f, center = Offset(chairX - w * 0.068f, h * 0.896f))
            drawCircle(Color(0xFF1F2937), radius = 5.5f, center = Offset(chairX + w * 0.068f, h * 0.896f))
            drawCircle(Color(0xFF1F2937), radius = 5.5f, center = Offset(chairX, h * 0.90f))

            // Chair backrest (curved ergonomic cushion tinted by accent color!)
            drawRoundRect(
                color = accent.copy(alpha = if (isDarkTheme) 0.92f else 0.88f),
                topLeft = Offset(chairX - w * 0.066f, chairY - h * 0.08f),
                size = Size(w * 0.132f, h * 0.25f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.18f),
                topLeft = Offset(chairX - w * 0.052f, chairY - h * 0.05f),
                size = Size(w * 0.104f, h * 0.08f),
                cornerRadius = CornerRadius(10f, 10f)
            )
            // Chair seat cushion
            drawRoundRect(
                color = accent.copy(alpha = 0.78f),
                topLeft = Offset(chairX - w * 0.075f, chairY + h * 0.16f),
                size = Size(w * 0.15f, h * 0.06f),
                cornerRadius = CornerRadius(12f, 12f)
            )

            // ── 5. Wooden Study Table / Desk (Hero Foreground) ──────────
            val deskLeft = w * 0.20f + camX
            val deskW = w * 0.68f
            val deskTopY = h * 0.60f + camY
            val deskThick = h * 0.052f

            // Under-desk soft shadow
            drawOval(
                color = Color.Black.copy(alpha = if (isDarkTheme) 0.42f else 0.18f),
                topLeft = Offset(deskLeft + w * 0.02f, h * 0.875f),
                size = Size(deskW - w * 0.04f, h * 0.065f)
            )

            val legColor = if (isDarkTheme) Color(0xFF47372E) else Color(0xFF8C6239)
            val woodTop = if (isDarkTheme) Color(0xFF7B573D) else Color(0xFFC89B6E)
            val woodFront = if (isDarkTheme) Color(0xFF5D402C) else Color(0xFFA97A4E)

            // Desk legs
            drawRoundRect(legColor, Offset(deskLeft + w * 0.04f, deskTopY + deskThick), Size(w * 0.032f, h * 0.265f), CornerRadius(5f, 5f))
            drawRoundRect(legColor, Offset(deskLeft + deskW - w * 0.072f, deskTopY + deskThick), Size(w * 0.032f, h * 0.265f), CornerRadius(5f, 5f))
            // Drawer panel on right side
            drawRoundRect(
                color = woodFront,
                topLeft = Offset(deskLeft + deskW - w * 0.23f, deskTopY + deskThick),
                size = Size(w * 0.19f, h * 0.12f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFFFFD885).copy(alpha = 0.85f),
                topLeft = Offset(deskLeft + deskW - w * 0.155f, deskTopY + deskThick + h * 0.048f),
                size = Size(w * 0.042f, h * 0.018f),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // Desk tabletop perspective surface & front edge
            val topSurface = Path().apply {
                moveTo(deskLeft + w * 0.03f, deskTopY - h * 0.035f)
                lineTo(deskLeft + deskW - w * 0.02f, deskTopY - h * 0.035f)
                lineTo(deskLeft + deskW, deskTopY)
                lineTo(deskLeft, deskTopY)
                close()
            }
            drawPath(topSurface, color = woodTop)
            drawRoundRect(
                color = woodFront,
                topLeft = Offset(deskLeft, deskTopY),
                size = Size(deskW, deskThick),
                cornerRadius = CornerRadius(6f, 6f)
            )

            // ── 6. Study Desk Props (Books, Open Notebook, Mug, Lamp) ───
            // Stacked textbooks (Left edge of desk)
            val booksX = deskLeft + w * 0.055f
            drawRoundRect(Color(0xFF3B82F6), Offset(booksX, deskTopY - h * 0.055f), Size(w * 0.135f, h * 0.032f), CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFF10B981), Offset(booksX + 6f, deskTopY - h * 0.086f), Size(w * 0.122f, h * 0.031f), CornerRadius(4f, 4f))
            drawRoundRect(Color(0xFFF59E0B), Offset(booksX + 12f, deskTopY - h * 0.114f), Size(w * 0.105f, h * 0.028f), CornerRadius(4f, 4f))

            // Open textbook / notebook with gently fluttering page!
            val bookCx = deskLeft + w * 0.36f
            val bookY = deskTopY - h * 0.02f
            drawRoundRect(Color(0xFF334155), Offset(bookCx - w * 0.105f, bookY - 3f), Size(w * 0.21f, h * 0.018f), CornerRadius(3f, 3f))
            // Left & right flat pages
            drawRoundRect(Color(0xFFFFFDF8), Offset(bookCx - w * 0.098f, bookY - h * 0.024f), Size(w * 0.096f, h * 0.022f), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFFF5F1E6), Offset(bookCx + 2f, bookY - h * 0.024f), Size(w * 0.096f, h * 0.022f), CornerRadius(3f, 3f))
            // Gently lifting fluttering page
            val flipH = h * (0.018f + 0.055f * pageFlip)
            val flipPath = Path().apply {
                moveTo(bookCx, bookY - h * 0.022f)
                quadraticTo(
                    bookCx - w * 0.045f * (1f - pageFlip * 1.4f), bookY - h * 0.022f - flipH,
                    bookCx + w * 0.08f * (0.85f - pageFlip * 1.55f), bookY - h * 0.022f - flipH * 0.45f
                )
            }
            drawPath(flipPath, color = Color(0xFFFFFEFB), style = Stroke(width = 3.2f, cap = StrokeCap.Round))

            // Steaming coffee / tea mug
            val mugX = deskLeft + w * 0.50f
            val mugY = deskTopY - h * 0.075f
            drawRoundRect(
                color = Color(0xFFFFF8F0),
                topLeft = Offset(mugX, mugY),
                size = Size(w * 0.048f, h * 0.058f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawArc(
                color = Color(0xFFFFF8F0),
                startAngle = -90f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(mugX + w * 0.036f, mugY + h * 0.012f),
                size = Size(w * 0.024f, h * 0.032f),
                style = Stroke(width = 3.5f)
            )
            // Animated rising steam wisps
            for (i in 0..1) {
                val p = (steamLoop + i * 0.5f) % 1f
                val steamAlpha = sin(p * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
                val sx = mugX + w * 0.018f + i * w * 0.014f + sin(p * 6f + i) * 6f
                val sy = mugY - 6f - p * h * 0.105f
                drawCircle(Color.White.copy(alpha = steamAlpha), radius = 3.2f + p * 5f, center = Offset(sx, sy))
            }

            // Glowing Study Lamp (Right edge of desk)
            val lampBaseX = deskLeft + deskW - w * 0.085f
            val lampBaseY = deskTopY - h * 0.015f
            val lampHeadX = lampBaseX - w * 0.075f
            val lampHeadY = deskTopY - h * 0.25f

            // Pulsing warm light cone washing over the desk & open book!
            val glowColor = Color(0xFFFFE59E)
            val conePath = Path().apply {
                moveTo(lampHeadX - w * 0.022f, lampHeadY + h * 0.03f)
                lineTo(lampHeadX + w * 0.048f, lampHeadY + h * 0.015f)
                lineTo(lampHeadX + w * 0.05f, deskTopY)
                lineTo(lampHeadX - w * 0.24f, deskTopY)
                close()
            }
            drawPath(
                path = conePath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        glowColor.copy(alpha = (if (isDarkTheme) 0.34f else 0.20f) * lampPulse),
                        Color.Transparent
                    ),
                    startY = lampHeadY,
                    endY = deskTopY
                )
            )
            // Lamp arm & base
            val lampMetal = if (isDarkTheme) Color(0xFF94A3B8) else Color(0xFF334155)
            drawRoundRect(lampMetal, Offset(lampBaseX - w * 0.038f, lampBaseY - h * 0.012f), Size(w * 0.076f, h * 0.020f), CornerRadius(6f, 6f))
            val armPath = Path().apply {
                moveTo(lampBaseX, lampBaseY - h * 0.01f)
                lineTo(lampBaseX + w * 0.018f, deskTopY - h * 0.16f)
                lineTo(lampHeadX + w * 0.02f, lampHeadY)
            }
            drawPath(armPath, color = lampMetal, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            // Lamp shade
            val shadePath = Path().apply {
                moveTo(lampHeadX - w * 0.038f, lampHeadY + h * 0.032f)
                lineTo(lampHeadX + w * 0.052f, lampHeadY + h * 0.010f)
                lineTo(lampHeadX + w * 0.025f, lampHeadY - h * 0.032f)
                lineTo(lampHeadX - w * 0.014f, lampHeadY - h * 0.020f)
                close()
            }
            drawPath(shadePath, color = accent)
            drawCircle(glowColor, radius = 6.5f * lampPulse, center = Offset(lampHeadX + w * 0.008f, lampHeadY + h * 0.026f))

            // ── 7. Floating Ambient Dust Motes ──────────────────────────
            dustMotes.forEachIndexed { idx, (mx, my, mr) ->
                val driftY = (my - steamLoop * 0.16f + 1f) % 1f
                val driftX = mx + sin(slowLoop * 2f + idx) * 0.018f
                val alpha = sin(driftY * PI.toFloat()).coerceIn(0f, 1f) * (if (isDarkTheme) 0.35f else 0.48f)
                drawCircle(
                    color = (if (isDarkTheme) glowColor else Color.White).copy(alpha = alpha),
                    radius = mr,
                    center = Offset(driftX * w, driftY * h * 0.78f)
                )
            }
        }

        // Top-left live study video pill with live device time
        if (showLiveBadge) {
            Surface(
                color = Color.Black.copy(alpha = 0.52f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFF5A5F).copy(alpha = liveDotAlpha))
                    )
                    Text(
                        text = "LIVE · $clockLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private data class ClockAngles(
    val hourDeg: Float,
    val minuteDeg: Float,
    val secondDeg: Float,
    val timeText: String
)
