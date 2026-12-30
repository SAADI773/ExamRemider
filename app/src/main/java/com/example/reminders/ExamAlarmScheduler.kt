package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
        try {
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
        } catch (e: Exception) {
            Log.w(TAG, "Unable to create notification channels", e)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to check notification permission", e)
            false
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return try {
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query exact alarm permission", e)
            false
        }
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val exactIntent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            try {
                context.startActivity(exactIntent)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Exact alarm settings screen unavailable, falling back to app details", e)
            }
        }
        openAppDetailsSettings(context)
    }

    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open notification settings, falling back to app details", e)
            openAppDetailsSettings(context)
        }
    }

    private fun openAppDetailsSettings(context: Context) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to open app details settings", e)
        }
    }

    fun syncAlarmsForExams(context: Context, exams: List<Exam>): Int {
        return try {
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
            var scheduledCount = 0
            for (entry in newEntries) {
                if (scheduleEntry(appContext, entry)) {
                    scheduledCount++
                }
            }
            store.saveEntries(newEntries)
            scheduledCount
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync alarms for exams", e)
            0
        }
    }

    fun rescheduleFromStore(context: Context): Int {
        return try {
            val appContext = context.applicationContext
            ensureNotificationChannels(appContext)
            val store = LocalAlarmStore(appContext)
            val now = System.currentTimeMillis()
            val futureEntries = store.loadEntries().filter { it.triggerTimeMillis > now }
            var scheduledCount = 0
            for (entry in futureEntries) {
                if (scheduleEntry(appContext, entry)) {
                    scheduledCount++
                }
            }
            store.saveEntries(futureEntries)
            scheduledCount
        } catch (e: Exception) {
            Log.w(TAG, "Failed to reschedule alarms from store", e)
            0
        }
    }

    fun cancelAllAlarms(context: Context) {
        try {
            val appContext = context.applicationContext
            val store = LocalAlarmStore(appContext)
            for (entry in store.loadEntries()) {
                val stage = entry.stage ?: continue
                cancelAlarm(appContext, entry.examId, stage)
            }
            store.clear()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to cancel all alarms", e)
        }
    }

    private fun scheduleEntry(context: Context, entry: StoredAlarmEntry): Boolean {
        return try {
            val stage = entry.stage ?: return false
            val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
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
                true
            } catch (e: SecurityException) {
                Log.w(TAG, "Exact alarm denied; falling back to inexact allow-while-idle", e)
                try {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        entry.triggerTimeMillis,
                        pendingIntent
                    )
                    true
                } catch (inner: Exception) {
                    Log.w(TAG, "Inexact alarm fallback also failed", inner)
                    false
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to schedule alarm entry for ${entry.examId}", e)
            false
        }
    }

    private fun cancelAlarm(context: Context, examId: String, stage: ReminderStage) {
        try {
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
        } catch (e: Exception) {
            Log.w(TAG, "Unable to cancel alarm for $examId:${stage.name}", e)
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
        return try {
            val appContext = context.applicationContext
            ensureNotificationChannels(appContext)
            if (!hasNotificationPermission(appContext)) return false

            val openIntent = Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                if (examId.isNotBlank()) putExtra(EXTRA_EXAM_ID, examId)
            }
            val activityReqCode = requestCodeFor("${examId.ifBlank { "test" }}:open", stage)
            val contentPendingIntent = PendingIntent.getActivity(
                appContext,
                activityReqCode,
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
                append(title.ifBlank { "Upcoming Exam" })
                if (timeText.isNotBlank()) append(" · ").append(timeText)
                if (locationParts.isNotBlank()) append("\n").append(locationParts)
                append("\n").append(stage.tipText)
            }

            val channelId = if (stage.isUrgent) CHANNEL_URGENT_ID else CHANNEL_ADVANCE_ID
            val notification = NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(R.drawable.ic_stat_exam_bell)
                .setContentTitle(headline)
                .setContentText("${title.ifBlank { "Upcoming Exam" }} — ${stage.tipText}")
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            val notifyId = if (isTest) 904_000 + stage.ordinal else requestCodeFor(examId, stage)
            NotificationManagerCompat.from(appContext).notify(notifyId, notification)
            true
        } catch (e: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS denied when posting notification", e)
            false
        } catch (e: Exception) {
            Log.w(TAG, "Unable to display notification", e)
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
