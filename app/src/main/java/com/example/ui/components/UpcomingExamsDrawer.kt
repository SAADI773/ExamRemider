package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Exam
import com.example.ui.AppTab
import compose.icons.FeatherIcons
import compose.icons.feathericons.Bell
import compose.icons.feathericons.CheckSquare
import compose.icons.feathericons.Folder
import compose.icons.feathericons.Grid
import compose.icons.feathericons.Settings

/**
 * Clean slide-out sidebar drawer showing upcoming exams chronologically with live countdowns,
 * plus quick navigation and a non-intrusive Add Exam action.
 */
@Composable
fun UpcomingExamsDrawerContent(
    upcomingExams: List<Exam>,
    nowMillis: Long,
    currentTab: AppTab,
    isDemoMode: Boolean,
    onClose: () -> Unit,
    onSelectExam: (String) -> Unit,
    onAddExamClick: () -> Unit,
    onSelectTab: (AppTab) -> Unit,
    onOpenAiAssistantV2: () -> Unit = {},
    todoActiveCount: Int = 0,
    folderCount: Int = 0,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier.width(310.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Drawer Header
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
                    Text(
                        text = "Upcoming Exams",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = upcomingExams.size.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("sidebar_close_x_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close upcoming exams sidebar"
                    )
                }
            }

            if (isDemoMode) {
                Text(
                    text = "Demo schedule preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Add Exam inside sidebar (keeps Dashboard uncluttered)
            Button(
                onClick = onAddExamClick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("sidebar_add_exam_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add New Exam")
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Upcoming Exams List
            if (upcomingExams.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "All caught up!",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "No upcoming exams right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        items = upcomingExams,
                        key = { it.id }
                    ) { exam ->
                        val remaining = exam.examTimeMillis - nowMillis
                        val inProgress = exam.isInProgress(nowMillis)
                        val urgencyColor = if (inProgress) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            urgencyColorFor(remaining)
                        }
                        val urgencyBg = if (inProgress) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            urgencyContainerFor(remaining)
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectExam(exam.id) }
                                .testTag("sidebar_exam_${exam.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(exam.subject.accent)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exam.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = ExamDateFormatters.dateTimeShort(exam.examTimeMillis),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = urgencyBg,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = if (inProgress) "Live" else ExamDateFormatters.countdownCompact(remaining),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = urgencyColor,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            // Quick Tab Shortcuts (styled with Compose Icons · Feather)
            NavigationDrawerItem(
                selected = currentTab == AppTab.EXAMS,
                onClick = { onSelectTab(AppTab.EXAMS) },
                icon = { Icon(FeatherIcons.Grid, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Dashboard") },
                modifier = Modifier.testTag("sidebar_nav_dashboard")
            )
            NavigationDrawerItem(
                selected = currentTab == AppTab.ALERTS,
                onClick = { onSelectTab(AppTab.ALERTS) },
                icon = { Icon(FeatherIcons.Bell, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Alert Timeline") },
                modifier = Modifier.testTag("sidebar_nav_alerts")
            )
            NavigationDrawerItem(
                selected = currentTab == AppTab.TODO,
                onClick = { onSelectTab(AppTab.TODO) },
                icon = { Icon(FeatherIcons.CheckSquare, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("To-Do List") },
                badge = if (todoActiveCount > 0) {
                    { Text(todoActiveCount.toString()) }
                } else null,
                modifier = Modifier.testTag("sidebar_nav_todo")
            )
            NavigationDrawerItem(
                selected = currentTab == AppTab.FOLDERS,
                onClick = { onSelectTab(AppTab.FOLDERS) },
                icon = { Icon(FeatherIcons.Folder, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Study Folders") },
                badge = if (folderCount > 0) {
                    { Text(folderCount.toString()) }
                } else null,
                modifier = Modifier.testTag("sidebar_nav_folders")
            )
            NavigationDrawerItem(
                selected = false,
                onClick = onOpenAiAssistantV2,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                label = { Text("AI Assistant") },
                badge = {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "v2 Soon",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                },
                modifier = Modifier.testTag("sidebar_nav_ai_v2")
            )
            NavigationDrawerItem(
                selected = currentTab == AppTab.SETTINGS,
                onClick = { onSelectTab(AppTab.SETTINGS) },
                icon = { Icon(FeatherIcons.Settings, contentDescription = null, modifier = Modifier.size(20.dp)) },
                label = { Text("Settings") },
                modifier = Modifier.testTag("sidebar_nav_settings")
            )
        }
    }
}
