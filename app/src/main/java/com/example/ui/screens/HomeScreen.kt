package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.example.R
import com.example.data.Exam
import com.example.ui.ExamFilter
import com.example.ui.ExamViewModel
import com.example.ui.UiState
import com.example.ui.components.EndOfPageFooter
import com.example.ui.components.ExamCard
import com.example.ui.components.ExamDateFormatters
import com.example.ui.components.ExamWorkloadChartCard
import com.example.ui.components.HeroCountdownCard
import com.example.ui.components.ShimmerDashboardSkeleton
import com.example.ui.components.StudyDeskAnimatedScene
import com.example.ui.components.ZoomableImageDialog
import com.example.ui.components.rememberEndBounceController
import com.example.ui.components.rememberIsAtScrollEnd
import com.example.ui.components.smoothEndBounceOverscroll
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

@Composable
fun HomeScreen(
    examsState: UiState<List<Exam>>,
    filteredExams: List<Exam>,
    searchQuery: String,
    selectedFilter: ExamFilter,
    nowMillis: Long,
    hasNotificationPermission: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelected: (ExamFilter) -> Unit,
    onExamClick: (String) -> Unit,
    onAddExamClick: () -> Unit,
    isDemoMode: Boolean = false,
    onExitDemo: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    greetingName: String = "",
    onOpenAlerts: () -> Unit = {},
    onSendTestAlert: () -> Unit = {},
    onReplayGuides: () -> Unit = {},
    onToggleExamCompleted: (examId: String, completed: Boolean) -> Unit = { _, _ -> },
    onDeleteExam: (examId: String) -> Unit = {},
    selectedDayKey: String? = null,
    onSelectDayKey: (String?) -> Unit = {},
    onClearAllFilters: () -> Unit = {
        onSearchQueryChange("")
        onSelectDayKey(null)
        onFilterSelected(ExamFilter.UPCOMING)
    },
    onRetryLoad: () -> Unit = {},
    onRestoreDemoData: () -> Unit = {},
    onOpenSidebar: () -> Unit = {},
    accountEmail: String = "",
    isCloudBacked: Boolean = false,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var dismissNotifBanner by rememberSaveable { mutableStateOf(false) }
    var dismissUrgentBanner by rememberSaveable { mutableStateOf(false) }
    var dismissDemoBanner by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteExam by rememberSaveable { mutableStateOf<String?>(null) }
    var showAccountMenu by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (examsState) {
            is UiState.Loading -> {
                ShimmerDashboardSkeleton()
            }

            is UiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Couldn't load exams",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = examsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onRetryLoad,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_error_retry_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Try again")
                    }
                }
            }

            is UiState.Success -> {
                val allExams = examsState.data
                // Align strictly with ExamViewModel's filter rules
                val upcomingExams = allExams.filter {
                    !it.completed && (it.examTimeMillis > nowMillis || it.isInProgress(nowMillis))
                }
                val completedCount = allExams.count { it.completed }
                val nextExam = upcomingExams.minByOrNull { it.examTimeMillis }
                val totalActiveAlerts = upcomingExams.sumOf { it.upcomingReminderCount(nowMillis) }
                val dueWithin72h = upcomingExams.count {
                    it.examTimeMillis - nowMillis <= TimeUnit.HOURS.toMillis(72)
                }
                val dueThisWeek = upcomingExams.count {
                    it.examTimeMillis - nowMillis <= TimeUnit.DAYS.toMillis(7)
                }
                val urgentExam = upcomingExams
                    .filter { it.examTimeMillis - nowMillis <= TimeUnit.HOURS.toMillis(24) }
                    .minByOrNull { it.examTimeMillis }

                val hasHiddenBanners = (dismissNotifBanner && !hasNotificationPermission && allExams.isNotEmpty()) ||
                    (dismissUrgentBanner && urgentExam != null) ||
                    (dismissDemoBanner && isDemoMode)
                val hasActiveFilters = searchQuery.isNotBlank() ||
                    selectedFilter != ExamFilter.UPCOMING ||
                    selectedDayKey != null

                // Group filtered exams cleanly by day bucket
                val groupedExams = remember(filteredExams, nowMillis / 60_000L) {
                    val bucketOrder = listOf(
                        "IN PROGRESS", "TODAY", "TOMORROW", "THIS WEEK", "LATER", "COMPLETED", "PAST EXAMS"
                    )
                    filteredExams
                        .groupBy { ExamDateFormatters.sectionBucket(it, nowMillis) }
                        .entries
                        .sortedBy { (bucket, _) ->
                            bucketOrder.indexOf(bucket).let { if (it == -1) Int.MAX_VALUE else it }
                        }
                }

                val greeting = ExamDateFormatters.greetingForTime(nowMillis)
                val headerEyebrow = if (isDemoMode) {
                    "$greeting · DEMO ACCOUNT"
                } else if (greetingName.isNotBlank()) {
                    "$greeting, $greetingName"
                } else {
                    greeting
                }

                val listState = rememberLazyListState()
                val endBounce = rememberEndBounceController()
                val isAtEnd by rememberIsAtScrollEnd(listState)
                val scrollScope = rememberCoroutineScope()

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
                        bottom = 84.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with balanced top utility bar + full-width title
                    item(key = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    IconButton(
                                        onClick = onOpenSidebar,
                                        modifier = Modifier.testTag("home_open_sidebar_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "Open upcoming exams sidebar",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        IconButton(
                                            onClick = onToggleTheme,
                                            modifier = Modifier.testTag("home_theme_toggle_button")
                                        ) {
                                            AnimatedContent(
                                                targetState = isDarkTheme,
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f)) togetherWith
                                                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.7f))
                                                },
                                                label = "theme_toggle_icon"
                                            ) { dark ->
                                                Icon(
                                                    imageVector = if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                    contentDescription = if (dark) "Switch to Day theme" else "Switch to Night theme",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Demo Account / Profile dropdown menu replacing Exit X
                                    Box {
                                        val accountLabel = when {
                                            isDemoMode -> "Demo Account"
                                            greetingName.isNotBlank() -> greetingName
                                            else -> "Account"
                                        }
                                        val accountSubtitle = when {
                                            isDemoMode -> "Interactive Sandbox"
                                            isCloudBacked -> "Supabase Cloud"
                                            else -> "Local Profile"
                                        }
                                        Surface(
                                            color = if (isDemoMode) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (isDemoMode) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
                                                } else {
                                                    MaterialTheme.colorScheme.outlineVariant
                                                }
                                            ),
                                            onClick = { showAccountMenu = true },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("home_account_menu_button")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 8.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isDemoMode) {
                                                                MaterialTheme.colorScheme.primary
                                                            } else {
                                                                MaterialTheme.colorScheme.primaryContainer
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Person,
                                                        contentDescription = null,
                                                        tint = if (isDemoMode) {
                                                            MaterialTheme.colorScheme.onPrimary
                                                        } else {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        },
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                                Text(
                                                    text = accountLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (isDemoMode) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = "Open account menu",
                                                    tint = if (isDemoMode) {
                                                        MaterialTheme.colorScheme.onPrimaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = showAccountMenu,
                                            onDismissRequest = { showAccountMenu = false },
                                            modifier = Modifier.widthIn(min = 210.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = accountLabel,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (accountEmail.isNotBlank()) {
                                                    Text(
                                                        text = accountEmail,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = accountSubtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            DropdownMenuItem(
                                                text = { Text("Settings") },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Settings,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    showAccountMenu = false
                                                    onOpenSettings()
                                                },
                                                modifier = Modifier.testTag("home_account_settings_item")
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = "Log out",
                                                        color = MaterialTheme.colorScheme.error,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                },
                                                onClick = {
                                                    showAccountMenu = false
                                                    onExitDemo()
                                                },
                                                modifier = Modifier.testTag("home_account_logout_item")
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = headerEyebrow.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Smart alerts at 3d · 2d · 1d · 1h",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Live animated Study Desk video scene (table, clock, chair, Day/Night window & lamp)
                    item(key = "study_desk_video_scene") {
                        StudyDeskAnimatedScene(
                            nowMillis = nowMillis,
                            isDarkTheme = isDarkTheme,
                            showLiveBadge = true
                        )
                    }

                    // Dismissible Demo Mode Banner with X button + Reset Demo link
                    if (isDemoMode && !dismissDemoBanner) {
                        item(key = "demo_banner") {
                            AnimatedVisibility(
                                visible = !dismissDemoBanner,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Interactive Demo Sandbox",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = "Test completing, deleting, filtering & calendar days freely. Tap Reset Demo anytime.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                            )
                                        }
                                        IconButton(
                                            onClick = { dismissDemoBanner = true },
                                            modifier = Modifier.testTag("home_demo_banner_close_x")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Dismiss demo notice",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Dismissible Notification Permission Banner with X button
                    if (!hasNotificationPermission && allExams.isNotEmpty() && !dismissNotifBanner) {
                        item(key = "notif_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Turn on notifications",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            text = "Required so your 3d, 2d, 1d & 1h alerts ring on time.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    OutlinedButton(
                                        onClick = onRequestNotificationPermission,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.5f)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("home_enable_notifications_button")
                                    ) {
                                        Text(
                                            text = "Allow",
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                    IconButton(
                                        onClick = { dismissNotifBanner = true },
                                        modifier = Modifier.testTag("home_notif_banner_close_x")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss notification banner",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Dismissible Urgent <24h Focus Banner with X button
                    if (urgentExam != null && !dismissUrgentBanner) {
                        item(key = "urgent_banner") {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.28f)
                                ),
                                onClick = { onExamClick(urgentExam.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_urgent_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (urgentExam.isInProgress(nowMillis)) {
                                                "In progress now"
                                            } else {
                                                "Exam in ${ExamDateFormatters.countdownCompact(urgentExam.examTimeMillis - nowMillis)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = buildString {
                                                append(urgentExam.title)
                                                if (urgentExam.room.isNotBlank()) append(" · ${urgentExam.room}")
                                                if (urgentExam.seat.isNotBlank()) append(" · ${urgentExam.seat}")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { dismissUrgentBanner = true },
                                        modifier = Modifier.testTag("home_urgent_banner_close_x")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Dismiss urgent alert",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Restore dismissed notices link
                    if (hasHiddenBanners) {
                        item(key = "restore_banners") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = {
                                        dismissNotifBanner = false
                                        dismissUrgentBanner = false
                                        dismissDemoBanner = false
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("home_restore_banners_button")
                                ) {
                                    Text(
                                        text = "Show hidden notices",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }

                    if (allExams.isEmpty()) {
                        item(key = "empty_all") {
                            EmptyExamsView(
                                onAddExamClick = onAddExamClick,
                                isDemoMode = isDemoMode,
                                onRestoreDemoData = onRestoreDemoData,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    } else {
                        // Next Up Hero Countdown Card
                        if (nextExam != null) {
                            item(key = "hero_${nextExam.id}") {
                                HeroCountdownCard(
                                    exam = nextExam,
                                    nowMillis = nowMillis,
                                    onClick = { onExamClick(nextExam.id) }
                                )
                            }
                        }

                        // Semester Progress / Readiness Strip
                        item(key = "progress_strip") {
                            SemesterProgressCard(
                                completedCount = completedCount,
                                totalCount = allExams.size,
                                thisWeekCount = dueThisWeek,
                                armedAlerts = totalActiveAlerts,
                                onClick = { onFilterSelected(ExamFilter.COMPLETED) }
                            )
                        }

                        // Interactive Metrics Strip (tap any card to filter or open Alerts)
                        item(key = "metrics_strip") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatPillCard(
                                    label = "Upcoming",
                                    value = upcomingExams.size.toString(),
                                    selected = selectedDayKey == null && selectedFilter == ExamFilter.UPCOMING,
                                    onClick = { onFilterSelected(ExamFilter.UPCOMING) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stat_upcoming_card")
                                )
                                StatPillCard(
                                    label = "Within 72h",
                                    value = dueWithin72h.toString(),
                                    highlight = dueWithin72h > 0,
                                    selected = selectedDayKey == null && selectedFilter == ExamFilter.THIS_WEEK,
                                    onClick = { onFilterSelected(ExamFilter.THIS_WEEK) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stat_72h_card")
                                )
                                StatPillCard(
                                    label = "Armed Alerts",
                                    value = totalActiveAlerts.toString(),
                                    onClick = onOpenAlerts,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("stat_alerts_card")
                                )
                            }
                        }

                        // Interactive Next-7-Days Calendar Ribbon
                        item(key = "calendar_ribbon") {
                            UpcomingWeekRibbon(
                                exams = allExams.filter { !it.completed },
                                nowMillis = nowMillis,
                                selectedDayKey = selectedDayKey,
                                onSelectDayKey = onSelectDayKey
                            )
                        }

                        // Vico Compose M3 7-day exam density bar chart
                        item(key = "vico_workload_chart") {
                            ExamWorkloadChartCard(
                                exams = allExams,
                                nowMillis = nowMillis
                            )
                        }

                        // Quick Actions Row
                        item(key = "quick_actions") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QuickActionPill(
                                    icon = Icons.Rounded.Add,
                                    label = "Add Exam",
                                    testTag = "quick_action_add_exam",
                                    onClick = onAddExamClick
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.Schedule,
                                    label = "Timeline",
                                    testTag = "quick_action_timeline",
                                    onClick = onOpenAlerts
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.Send,
                                    label = "Test Alert",
                                    testTag = "quick_action_test_alert",
                                    onClick = onSendTestAlert
                                )
                                QuickActionPill(
                                    icon = Icons.Rounded.AutoAwesome,
                                    label = "Page Guide",
                                    testTag = "quick_action_guide",
                                    onClick = onReplayGuides
                                )
                                if (isDemoMode) {
                                    QuickActionPill(
                                        icon = Icons.Rounded.RestartAlt,
                                        label = "Reset Demo",
                                        testTag = "quick_action_reset_demo",
                                        onClick = onRestoreDemoData
                                    )
                                }
                            }
                        }

                        // Search Bar with X clear button
                        item(key = "search_bar") {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.search_exams_hint),
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchQueryChange("") },
                                            modifier = Modifier.testTag("clear_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_exams_input")
                            )
                        }

                        // Filter Chips + Active Day Chip + Reset X chip
                        item(key = "filter_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ExamFilter.entries.forEach { filter ->
                                    val selected = selectedDayKey == null && filter == selectedFilter
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onFilterSelected(filter) },
                                        label = {
                                            Text(
                                                text = filter.label,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = selected,
                                            borderColor = MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                                    )
                                }
                                if (hasActiveFilters) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp),
                                        onClick = onClearAllFilters,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("reset_filters_x_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Reset",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Reset search and filters",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredExams.isEmpty()) {
                            item(key = "empty_filtered") {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.size(34.dp)
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = if (selectedDayKey != null) "No exams scheduled on this day"
                                            else "No matching exams",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Try a different day, filter, or clear your search query.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedButton(
                                            onClick = {
                                                onSelectDayKey(null)
                                                onSearchQueryChange("")
                                                onFilterSelected(ExamFilter.ALL)
                                            },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("empty_filtered_show_all_button")
                                        ) {
                                            Text("Show all exams")
                                        }
                                    }
                                }
                            }
                        } else {
                            groupedExams.forEach { (bucket, bucketExams) ->
                                item(key = "section_$bucket") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = bucket,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when (bucket) {
                                                "IN PROGRESS" -> MaterialTheme.colorScheme.secondary
                                                "TODAY" -> MaterialTheme.colorScheme.error
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = bucketExams.size.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                items(
                                    items = bucketExams,
                                    key = { it.id }
                                ) { exam ->
                                    ExamCard(
                                        exam = exam,
                                        nowMillis = nowMillis,
                                        onClick = { onExamClick(exam.id) },
                                        onToggleCompleted = { done -> onToggleExamCompleted(exam.id, done) },
                                        onQuickDelete = { pendingDeleteExam = exam.id }
                                    )
                                }
                            }
                        }
                    }

                    // Animated end-of-page indicator
                    item(key = "home_end_of_page") {
                        EndOfPageFooter(
                            isAtEnd = isAtEnd,
                            endPulseTick = endBounce.bottomPulseTick,
                            title = "End of exams",
                            subtitle = if (allExams.isEmpty()) "Add an exam anytime to start alerts" else "No more exams below",
                            onScrollToTop = if (listState.canScrollBackward) {
                                { scrollScope.launch { listState.animateScrollToItem(0) } }
                            } else null
                        )
                    }
                }

                // Confirmation dialog for quick X delete button on ExamCard
                val deleteTarget = pendingDeleteExam?.let { id -> allExams.firstOrNull { it.id == id } }
                if (deleteTarget != null) {
                    AlertDialog(
                        onDismissRequest = { pendingDeleteExam = null },
                        title = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Remove exam?")
                                IconButton(
                                    onClick = { pendingDeleteExam = null },
                                    modifier = Modifier.testTag("home_delete_dialog_close_x")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cancel removal"
                                    )
                                }
                            }
                        },
                        text = {
                            Text("Remove \"${deleteTarget.title}\" and cancel its scheduled 3d, 2d, 1d, and 1h reminders? You can tap Undo right after.")
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val id = deleteTarget.id
                                    pendingDeleteExam = null
                                    onDeleteExam(id)
                                },
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_confirm_delete_button")
                            ) {
                                Text("Remove")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { pendingDeleteExam = null },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SemesterProgressCard(
    completedCount: Int,
    totalCount: Int,
    thisWeekCount: Int,
    armedAlerts: Int,
    onClick: () -> Unit
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val rawRatio = (completedCount.toFloat() / safeTotal.toFloat()).let {
        if (it.isFinite()) it.coerceIn(0f, 1f) else 0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "semester_progress"
    )
    val percent = (rawRatio * 100f).toInt().coerceIn(0, 100)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_progress_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Term Progress",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$completedCount / $totalCount done · $percent%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedProgress.coerceAtLeast(if (completedCount > 0) 0.04f else 0f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                )
            }

            Text(
                text = "$thisWeekCount due this week · $armedAlerts reminder alerts armed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UpcomingWeekRibbon(
    exams: List<Exam>,
    nowMillis: Long,
    selectedDayKey: String?,
    onSelectDayKey: (String?) -> Unit
) {
    val days = remember(nowMillis / 3_600_000L) {
        List(7) { offset ->
            runCatching {
                Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_YEAR, offset)
                }.timeInMillis
            }.getOrDefault(nowMillis + TimeUnit.DAYS.toMillis(offset.toLong()))
        }
    }
    val examsByDay = remember(exams) {
        exams.groupBy { ExamViewModel.dayKeyOf(it.examTimeMillis) }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Next 7 Days",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (selectedDayKey != null) {
                    Text(
                        text = "Tap day to clear",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Text(
                        text = "Tap a day to filter",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                days.forEachIndexed { index, millis ->
                    val dayKey = ExamViewModel.dayKeyOf(millis)
                    val dayExams = examsByDay[dayKey].orEmpty()
                    val selected = selectedDayKey == dayKey
                    val isToday = index == 0

                    Surface(
                        color = when {
                            selected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (isToday && !selected) 1.dp else 0.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        ),
                        onClick = { onSelectDayKey(dayKey) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 64.dp)
                            .testTag("week_day_pill_$index")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = ExamDateFormatters.weekdayShort(millis).take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                            Text(
                                text = ExamDateFormatters.dayNumber(millis),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.height(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                dayExams.take(3).forEach { exam ->
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.onPrimary
                                                else exam.subject.accent
                                            )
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
private fun StatPillCard(
    label: String,
    value: String,
    highlight: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Surface(
        color = when {
            highlight -> MaterialTheme.colorScheme.errorContainer
            selected -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surface
        },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = when {
                highlight -> MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = when {
                    highlight -> MaterialTheme.colorScheme.onErrorContainer
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    highlight -> MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                    selected -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionPill(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyExamsView(
    onAddExamClick: () -> Unit,
    isDemoMode: Boolean = false,
    onRestoreDemoData: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_exams_1798524257415)
    } else {
        null
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            var showEmptyZoom by rememberSaveable { mutableStateOf(false) }
            StudyDeskAnimatedScene(
                nowMillis = System.currentTimeMillis(),
                showLiveBadge = true,
                modifier = Modifier.clickable { showEmptyZoom = true }
            )
            if (showEmptyZoom) {
                ZoomableImageDialog(
                    model = R.drawable.img_empty_exams_1798524257415,
                    contentDescription = stringResource(R.string.empty_exams_desc),
                    caption = "Study Desk Artwork",
                    onDismiss = { showEmptyZoom = false }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.empty_exams_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.empty_exams_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onAddExamClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 50.dp)
                    .testTag("empty_add_exam_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.add_exam),
                    style = MaterialTheme.typography.labelLarge
                )
            }
            if (isDemoMode) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onRestoreDemoData,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("empty_restore_demo_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Restore sample exams")
                }
            }
        }
    }
}
