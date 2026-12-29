package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.SubjectBusiness
import com.example.ui.theme.SubjectCs
import com.example.ui.theme.SubjectGeneral
import com.example.ui.theme.SubjectHumanities
import com.example.ui.theme.SubjectLanguage
import com.example.ui.theme.SubjectLaw
import com.example.ui.theme.SubjectMath
import com.example.ui.theme.SubjectMedical
import com.example.ui.theme.SubjectScience
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.concurrent.TimeUnit

enum class ReminderStage(
    val offsetMillis: Long,
    val shortLabel: String,
    val fullLabel: String,
    val tipText: String,
    val notificationTitlePrefix: String,
    val isUrgent: Boolean
) {
    THREE_DAYS(
        offsetMillis = TimeUnit.DAYS.toMillis(3),
        shortLabel = "3d",
        fullLabel = "3 days before",
        tipText = "Start your final review & summarize key concepts",
        notificationTitlePrefix = "Exam in 3 days",
        isUrgent = false
    ),
    TWO_DAYS(
        offsetMillis = TimeUnit.DAYS.toMillis(2),
        shortLabel = "2d",
        fullLabel = "2 days before",
        tipText = "Work through practice sets & past papers",
        notificationTitlePrefix = "Exam in 2 days",
        isUrgent = false
    ),
    ONE_DAY(
        offsetMillis = TimeUnit.DAYS.toMillis(1),
        shortLabel = "1d",
        fullLabel = "1 day before",
        tipText = "Pack your ID, stationery & get good sleep",
        notificationTitlePrefix = "Exam tomorrow",
        isUrgent = false
    ),
    ONE_HOUR(
        offsetMillis = TimeUnit.HOURS.toMillis(1),
        shortLabel = "1h",
        fullLabel = "1 hour before",
        tipText = "Head to your exam hall & stay calm",
        notificationTitlePrefix = "Exam in 1 hour",
        isUrgent = true
    );

    fun triggerTimeMillis(examTimeMillis: Long): Long = examTimeMillis - offsetMillis

    fun remainingPhrase(): String = when (this) {
        THREE_DAYS -> "in 3 days"
        TWO_DAYS -> "in 2 days"
        ONE_DAY -> "in 24 hours"
        ONE_HOUR -> "in 1 hour"
    }
}

enum class SubjectCategory(
    val key: String,
    val label: String,
    val accent: Color
) {
    MATH("math", "Math", SubjectMath),
    SCIENCE("science", "Science", SubjectScience),
    CS("cs", "Tech & CS", SubjectCs),
    LANGUAGE("language", "Languages", SubjectLanguage),
    HUMANITIES("humanities", "Humanities", SubjectHumanities),
    BUSINESS("business", "Business", SubjectBusiness),
    MEDICAL("medical", "Medicine", SubjectMedical),
    LAW("law", "Law", SubjectLaw),
    GENERAL("general", "General", SubjectGeneral);

    companion object {
        fun fromKey(raw: String?): SubjectCategory =
            entries.firstOrNull { it.key == raw } ?: GENERAL
    }
}

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val courseCode: String = "",
    val subjectKey: String = SubjectCategory.GENERAL.key,
    val examTimeMillis: Long = 0L,
    val durationMinutes: Int = 90,
    val room: String = "",
    val seat: String = "",
    val notes: String = "",
    val remind3Days: Boolean = true,
    val remind2Days: Boolean = true,
    val remind1Day: Boolean = true,
    val remind1Hour: Boolean = true,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val subject: SubjectCategory
        get() = SubjectCategory.fromKey(subjectKey)

    fun isStageEnabled(stage: ReminderStage): Boolean = when (stage) {
        ReminderStage.THREE_DAYS -> remind3Days
        ReminderStage.TWO_DAYS -> remind2Days
        ReminderStage.ONE_DAY -> remind1Day
        ReminderStage.ONE_HOUR -> remind1Hour
    }

    fun withStageEnabled(stage: ReminderStage, enabled: Boolean): Exam = when (stage) {
        ReminderStage.THREE_DAYS -> copy(remind3Days = enabled)
        ReminderStage.TWO_DAYS -> copy(remind2Days = enabled)
        ReminderStage.ONE_DAY -> copy(remind1Day = enabled)
        ReminderStage.ONE_HOUR -> copy(remind1Hour = enabled)
    }

    fun upcomingReminderCount(nowMillis: Long): Int {
        if (completed || examTimeMillis <= nowMillis) return 0
        return ReminderStage.entries.count { stage ->
            isStageEnabled(stage) && stage.triggerTimeMillis(examTimeMillis) > nowMillis
        }
    }

    fun nextReminderTriggerMillis(nowMillis: Long): Long? {
        if (completed || examTimeMillis <= nowMillis) return null
        return ReminderStage.entries
            .filter { isStageEnabled(it) }
            .map { it.triggerTimeMillis(examTimeMillis) }
            .filter { it > nowMillis }
            .minOrNull()
    }
}

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    val userId: String = "",
    val defaultRemind3Days: Boolean = true,
    val defaultRemind2Days: Boolean = true,
    val defaultRemind1Day: Boolean = true,
    val defaultRemind1Hour: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ScheduledAlertItem(
    val exam: Exam,
    val stage: ReminderStage,
    val triggerTimeMillis: Long,
    val enabled: Boolean,
    val alreadyPassed: Boolean
)
