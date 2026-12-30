package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ReminderStage
import com.example.data.SyncStatus
import com.example.data.UserPreferences
import com.example.ui.components.AnimeCatBadgeAvatar
import com.example.ui.components.EndOfPageFooter
import com.example.ui.components.rememberEndBounceController
import com.example.ui.components.rememberIsAtScrollEnd
import com.example.ui.components.smoothEndBounceOverscroll
import com.example.ui.components.stagePaletteFor
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ExamThemeTokens
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun SettingsScreen(
    displayName: String,
    email: String,
    isDemoMode: Boolean,
    preferences: UserPreferences,
    armedAlarmCount: Int,
    hasNotificationPermission: Boolean,
    canExactAlarm: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onPreferencesChange: (UserPreferences) -> Unit,
    onSendTestAlert: () -> Unit,
    onRescheduleAll: () -> Unit,
    onSignOut: () -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPalette: AppAccentPalette = AppAccentPalette.COBALT,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    onAccentPaletteChange: (AppAccentPalette) -> Unit = {},
    onReplayGuides: () -> Unit = {},
    isCloudBacked: Boolean = false,
    isSupabaseConfigured: Boolean = false,
    syncStatus: SyncStatus = SyncStatus.LocalOnly,
    onSyncNow: () -> Unit = {},
    onTestSupabaseConnection: () -> Unit = {},
    catCompanionEnabled: Boolean = true,
    onCatCompanionEnabledChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolvedName = displayName.takeIf { it.isNotBlank() } ?: "Student Account"
    val initials = resolvedName
        .split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
        .take(2)
        .joinToString("")
        .ifBlank { "S" }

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
                .widthIn(max = 680.dp)
                .smoothEndBounceOverscroll(endBounce),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$armedAlarmCount device alarms currently armed",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Account card
            item(key = "account_card") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = resolvedName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (email.isNotBlank()) {
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = when {
                                    isDemoMode -> "Demo preview (changes not synced)"
                                    isCloudBacked -> "Supabase cloud sync active"
                                    else -> "Local profile (offline)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    isDemoMode -> MaterialTheme.colorScheme.primary
                                    isCloudBacked -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            // Supabase Cloud Sync
            item(key = "supabase_sync_card") {
                SupabaseSyncCard(
                    isSupabaseConfigured = isSupabaseConfigured,
                    isCloudBacked = isCloudBacked,
                    isDemoMode = isDemoMode,
                    syncStatus = syncStatus,
                    onSyncNow = onSyncNow,
                    onTestConnection = onTestSupabaseConnection
                )
            }

            // Appearance: Day/Night Toggle & Multiple Color Selection
            item(key = "appearance_card") {
                AppearanceSettingsCard(
                    themeMode = themeMode,
                    accentPalette = accentPalette,
                    onThemeModeChange = onThemeModeChange,
                    onAccentPaletteChange = onAccentPaletteChange
                )
            }

            // Running Anime Cat Companion Toggle
            item(key = "cat_companion_card") {
                CatCompanionSettingsCard(
                    enabled = catCompanionEnabled,
                    onEnabledChange = onCatCompanionEnabledChange
                )
            }

            // Notification & Alarm Health
            item(key = "alarm_health") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Alert Delivery Health",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        HealthRow(
                            title = "Notifications",
                            statusText = if (hasNotificationPermission) "Allowed" else "Action needed",
                            ok = hasNotificationPermission,
                            buttonLabel = if (hasNotificationPermission) "Manage" else "Allow",
                            testTag = "settings_notif_button",
                            onClick = {
                                if (hasNotificationPermission) onOpenNotificationSettings()
                                else onRequestNotificationPermission()
                            }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        HealthRow(
                            title = "Exact Alarm Timing",
                            statusText = if (canExactAlarm) "Minute-accurate" else "Approximate",
                            ok = canExactAlarm,
                            buttonLabel = "Settings",
                            testTag = "settings_exact_alarm_button",
                            onClick = onOpenExactAlarmSettings
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onSendTestAlert,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_test_alert_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Alert", style = MaterialTheme.typography.labelMedium)
                            }
                            OutlinedButton(
                                onClick = onRescheduleAll,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_reschedule_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sync Alarms", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Default 4-Stage Reminder Toggles
            item(key = "default_reminders") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Defaults for New Exams",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Choose which reminders start switched on when scheduling an exam.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val rows = listOf(
                            Triple(ReminderStage.THREE_DAYS, preferences.defaultRemind3Days) { v: Boolean ->
                                preferences.copy(defaultRemind3Days = v)
                            },
                            Triple(ReminderStage.TWO_DAYS, preferences.defaultRemind2Days) { v: Boolean ->
                                preferences.copy(defaultRemind2Days = v)
                            },
                            Triple(ReminderStage.ONE_DAY, preferences.defaultRemind1Day) { v: Boolean ->
                                preferences.copy(defaultRemind1Day = v)
                            },
                            Triple(ReminderStage.ONE_HOUR, preferences.defaultRemind1Hour) { v: Boolean ->
                                preferences.copy(defaultRemind1Hour = v)
                            }
                        )

                        rows.forEachIndexed { index, (stage, enabled, updater) ->
                            val palette = stagePaletteFor(stage)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.container),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stage.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stage.fullLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stage.tipText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = { checked -> onPreferencesChange(updater(checked)) },
                                    colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
                                    modifier = Modifier.testTag("default_switch_${stage.shortLabel}")
                                )
                            }
                            if (index < rows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            }

            // Replay first-time page story guides
            item(key = "replay_guides") {
                OutlinedButton(
                    onClick = onReplayGuides,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_replay_guides_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Replay Page Guides",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Sign Out / Switch Account
            item(key = "sign_out") {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isDemoMode) "Exit demo" else "Switch / Sign out",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            item(key = "settings_end_of_page") {
                EndOfPageFooter(
                    isAtEnd = isAtEnd,
                    endPulseTick = endBounce.bottomPulseTick,
                    title = "End of settings",
                    subtitle = "No more preferences below",
                    onScrollToTop = if (listState.canScrollBackward) {
                        { scrollScope.launch { listState.animateScrollToItem(0) } }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    themeMode: ThemeMode,
    accentPalette: AppAccentPalette,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentPaletteChange: (AppAccentPalette) -> Unit
) {
    val isDark = ExamThemeTokens.isDark
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column {
                    Text(
                        text = "Appearance & Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switch Day or Night and pick your accent color.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Day / Night / Auto segmented selector
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = mode == themeMode
                        val icon = when (mode) {
                            ThemeMode.LIGHT -> Icons.Rounded.LightMode
                            ThemeMode.DARK -> Icons.Rounded.DarkMode
                            ThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        }
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            onClick = { onThemeModeChange(mode) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("theme_mode_${mode.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = "${mode.label} mode",
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Color Palette Swatches (6 selectable options)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Accent Color · ${accentPalette.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AppAccentPalette.entries.forEach { palette ->
                        val selected = palette == accentPalette
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1.08f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "swatch_scale_${palette.key}"
                        )
                        val swatchColor = if (isDark) palette.darkPrimary else palette.lightPrimary
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAccentPaletteChange(palette) }
                                .padding(horizontal = 2.dp, vertical = 4.dp)
                                .testTag("accent_swatch_${palette.key}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(palette.heroEnd, swatchColor)
                                        )
                                    )
                            ) {
                                if (selected) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.92f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "${palette.label} selected",
                                            tint = palette.heroEnd,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = palette.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CatCompanionSettingsCard(
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit
) {
    val isDark = ExamThemeTokens.isDark
    val palette = ExamThemeTokens.accentPalette
    val scarfColor = if (isDark) palette.darkPrimary else palette.lightPrimary

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (enabled) scarfColor.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEnabledChange(!enabled) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = scarfColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, scarfColor.copy(alpha = 0.30f)),
                modifier = Modifier.size(54.dp)
            ) {
                AnimeCatBadgeAvatar(
                    isDark = isDark,
                    scarfColor = scarfColor,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Study Cat · Mochi",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = if (enabled) scarfColor.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceContainerHighest,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = if (enabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enabled) scarfColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Animated anime cat runs across the screen with encouraging pop-up messages. Tap her anytime!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = enabled,
                onCheckedChange = onEnabledChange,
                colors = SwitchDefaults.colors(checkedTrackColor = scarfColor),
                modifier = Modifier.testTag("settings_cat_toggle")
            )
        }
    }
}

@Composable
private fun HealthRow(
    title: String,
    statusText: String,
    ok: Boolean,
    buttonLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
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
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = if (ok) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
            )
        }
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(testTag)
        ) {
            Text(buttonLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SupabaseSyncCard(
    isSupabaseConfigured: Boolean,
    isCloudBacked: Boolean,
    isDemoMode: Boolean,
    syncStatus: SyncStatus,
    onSyncNow: () -> Unit,
    onTestConnection: () -> Unit
) {
    val isSyncing = syncStatus is SyncStatus.Syncing
    val (statusLabel, statusTint, statusIcon) = when {
        !isSupabaseConfigured -> Triple(
            "Local-only",
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.CloudOff
        )
        syncStatus is SyncStatus.Syncing -> Triple(
            "Syncing…",
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CloudSync
        )
        syncStatus is SyncStatus.Synced -> {
            val formatted = runCatching {
                DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(syncStatus.lastSyncedAtMillis))
            }.getOrDefault("just now")
            Triple(
                "Synced · $formatted",
                MaterialTheme.colorScheme.secondary,
                Icons.Rounded.CloudDone
            )
        }
        syncStatus is SyncStatus.Error -> Triple(
            "Sync error",
            MaterialTheme.colorScheme.error,
            Icons.Rounded.WarningAmber
        )
        syncStatus is SyncStatus.Ready -> Triple(
            "Ready",
            MaterialTheme.colorScheme.primary,
            Icons.Rounded.CloudDone
        )
        else -> Triple(
            if (isCloudBacked) "Ready" else "Local profile",
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.CloudOff
        )
    }

    val helperText = when {
        !isSupabaseConfigured ->
            "Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets (or GitHub Secrets) to enable cloud backup and sync."
        isDemoMode ->
            "Demo exams stay in memory only. Sign in with a Supabase cloud account to sync."
        !isCloudBacked ->
            "Supabase is configured! Sign out and choose a cloud account to sync exams across devices."
        syncStatus is SyncStatus.Error ->
            syncStatus.message
        else ->
            "Exams and preferences sync securely with Supabase Postgres and Row Level Security."
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = statusTint,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Supabase Cloud Sync",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = statusTint.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusTint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall,
                color = if (syncStatus is SyncStatus.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSyncNow,
                    enabled = isSupabaseConfigured && isCloudBacked && !isDemoMode && !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_supabase_sync_button")
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.CloudSync,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sync Now", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onTestConnection,
                    enabled = isSupabaseConfigured && !isSyncing,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("settings_supabase_test_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Link", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

