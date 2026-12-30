package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.ReminderStage

class ExamAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val safeIntent = intent ?: return
        try {
            val examId = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID).orEmpty()
            val title = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_TITLE).orEmpty()
            if (title.isBlank()) return

            val courseCode = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_COURSE_CODE).orEmpty()
            val room = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_ROOM).orEmpty()
            val seat = safeIntent.getStringExtra(ExamAlarmScheduler.EXTRA_SEAT).orEmpty()
            val examTimeMillis = safeIntent.getLongExtra(ExamAlarmScheduler.EXTRA_EXAM_TIME_MILLIS, 0L)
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
