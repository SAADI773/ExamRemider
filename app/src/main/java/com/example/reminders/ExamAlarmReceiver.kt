package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ReminderStage

class ExamAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val examId = intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_ID).orEmpty()
        val title = intent.getStringExtra(ExamAlarmScheduler.EXTRA_EXAM_TITLE).orEmpty()
        if (title.isBlank()) return

        val courseCode = intent.getStringExtra(ExamAlarmScheduler.EXTRA_COURSE_CODE).orEmpty()
        val room = intent.getStringExtra(ExamAlarmScheduler.EXTRA_ROOM).orEmpty()
        val seat = intent.getStringExtra(ExamAlarmScheduler.EXTRA_SEAT).orEmpty()
        val examTimeMillis = intent.getLongExtra(ExamAlarmScheduler.EXTRA_EXAM_TIME_MILLIS, 0L)
        val stageName = intent.getStringExtra(ExamAlarmScheduler.EXTRA_STAGE_NAME)
        val stage = ReminderStage.entries.firstOrNull { it.name == stageName } ?: ReminderStage.ONE_HOUR
        val isTest = intent.getBooleanExtra(ExamAlarmScheduler.EXTRA_IS_TEST, false)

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
    }
}
