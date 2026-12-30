package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import kotlinx.coroutines.launch
import com.example.data.Exam
import com.example.data.ReminderStage
import com.example.data.SubjectCategory
import com.example.data.UserPreferences
import com.example.ui.components.EndOfPageFooter
import com.example.ui.components.ExamDateFormatters
import com.example.ui.components.rememberEndBounceController
import com.example.ui.components.rememberIsAtScrollEnd
import com.example.ui.components.smoothEndBounceOverscroll
import com.example.ui.components.stagePaletteFor
import com.example.ui.components.subjectIconFor
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditExamScreen(
    existingExam: Exam?,
    defaults: UserPreferences,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSave: (Exam) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isEdit = existingExam != null
    val initialMillis = remember(existingExam?.id) {
        existingExam?.examTimeMillis ?: Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 5)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    var title by remember(existingExam?.id) { mutableStateOf(existingExam?.title.orEmpty()) }
    var courseCode by remember(existingExam?.id) { mutableStateOf(existingExam?.courseCode.orEmpty()) }
    var subjectKey by remember(existingExam?.id) {
        mutableStateOf(existingExam?.subjectKey ?: SubjectCategory.GENERAL.key)
    }
    var examTimeMillis by remember(existingExam?.id) { mutableStateOf(initialMillis) }
    var durationMinutes by remember(existingExam?.id) {
        mutableIntStateOf(existingExam?.durationMinutes ?: 90)
    }
    var room by remember(existingExam?.id) { mutableStateOf(existingExam?.room.orEmpty()) }
    var seat by remember(existingExam?.id) { mutableStateOf(existingExam?.seat.orEmpty()) }
    var notes by remember(existingExam?.id) { mutableStateOf(existingExam?.notes.orEmpty()) }

    var remind3d by remember(existingExam?.id) {
        mutableStateOf(existingExam?.remind3Days ?: defaults.defaultRemind3Days)
    }
    var remind2d by remember(existingExam?.id) {
        mutableStateOf(existingExam?.remind2Days ?: defaults.defaultRemind2Days)
    }
    var remind1d by remember(existingExam?.id) {
        mutableStateOf(existingExam?.remind1Day ?: defaults.defaultRemind1Day)
    }
    var remind1h by remember(existingExam?.id) {
        mutableStateOf(existingExam?.remind1Hour ?: defaults.defaultRemind1Hour)
    }

    var titleError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val endBounce = rememberEndBounceController()
    val isAtEnd by rememberIsAtScrollEnd(scrollState)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val now = System.currentTimeMillis()
    val durations = listOf(30, 45, 60, 90, 120, 180)

    val submitExam: () -> Unit = {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) {
            titleError = "Please enter an exam title"
            scope.launch { scrollState.animateScrollTo(0) }
        } else {
            focusManager.clearFocus()
            val draft = (existingExam ?: Exam()).copy(
                title = trimmed,
                courseCode = courseCode.trim(),
                subjectKey = subjectKey,
                examTimeMillis = examTimeMillis,
                durationMinutes = durationMinutes,
                room = room.trim(),
                seat = seat.trim(),
                notes = notes.trim(),
                remind3Days = remind3d,
                remind2Days = remind2d,
                remind1Day = remind1d,
                remind1Hour = remind1h
            )
            onSave(draft)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Fixed Top Bar with always-visible Save action
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("form_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isEdit) "Edit Exam" else "Schedule Exam",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = submitExam,
                        enabled = !isSaving,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("form_top_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isEdit) "Update" else "Save",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("form_close_x_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close editor"
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Scrollable form content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .smoothEndBounceOverscroll(endBounce)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Core info card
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
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            if (it.length <= 80) {
                                title = it
                                titleError = null
                            }
                        },
                        label = { Text("Exam title *") },
                        placeholder = { Text("e.g., Organic Chemistry Final") },
                        isError = titleError != null,
                        supportingText = titleError?.let { err -> { Text(err) } },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_title_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = courseCode,
                            onValueChange = { if (it.length <= 24) courseCode = it },
                            label = { Text("Course code") },
                            placeholder = { Text("CHEM-301") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("exam_course_code_input")
                        )
                        OutlinedTextField(
                            value = seat,
                            onValueChange = { if (it.length <= 32) seat = it },
                            label = { Text("Seat") },
                            placeholder = { Text("B-12") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(0.7f)
                                .testTag("exam_seat_input")
                        )
                    }

                    OutlinedTextField(
                        value = room,
                        onValueChange = { if (it.length <= 80) room = it },
                        label = { Text("Room / Venue") },
                        placeholder = { Text("Science Hall 204") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("exam_room_input")
                    )

                    // Subject picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Subject",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SubjectCategory.entries.forEach { category ->
                                val selected = category.key == subjectKey
                                FilterChip(
                                    selected = selected,
                                    onClick = { subjectKey = category.key },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = subjectIconFor(category),
                                            contentDescription = null,
                                            tint = if (selected) category.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text(category.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = category.accent.copy(alpha = 0.14f),
                                        selectedLabelColor = category.accent
                                    ),
                                    modifier = Modifier.testTag("subject_chip_${category.key}")
                                )
                            }
                        }
                    }
                }
            }

            // Date, Time & Duration Card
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
                        text = "Date & Time",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PickerFieldCard(
                            icon = Icons.Rounded.CalendarToday,
                            label = "Exam date",
                            value = ExamDateFormatters.dateMedium(examTimeMillis),
                            onClick = { showDatePicker = true },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("pick_date_button")
                        )
                        PickerFieldCard(
                            icon = Icons.Rounded.Schedule,
                            label = "Start time",
                            value = ExamDateFormatters.timeShort(examTimeMillis),
                            onClick = { showTimePicker = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_time_button")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Duration",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            durations.forEach { mins ->
                                FilterChip(
                                    selected = durationMinutes == mins,
                                    onClick = { durationMinutes = mins },
                                    label = { Text(ExamDateFormatters.durationLabel(mins)) },
                                    modifier = Modifier.testTag("duration_chip_$mins")
                                )
                            }
                        }
                    }
                }
            }

            // 4-Stage Reminder Schedule Card with Live Preview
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
                            text = "Automatic Reminder Schedule",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Preview exactly when each notification will ring.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    val stageBindings = listOf(
                        Triple(ReminderStage.THREE_DAYS, remind3d) { v: Boolean -> remind3d = v },
                        Triple(ReminderStage.TWO_DAYS, remind2d) { v: Boolean -> remind2d = v },
                        Triple(ReminderStage.ONE_DAY, remind1d) { v: Boolean -> remind1d = v },
                        Triple(ReminderStage.ONE_HOUR, remind1h) { v: Boolean -> remind1h = v }
                    )

                    stageBindings.forEachIndexed { index, (stage, enabled, onChange) ->
                        val palette = stagePaletteFor(stage)
                        val triggerAt = stage.triggerTimeMillis(examTimeMillis)
                        val alreadyPassed = triggerAt <= now

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(
                                        if (alreadyPassed || !enabled) {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        } else {
                                            palette.container
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stage.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (alreadyPassed || !enabled) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        palette.accent
                                    },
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
                                    text = if (alreadyPassed) {
                                        "Time already passed for this exam"
                                    } else {
                                        "Rings ${ExamDateFormatters.dateTimeShort(triggerAt)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (alreadyPassed) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        palette.accent
                                    }
                                )
                            }

                            Switch(
                                checked = enabled,
                                onCheckedChange = onChange,
                                colors = SwitchDefaults.colors(checkedTrackColor = palette.accent),
                                modifier = Modifier.testTag("form_switch_${stage.shortLabel}")
                            )
                        }

                        if (index < stageBindings.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            // Study Notes
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= 500) notes = it },
                label = { Text("Study notes / checklist") },
                placeholder = { Text("Bring calculator, ID card, revise chapters 5–8…") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_notes_input")
            )

            EndOfPageFooter(
                isAtEnd = isAtEnd,
                endPulseTick = endBounce.bottomPulseTick,
                title = "End of form",
                subtitle = "Tap Save below to finish",
                onScrollToTop = if (scrollState.canScrollBackward) {
                    { scope.launch { scrollState.animateScrollTo(0) } }
                } else null
            )
        }

        // Sticky always-visible bottom Save Bar
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = submitExam,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("save_exam_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isEdit) "Update Exam & Go Home" else "Save Exam & Schedule Alerts",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val safeMillis = examTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            val localCal = Calendar.getInstance().apply { timeInMillis = safeMillis }
            val safeYear = localCal.get(Calendar.YEAR).coerceIn(1970, 2099)
            set(
                safeYear,
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                12, 0, 0
            )
            set(Calendar.MILLISECOND, 0)
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = utcCal.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { pickedUtc ->
                        val pickedCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = pickedUtc
                        }
                        val merged = Calendar.getInstance().apply {
                            timeInMillis = examTimeMillis
                            set(Calendar.YEAR, pickedCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, pickedCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, pickedCal.get(Calendar.DAY_OF_MONTH))
                        }
                        examTimeMillis = merged.timeInMillis
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val safeMillis = examTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
        val localCal = Calendar.getInstance().apply { timeInMillis = safeMillis }
        val timePickerState = rememberTimePickerState(
            initialHour = localCal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23),
            initialMinute = localCal.get(Calendar.MINUTE).coerceIn(0, 59),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select start time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TimePicker(state = timePickerState)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val merged = Calendar.getInstance().apply {
                        timeInMillis = examTimeMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    examTimeMillis = merged.timeInMillis
                    showTimePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun PickerFieldCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
