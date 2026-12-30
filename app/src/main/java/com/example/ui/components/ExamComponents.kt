package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Biotech
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.Exam
import com.example.data.ReminderStage
import com.example.data.SubjectCategory
import com.example.ui.theme.ExamThemeTokens
import com.example.ui.theme.JetBrainsMonoFamily
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class StagePalette(
    val accent: Color,
    val container: Color
)

@Composable
fun stagePaletteFor(stage: ReminderStage): StagePalette {
    val tokens = ExamThemeTokens.stageColors
    return when (stage) {
        ReminderStage.THREE_DAYS -> StagePalette(tokens.accent3d, tokens.container3d)
        ReminderStage.TWO_DAYS -> StagePalette(tokens.accent2d, tokens.container2d)
        ReminderStage.ONE_DAY -> StagePalette(tokens.accent1d, tokens.container1d)
        ReminderStage.ONE_HOUR -> StagePalette(tokens.accent1h, tokens.container1h)
    }
}

@Composable
fun urgencyColorFor(remainingMillis: Long): Color {
    val tokens = ExamThemeTokens.stageColors
    return when {
        remainingMillis <= TimeUnit.HOURS.toMillis(24) -> tokens.accent1h
        remainingMillis <= TimeUnit.HOURS.toMillis(48) -> tokens.accent1d
        remainingMillis <= TimeUnit.HOURS.toMillis(72) -> tokens.accent2d
        else -> tokens.accent3d
    }
}

@Composable
fun urgencyContainerFor(remainingMillis: Long): Color {
    val tokens = ExamThemeTokens.stageColors
    return when {
        remainingMillis <= TimeUnit.HOURS.toMillis(24) -> tokens.container1h
        remainingMillis <= TimeUnit.HOURS.toMillis(48) -> tokens.container1d
        remainingMillis <= TimeUnit.HOURS.toMillis(72) -> tokens.container2d
        else -> tokens.container3d
    }
}

fun subjectIconFor(subject: SubjectCategory): ImageVector = when (subject) {
    SubjectCategory.MATH -> Icons.Rounded.Calculate
    SubjectCategory.SCIENCE -> Icons.Rounded.Biotech
    SubjectCategory.CS -> Icons.Rounded.Code
    SubjectCategory.LANGUAGE -> Icons.Rounded.Translate
    SubjectCategory.HUMANITIES -> Icons.Rounded.AccountBalance
    SubjectCategory.BUSINESS -> Icons.Rounded.WorkOutline
    SubjectCategory.MEDICAL -> Icons.Rounded.MedicalServices
    SubjectCategory.LAW -> Icons.Rounded.Gavel
    SubjectCategory.GENERAL -> Icons.Rounded.AutoStories
}

object ExamDateFormatters {
    fun dateTimeShort(millis: Long): String {
        if (millis <= 0L) return "Not set"
        return try {
            val fmt = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
            fmt.format(Date(millis))
        } catch (_: Exception) {
            "Not set"
        }
    }

    fun dateMedium(millis: Long): String {
        if (millis <= 0L) return "Not set"
        return try {
            DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(millis))
        } catch (_: Exception) {
            "Not set"
        }
    }

    fun timeShort(millis: Long): String {
        if (millis <= 0L) return "Not set"
        return try {
            DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(millis))
        } catch (_: Exception) {
            "Not set"
        }
    }

    fun countdownCompact(remainingMillis: Long): String {
        if (remainingMillis <= 0L) return "Now"
        val totalSeconds = remainingMillis / 1000L
        val days = totalSeconds / 86400L
        val hours = (totalSeconds % 86400L) / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            days > 0L -> "${days}d ${hours}h"
            hours > 0L -> "${hours}h ${minutes}m"
            minutes > 0L -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun countdownUnits(remainingMillis: Long): Triple<Long, Long, Long> {
        val safe = remainingMillis.coerceAtLeast(0L) / 1000L
        val days = safe / 86400L
        val hours = (safe % 86400L) / 3600L
        val minutes = (safe % 3600L) / 60L
        return Triple(days, hours, minutes)
    }

    fun countdownSeconds(remainingMillis: Long): Long {
        return (remainingMillis.coerceAtLeast(0L) / 1000L) % 60L
    }

    fun durationLabel(minutes: Int): String {
        val safe = minutes.coerceAtLeast(1)
        val h = safe / 60
        val m = safe % 60
        return when {
            h == 0 -> "${m}m"
            m == 0 -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun greetingForTime(nowMillis: Long): String {
        val hour = runCatching {
            Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        }.getOrDefault(12)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late-night study"
        }
    }

    fun weekdayShort(millis: Long): String = runCatching {
        SimpleDateFormat("EEE", Locale.getDefault()).format(Date(millis))
    }.getOrDefault("Day")

    fun dayNumber(millis: Long): String = runCatching {
        SimpleDateFormat("d", Locale.getDefault()).format(Date(millis))
    }.getOrDefault("--")

    fun dateChipLabel(millis: Long): String = runCatching {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(millis))
    }.getOrDefault("Selected day")

    fun sectionBucket(exam: Exam, nowMillis: Long): String {
        if (exam.completed) return "COMPLETED"
        if (exam.isInProgress(nowMillis)) return "IN PROGRESS"
        if (exam.examTimeMillis <= nowMillis) return "PAST EXAMS"
        return runCatching {
            val today = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val target = Calendar.getInstance().apply { timeInMillis = exam.examTimeMillis }
            val sameDay = today.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                today.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
            if (sameDay) return@runCatching "TODAY"

            val tomorrow = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val isTomorrow = tomorrow.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                tomorrow.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)
            if (isTomorrow) return@runCatching "TOMORROW"

            val diff = exam.examTimeMillis - nowMillis
            if (diff <= TimeUnit.DAYS.toMillis(7)) "THIS WEEK" else "LATER"
        }.getOrDefault("UPCOMING")
    }
}

