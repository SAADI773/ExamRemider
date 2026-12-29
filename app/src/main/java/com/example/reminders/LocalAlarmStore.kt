package com.example.reminders

import android.content.Context
import android.content.SharedPreferences
import com.example.data.Exam
import com.example.data.ReminderStage
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight local mirror of armed exam alarms so BootReceiver can re-schedule
 * exact notifications immediately after a device reboot, update, or clock change
 * without blocking on a network call.
 */
data class StoredAlarmEntry(
    val examId: String,
    val title: String,
    val courseCode: String,
    val room: String,
    val seat: String,
    val examTimeMillis: Long,
    val stageName: String,
    val triggerTimeMillis: Long
) {
    val stage: ReminderStage?
        get() = ReminderStage.entries.firstOrNull { it.name == stageName }
}

class LocalAlarmStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveEntries(entries: List<StoredAlarmEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            array.put(
                JSONObject().apply {
                    put("examId", entry.examId)
                    put("title", entry.title)
                    put("courseCode", entry.courseCode)
                    put("room", entry.room)
                    put("seat", entry.seat)
                    put("examTimeMillis", entry.examTimeMillis)
                    put("stageName", entry.stageName)
                    put("triggerTimeMillis", entry.triggerTimeMillis)
                }
            )
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    fun loadEntries(): List<StoredAlarmEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val examId = obj.optString("examId")
                    val title = obj.optString("title")
                    val stageName = obj.optString("stageName")
                    val examTimeMillis = obj.optLong("examTimeMillis", 0L)
                    val triggerTimeMillis = obj.optLong("triggerTimeMillis", 0L)
                    if (examId.isBlank() || title.isBlank() || stageName.isBlank() || triggerTimeMillis <= 0L) {
                        continue
                    }
                    add(
                        StoredAlarmEntry(
                            examId = examId,
                            title = title,
                            courseCode = obj.optString("courseCode"),
                            room = obj.optString("room"),
                            seat = obj.optString("seat"),
                            examTimeMillis = examTimeMillis,
                            stageName = stageName,
                            triggerTimeMillis = triggerTimeMillis
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clear() {
        prefs.edit().remove(KEY_ENTRIES).apply()
    }

    companion object {
        private const val PREFS_NAME = "exam_alarm_mirror"
        private const val KEY_ENTRIES = "armed_alarms"

        fun fromExams(exams: List<Exam>, nowMillis: Long = System.currentTimeMillis()): List<StoredAlarmEntry> {
            val entries = mutableListOf<StoredAlarmEntry>()
            for (exam in exams) {
                if (exam.id.isBlank() || exam.completed || exam.examTimeMillis <= nowMillis) continue
                for (stage in ReminderStage.entries) {
                    if (!exam.isStageEnabled(stage)) continue
                    val triggerAt = stage.triggerTimeMillis(exam.examTimeMillis)
                    if (triggerAt <= nowMillis) continue
                    entries.add(
                        StoredAlarmEntry(
                            examId = exam.id,
                            title = exam.title,
                            courseCode = exam.courseCode,
                            room = exam.room,
                            seat = exam.seat,
                            examTimeMillis = exam.examTimeMillis,
                            stageName = stage.name,
                            triggerTimeMillis = triggerAt
                        )
                    )
                }
            }
            return entries
        }
    }
}
