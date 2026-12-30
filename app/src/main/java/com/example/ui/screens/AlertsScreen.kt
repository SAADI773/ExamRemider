package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsPaused
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReminderStage
import com.example.data.ScheduledAlertItem
import com.example.ui.components.EndOfPageFooter
import com.example.ui.components.ExamDateFormatters
import com.example.ui.components.rememberEndBounceController
import com.example.ui.components.rememberIsAtScrollEnd
import com.example.ui.components.smoothEndBounceOverscroll
import com.example.ui.components.stagePaletteFor
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

@Composable
fun AlertsScreen(
    alerts: List<ScheduledAlertItem>,
    nowMillis: Long,
    hasNotificationPermission: Boolean,
    canExactAlarm: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onToggleStage: (examId: String, stage: ReminderStage, enabled: Boolean) -> Unit,
    onExamClick: (String) -> Unit,
    onSendTestAlert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeUpcoming = alerts.filter { !it.alreadyPassed }
    val passedAlerts = alerts.filter { it.alreadyPassed }
    val next24h = activeUpcoming.filter { it.triggerTimeMillis - nowMillis <= TimeUnit.HOURS.toMillis(24) }
    val next7d = activeUpcoming.filter {
        val diff = it.triggerTimeMillis - nowMillis
        diff > TimeUnit.HOURS.toMillis(24) && diff <= TimeUnit.DAYS.toMillis(7)
    }
    val later = activeUpcoming.filter { it.triggerTimeMillis - nowMillis > TimeUnit.DAYS.toMillis(7) }

    val listState = rememberLazyListState()
    val endBounce = rememberEndBounceController()
    val isAtEnd by rememberIsAtScrollEnd(listState)
    val scrollScope = rememberCoroutineScope()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .smoothEndBounceOverscroll(endBounce),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alert Timeline",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${activeUpcoming.count { it.enabled }} armed across upcoming exams",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onSendTestAlert,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("alerts_send_test_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Test",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Permission health cards
            if (!hasNotificationPermission || !canExactAlarm) {
                item(key = "permissions_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!hasNotificationPermission) {
                                PermissionActionRow(
                                    title = "Notifications blocked",
                                    subtitle = "Allow notifications so 3d, 2d, 1d & 1h exam reminders appear.",
                                    buttonLabel = "Enable",
                                    testTag = "alerts_enable_notif_button",
                                    onClick = onRequestNotificationPermission
                                )
                            }
                            if (!canExactAlarm) {
                                PermissionActionRow(
                                    title = "Exact alarm timing off",
                                    subtitle = "Enable for minute-accurate 1-hour-before alerts.",
                                    buttonLabel = "Allow",
                                    testTag = "alerts_enable_exact_alarm_button",
                                    onClick = onOpenExactAlarmSettings
                                )
                            }
                        }
                    }
                }
            }

            if (alerts.isEmpty()) {
                item(key = "empty_alerts") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsNone,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No scheduled alerts yet",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "When you add an exam, its 3-day, 2-day, 1-day, and 1-hour reminders will appear here in chronological order.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                if (next24h.isNotEmpty()) {
                    item(key = "sec_24h") {
                        SectionHeader(title = "Next 24 Hours", count = next24h.size)
                    }
                    items(next24h, key = { "${it.exam.id}_${it.stage.name}" }) { item ->
                        AlertTimelineCard(
                            item = item,
                            nowMillis = nowMillis,
                            onToggle = { enabled -> onToggleStage(item.exam.id, item.stage, enabled) },
                            onClick = { onExamClick(item.exam.id) }
                        )
                    }
                }

                if (next7d.isNotEmpty()) {
                    item(key = "sec_7d") {
                        SectionHeader(title = "Next 7 Days", count = next7d.size)
                    }
                    items(next7d, key = { "${it.exam.id}_${it.stage.name}" }) { item ->
                        AlertTimelineCard(
                            item = item,
                            nowMillis = nowMillis,
                            onToggle = { enabled -> onToggleStage(item.exam.id, item.stage, enabled) },
                            onClick = { onExamClick(item.exam.id) }
                        )
                    }
                }

                if (later.isNotEmpty()) {
                    item(key = "sec_later") {
                        SectionHeader(title = "Later", count = later.size)
                    }
                    items(later, key = { "${it.exam.id}_${it.stage.name}" }) { item ->
                        AlertTimelineCard(
                            item = item,
                            nowMillis = nowMillis,
                            onToggle = { enabled -> onToggleStage(item.exam.id, item.stage, enabled) },
                            onClick = { onExamClick(item.exam.id) }
                        )
                    }
                }

                if (passedAlerts.isNotEmpty()) {
                    item(key = "sec_passed") {
                        SectionHeader(title = "Already Passed", count = passedAlerts.size)
                    }
                    items(passedAlerts, key = { "${it.exam.id}_${it.stage.name}" }) { item ->
                        AlertTimelineCard(
                            item = item,
                            nowMillis = nowMillis,
                            onToggle = { enabled -> onToggleStage(item.exam.id, item.stage, enabled) },
                            onClick = { onExamClick(item.exam.id) }
                        )
                    }
                }
            }

            item(key = "alerts_end_of_page") {
                EndOfPageFooter(
                    isAtEnd = isAtEnd,
                    endPulseTick = endBounce.bottomPulseTick,
                    title = "End of alerts",
                    subtitle = "No more scheduled reminders below",
                    onScrollToTop = if (listState.canScrollBackward) {
                        { scrollScope.launch { listState.animateScrollToItem(0) } }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.AlarmOn,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = ButtonDefaults.TextButtonContentPadding,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun AlertTimelineCard(
    item: ScheduledAlertItem,
    nowMillis: Long,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val palette = stagePaletteFor(item.stage)
    val dim = item.alreadyPassed || !item.enabled
    val accentColor = if (dim) MaterialTheme.colorScheme.onSurfaceVariant else palette.accent
    val badgeBg = if (dim) MaterialTheme.colorScheme.surfaceVariant else palette.container

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("alert_item_${item.exam.id}_${item.stage.shortLabel}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = item.stage.shortLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.exam.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (dim) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.stage.fullLabel} · ${ExamDateFormatters.dateTimeShort(item.triggerTimeMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = when {
                            item.alreadyPassed -> "Window passed"
                            !item.enabled -> "Muted"
                            else -> "Rings in ${ExamDateFormatters.countdownCompact(item.triggerTimeMillis - nowMillis)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
            }

            if (!item.alreadyPassed) {
                Switch(
                    checked = item.enabled,
                    onCheckedChange = onToggle,
                    thumbContent = {
                        Icon(
                            imageVector = if (item.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsPaused,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = palette.accent
                    ),
                    modifier = Modifier.testTag("alert_switch_${item.exam.id}_${item.stage.shortLabel}")
                )
            }
        }
    }
}