@Composable
fun HeroCountdownCard(
    exam: Exam,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val remaining = (exam.examTimeMillis - nowMillis).coerceAtLeast(0L)
    val (days, hours, minutes) = ExamDateFormatters.countdownUnits(remaining)
    val seconds = ExamDateFormatters.countdownSeconds(remaining)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_header_study_1798524258405)
    } else {
        null
    }

    val palette = ExamThemeTokens.accentPalette
    val pulseTransition = rememberInfiniteTransition(label = "hero_live_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    val nextStage = exam.nextUpcomingStage(nowMillis)
    val inProgress = exam.isInProgress(nowMillis)

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = palette.heroStart,
        shadowElevation = 8.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("hero_next_exam_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = R.drawable.img_header_study_1798524258405,
                contentDescription = stringResource(R.string.header_banner_desc),
                placeholder = previewPainter,
                error = previewPainter,
                modifier = Modifier
                    .matchParentSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                palette.heroStart.copy(alpha = 0.94f),
                                palette.heroEnd.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(
                                        (if (inProgress) Color(0xFF4ADE80) else Color(0xFFFBBF24))
                                            .copy(alpha = pulseAlpha)
                                    )
                            )
                            Text(
                                text = if (inProgress) "IN PROGRESS" else stringResource(R.string.next_exam_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (exam.courseCode.isNotBlank()) {
                            Surface(
                                color = Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = exam.courseCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = ExamDateFormatters.durationLabel(exam.durationMinutes),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = exam.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = ExamDateFormatters.dateTimeShort(exam.examTimeMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    if (exam.room.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.78f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = exam.room,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Live Countdown Digits Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CountdownUnitTile(value = days, unit = "DAYS", modifier = Modifier.weight(1f))
                    CountdownUnitTile(value = hours, unit = "HRS", modifier = Modifier.weight(1f))
                    CountdownUnitTile(value = minutes, unit = "MIN", modifier = Modifier.weight(1f))
                    CountdownUnitTile(value = seconds, unit = "SEC", modifier = Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 4-Stage Reminder Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ReminderStage.entries.forEach { stage ->
                        val enabled = exam.isStageEnabled(stage)
                        val passed = stage.triggerTimeMillis(exam.examTimeMillis) <= nowMillis
                        val pillBg = when {
                            passed && enabled -> Color.White.copy(alpha = 0.14f)
                            enabled -> stagePaletteFor(stage).accent.copy(alpha = 0.92f)
                            else -> Color.White.copy(alpha = 0.08f)
                        }
                        val pillFg = when {
                            passed && enabled -> Color.White.copy(alpha = 0.7f)
                            enabled -> Color.White
                            else -> Color.White.copy(alpha = 0.45f)
                        }
                        Surface(
                            color = pillBg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (passed && enabled) "${stage.shortLabel} ✓" else stage.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = pillFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Exact Next Alert Footer Line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.80f),
                            modifier = Modifier.size(13.dp)
                        )
                        val alertSummary = when {
                            inProgress -> "Exam is underway — stay calm & focused"
                            nextStage != null -> {
                                val triggerAt = nextStage.triggerTimeMillis(exam.examTimeMillis)
                                val delta = (triggerAt - nowMillis).coerceAtLeast(0L)
                                "Next alert: ${nextStage.fullLabel} · in ${ExamDateFormatters.countdownCompact(delta)}"
                            }
                            else -> "Final countdown · tap to review exam notes"
                        }
                        Text(
                            text = alertSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Open exam focus view",
                        tint = Color.White.copy(alpha = 0.80f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: Long,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.11f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value.toString().padStart(2, '0'),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.70f)
            )
        }
    }
}

@Composable
fun ExamCard(
    exam: Exam,
    nowMillis: Long,
    onClick: () -> Unit,
    onToggleCompleted: ((Boolean) -> Unit)? = null,
    onQuickDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val remaining = exam.examTimeMillis - nowMillis
    val inProgress = exam.isInProgress(nowMillis)
    val isFinished = exam.completed || (remaining <= 0L && !inProgress)
    val urgencyColor = when {
        inProgress -> MaterialTheme.colorScheme.secondary
        isFinished -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> urgencyColorFor(remaining)
    }
    val urgencyBg = when {
        inProgress -> MaterialTheme.colorScheme.secondaryContainer
        isFinished -> MaterialTheme.colorScheme.surfaceVariant
        else -> urgencyContainerFor(remaining)
    }
    val subject = exam.subject
    val nextStage = exam.nextUpcomingStage(nowMillis)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (inProgress) 1.5.dp else 1.dp,
            color = if (inProgress) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = if (isFinished) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("exam_card_${exam.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Left vertical subject accent stripe
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(
                        if (isFinished) MaterialTheme.colorScheme.outlineVariant
                        else subject.accent
                    )
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Subject Icon Tile
                Surface(
                    color = subject.accent.copy(alpha = if (isFinished) 0.08f else 0.13f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (exam.completed) Icons.Rounded.CheckCircle else subjectIconFor(subject),
                            contentDescription = subject.label,
                            tint = if (isFinished) MaterialTheme.colorScheme.onSurfaceVariant else subject.accent,
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = exam.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isFinished) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (exam.courseCode.isNotBlank()) {
                                    Text(
                                        text = exam.courseCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isFinished) MaterialTheme.colorScheme.onSurfaceVariant else subject.accent,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    text = "· ${ExamDateFormatters.durationLabel(exam.durationMinutes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Surface(
                            color = urgencyBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = when {
                                    exam.completed -> "Done"
                                    inProgress -> "Live"
                                    remaining <= 0L -> "Past"
                                    else -> ExamDateFormatters.countdownCompact(remaining)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = urgencyColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = ExamDateFormatters.dateTimeShort(exam.examTimeMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (exam.room.isNotBlank() || exam.seat.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = buildString {
                                    append(exam.room.ifBlank { "Room TBD" })
                                    if (exam.seat.isNotBlank()) append(" · Seat ${exam.seat}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isFinished) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReminderStage.entries.forEach { stage ->
                                val enabled = exam.isStageEnabled(stage)
                                val passed = stage.triggerTimeMillis(exam.examTimeMillis) <= nowMillis
                                val palette = stagePaletteFor(stage)
                                val chipBg = when {
                                    !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    passed -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> palette.container
                                }
                                val chipFg = when {
                                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    passed -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> palette.accent
                                }
                                Surface(
                                    color = chipBg,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                            contentDescription = null,
                                            tint = chipFg,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = stage.shortLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = chipFg
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "View exam details",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (nextStage != null) {
                            val triggerDelta = (nextStage.triggerTimeMillis(exam.examTimeMillis) - nowMillis).coerceAtLeast(0L)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Next alert: ${nextStage.fullLabel} · in ${ExamDateFormatters.countdownCompact(triggerDelta)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = stagePaletteFor(nextStage).accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (onToggleCompleted != null || onQuickDelete != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (onToggleCompleted != null) {
                                Surface(
                                    color = if (exam.completed) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    onClick = { onToggleCompleted(!exam.completed) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("exam_toggle_done_${exam.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (exam.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (exam.completed) "Reopen exam" else "Mark exam complete",
                                            tint = if (exam.completed) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (exam.completed) "Completed" else "Mark done",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (exam.completed) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            if (onQuickDelete != null) {
                                IconButton(
                                    onClick = onQuickDelete,
                                    modifier = Modifier.testTag("exam_delete_x_${exam.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove exam",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CountdownArcCanvas(
    remainingMillis: Long,
    accentColor: Color,
    trackColor: Color,
    size: Dp = 184.dp,
    modifier: Modifier = Modifier
) {
    val maxWindow = TimeUnit.DAYS.toMillis(7).toFloat()
    val safeRemaining = remainingMillis.coerceAtLeast(0L)
    val progress = if (safeRemaining <= 0L) {
        1f
    } else {
        (1f - (safeRemaining.toFloat() / maxWindow)).let { raw ->
            if (raw.isFinite()) raw.coerceIn(0.06f, 1f) else 0.06f
        }
    }
    val (days, hours, minutes) = ExamDateFormatters.countdownUnits(safeRemaining)
    val seconds = ExamDateFormatters.countdownSeconds(safeRemaining)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = 140f,
                sweepAngle = 260f * progress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (remainingMillis <= 0L) "DONE" else "TIME LEFT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    remainingMillis <= 0L -> "00:00"
                    days > 0L -> "${days}d ${hours}h"
                    else -> "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}"
                },
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (remainingMillis > 0L) {
                Text(
                    text = if (days > 0L) {
                        "${minutes}m ${seconds}s"
                    } else {
                        "${seconds.toString().padStart(2, '0')}s"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }
    }
}
