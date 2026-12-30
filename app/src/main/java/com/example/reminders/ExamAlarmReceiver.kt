package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.ReminderStage
import com.example.security.SecurityValidators

class ExamAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val safeIntent = intent ?: return
        try {
            val rawExamId = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID).orEmpty()
            val examId = rawExamId.takeIf { SecurityValidators.isSafeIdentifier(it) }.orEmpty()
            val title = SecurityValidators.sanitizeDisplayText(
                safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_TITLE),
                maxLength = 80
            )
            if (title.isBlank()) return

            val courseCode = SecurityValidators.sanitizeDisplayText(
                safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_COURSE_CODE),
                maxLength = 24
            )
            val room = SecurityValidators.sanitizeDisplayText(
                safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_ROOM),
                maxLength = 80
            )
            val seat = SecurityValidators.sanitizeDisplayText(
                safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_SEAT),
                maxLength = 32
            )
            val examTimeMillis = safeIntent.getLongExtra(ExamAlarmScheduler.EXTRA_EXAM_TIME_MILLIS, 0L)
                .coerceAtLeast(0L)
            val stageName = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_STAGE_NAME)
            val stage = ReminderStage.entries.firstOrNull { it.name == stageName } ?: ReminderStage.ONE_HOUR
            val isTest = safeIntent.getBooleanExtra(ExamAlarmScheduler.EXTRA_IS_TEST, false)

            ExamAlarmScheduler.showNotification(
                context = context,
                examId = examId,
                title = title,
                courseCode = courseCode,
                room = room,
                seat = seat,
                examTimeMillis = examTimeMillis,
                stage = stage,
                isTest = isTest
            )
        } catch (e: Exception) {
            Log.w("ExamAlarmReceiver", "Failed to process alarm broadcast", e)
        }
    }
}
