package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.Exam
import com.example.data.ReminderStage
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.text.DateFormat
import java.util.Date

object ExamAlarmScheduler {
    const val CHANNEL_URGENT_ID = "exam_reminders_urgent_1h"
    const val CHANNEL_ADVANCE_ID = "exam_reminders_advance"

    const val EXTRA_EXAM_ID = "extra_exam_id"
    const val EXTRA_EXAM_TITLE = "extra_exam_title"
    const val EXTRA_COURSE_CODE = "extra_course_code"
    const val EXTRA_ROOM = "extra_room"
    const val EXTRA_SEAT = "extra_seat"
    const val EXTRA_EXAM_TIME_MILLIS = "extra_exam_time_millis"
    const val EXTRA_STAGE_NAME = "extra_stage_name"
    const val EXTRA_IS_TEST = "extra_is_test"

    private const val TAG = "ExamAlarmScheduler"

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val urgentChannel = NotificationChannel(
            CHANNEL_URGENT_ID,
            context.getString(R.string.notification_channel_urgent_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_urgent_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 150, 250)
        }

        val advanceChannel = NotificationChannel(
            CHANNEL_ADVANCE_ID,
            context.getString(R.string.notification_channel_advance_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_advance_desc)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 120, 180)
        }

        manager.createNotificationChannel(urgentChannel)
        manager.createNotificationChannel(advanceChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Log.w(TAG, "Unable to open exact alarm settings", e)
            }
        }
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open notification settings", e)
        }
    }

    fun syncAlarmsForExams(context: Context, exams: List<Exam>): Int {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        val store = LocalAlarmStore(appContext)
        val previousEntries = store.loadEntries()

        // Cancel previously armed alarms before re-arming the latest snapshot
        for (old in previousEntries) {
            val stage = old.stage ?: continue
            cancelAlarm(appContext, old.examId, stage)
        }

        val now = System.currentTimeMillis()
        val newEntries = LocalAlarmStore.fromExams(exams, now)
        for (entry in newEntries) {
            scheduleEntry(appContext, entry)
        }
        store.saveEntries(newEntries)
        return newEntries.size
    }

    fun rescheduleFromStore(context: Context): Int {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        val store = LocalAlarmStore(appContext)
        val now = System.currentTimeMillis()
        val futureEntries = store.loadEntries().filter { it.triggerTimeMillis > now }
        for (entry in futureEntries) {
            scheduleEntry(appContext, entry)
        }
        store.saveEntries(futureEntries)
        return futureEntries.size
    }

    fun cancelAllAlarms(context: Context) {
        val appContext = context.applicationContext
        val store = LocalAlarmStore(appContext)
        for (entry in store.loadEntries()) {
            val stage = entry.stage ?: continue
            cancelAlarm(appContext, entry.examId, stage)
        }
        store.clear()
    }

    private fun scheduleEntry(context: Context, entry: StoredAlarmEntry) {
        val stage = entry.stage ?: return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val requestCode = requestCodeFor(entry.examId, stage)

        val intent = Intent(context, ExamAlarmReceiver::class.java).apply {
            putExtra(EXTRA_EXAM_ID, entry.examId)
            putExtra(EXTRA_EXAM_TITLE, entry.title)
            putExtra(EXTRA_COURSE_CODE, entry.courseCode)
            putExtra(EXTRA_ROOM, entry.room)
            putExtra(EXTRA_SEAT, entry.seat)
            putExtra(EXTRA_EXAM_TIME_MILLIS, entry.examTimeMillis)
            putExtra(EXTRA_STAGE_NAME, stage.name)
            putExtra(EXTRA_IS_TEST, false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (canScheduleExactAlarms(context)) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    entry.triggerTimeMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    entry.triggerTimeMillis,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied; falling back to inexact allow-while-idle", e)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                entry.triggerTimeMillis,
                pendingIntent
            )
        }
    }

    private fun cancelAlarm(context: Context, examId: String, stage: ReminderStage) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ExamAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(examId, stage),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun showNotification(
        context: Context,
        examId: String,
        title: String,
        courseCode: String,
        room: String,
        seat: String,
        examTimeMillis: Long,
        stage: ReminderStage,
        isTest: Boolean = false
    ): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        if (!hasNotificationPermission(appContext)) return false

        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (examId.isNotBlank()) putExtra(EXTRA_EXAM_ID, examId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            requestCodeFor(examId.ifBlank { "test" }, stage) + 17,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        val timeText = if (examTimeMillis > 0L) dateFormat.format(Date(examTimeMillis)) else ""
        val locationParts = listOfNotNull(
            room.takeIf { it.isNotBlank() },
            seat.takeIf { it.isNotBlank() }?.let { "Seat $it" }
        ).joinToString(" · ")

        val headline = buildString {
            if (isTest) append("Test Alert · ")
            append(stage.notificationTitlePrefix)
            if (courseCode.isNotBlank()) append(" ($courseCode)")
        }

        val body = buildString {
            append(title)
            if (timeText.isNotBlank()) append(" · ").append(timeText)
            if (locationParts.isNotBlank()) append("\n").append(locationParts)
            append("\n").append(stage.tipText)
        }

        val channelId = if (stage.isUrgent) CHANNEL_URGENT_ID else CHANNEL_ADVANCE_ID
        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_stat_exam_bell)
            .setContentTitle(headline)
            .setContentText("$title — ${stage.tipText}")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        return try {
            val notifyId = if (isTest) 904_000 + stage.ordinal else requestCodeFor(examId, stage)
            NotificationManagerCompat.from(appContext).notify(notifyId, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS denied when posting notification", e)
            false
        }
    }

    fun requestCodeFor(examId: String, stage: ReminderStage): Int {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$examId:${stage.name}".toByteArray(Charsets.UTF_8))
        val raw = ByteBuffer.wrap(digest, 0, 4).int
        return (raw and 0x7FFFFFFF).coerceAtLeast(1)
    }
}
