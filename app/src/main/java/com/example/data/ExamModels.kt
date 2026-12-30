package com.example.data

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

data class Exam(
    val id: String = "",
    val accountId: String = "",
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
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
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

    fun nextUpcomingStage(nowMillis: Long): ReminderStage? {
        if (completed || examTimeMillis <= nowMillis) return null
        return ReminderStage.entries
            .filter { stage -> isStageEnabled(stage) && stage.triggerTimeMillis(examTimeMillis) > nowMillis }
            .minByOrNull { stage -> stage.triggerTimeMillis(examTimeMillis) }
    }

    fun isInProgress(nowMillis: Long): Boolean {
        if (completed || examTimeMillis <= 0L) return false
        val safeDurationMillis = TimeUnit.MINUTES.toMillis(durationMinutes.coerceAtLeast(15).toLong())
        return nowMillis in examTimeMillis..(examTimeMillis + safeDurationMillis)
    }
}

data class UserPreferences(
    val accountId: String = "",
    val defaultRemind3Days: Boolean = true,
    val defaultRemind2Days: Boolean = true,
    val defaultRemind1Day: Boolean = true,
    val defaultRemind1Hour: Boolean = true
)

data class LocalAccount(
    val id: String,
    val fullName: String,
    val email: String,
    val department: String = "",
    val isDemo: Boolean = false,
    val isCloudBacked: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ScheduledAlertItem(
    val exam: Exam,
    val stage: ReminderStage,
    val triggerTimeMillis: Long,
    val enabled: Boolean,
    val alreadyPassed: Boolean
)

enum class PageIntroId(
    val key: String,
    val chapterLabel: String,
    val title: String,
    val story: String,
    val highlights: List<String>
) {
    HOME(
        key = "intro_home",
        chapterLabel = "CHAPTER 01 · DASHBOARD",
        title = "Never miss an exam again",
        story = "Every big exam feels overwhelming when it sneaks up on you. This home desk keeps your closest exam front and center with a live ticking countdown and your four alert beacons—3 days, 2 days, 1 day, and 1 hour out—so you always know what deserves focus today.",
        highlights = listOf(
            "Live countdown card for your next upcoming exam",
            "Quick Day/Night toggle right in the top bar",
            "Search, filter by 7 days or Done, and add exams anytime"
        )
    ),
    ALERTS(
        key = "intro_alerts",
        chapterLabel = "CHAPTER 02 · ALERT TIMELINE",
        title = "Four smart nudges, zero panic",
        story = "Great preparation happens in calm steps: final review at 3 days, practice papers at 2 days, packing essentials at 1 day, and leaving on time at 1 hour. Every single reminder lines up chronologically here so you can inspect, mute, or test alerts in one tap.",
        highlights = listOf(
            "Grouped into Next 24 Hours, Next 7 Days & Later",
            "Toggle any individual 3d, 2d, 1d, or 1h reminder",
            "Use Test to preview how real device notifications look"
        )
    ),
    EXAM_DETAIL(
        key = "intro_detail",
        chapterLabel = "CHAPTER 03 · FOCUS VIEW",
        title = "Everything for exam day in one place",
        story = "When exam morning arrives, you shouldn't have to dig through emails for a room number or seat. Open any exam to watch its progress ring, review your study notes, check your room and seat, and fine-tune each reminder switch.",
        highlights = listOf(
            "Animated progress arc showing time remaining",
            "Individual switches with exact ring timestamps",
            "One-tap Complete, Edit, Delete & Test alert actions"
        )
    ),
    ADD_EDIT(
        key = "intro_add_edit",
        chapterLabel = "CHAPTER 04 · SCHEDULER",
        title = "Plan once, relax for the week",
        story = "As soon as a syllabus date drops, add it in seconds. We automatically calculate all four reminder moments and show you a live preview of the exact date and time each notification will fire—warning you clearly if a window has already passed.",
        highlights = listOf(
            "Pick subject color, date, start time & exam duration",
            "Add room, seat number, and quick study checklist",
            "Live trigger-time preview for 3d, 2d, 1d & 1h alerts"
        )
    ),
    SETTINGS(
        key = "intro_settings",
        chapterLabel = "CHAPTER 05 · PERSONALIZE",
        title = "Make your study space feel yours",
        story = "Late-night revision hits differently than sunny morning study. Switch between Day, Night, and Auto modes, pick one of six curated accent palettes, customize default reminders for new exams, and replay these page guides anytime.",
        highlights = listOf(
            "Live Day / Night / Auto theme switcher",
            "6 hand-picked color themes that tint the entire app",
            "Optional Supabase cloud sync with offline-first fallback"
        )
    )
}
