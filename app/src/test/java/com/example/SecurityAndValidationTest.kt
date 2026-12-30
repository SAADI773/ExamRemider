package com.example

import com.example.data.Exam
import com.example.data.ReminderStage
import com.example.reminders.ExamAlarmScheduler
import com.example.reminders.LocalAlarmStore
import com.example.security.SecurityValidators
import com.example.ui.ExamViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class SecurityAndValidationTest {

    @Test
    fun `isSafeExternalHttpsUrl allows valid public https links`() {
        assertTrue(SecurityValidators.isSafeExternalHttpsUrl("https://www.khanacademy.org/math/calculus-2"))
        assertTrue(SecurityValidators.isSafeExternalHttpsUrl("https://developer.android.com/jetpack/compose"))
        assertTrue(SecurityValidators.isSafeExternalHttpsUrl("  https://example.edu/syllabus.pdf  "))
    }

    @Test
    fun `isSafeExternalHttpsUrl blocks insecure schemes, credentials, loopback, and private hosts`() {
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("http://example.com/notes"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("javascript:alert(1)"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("file:///etc/passwd"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://user:pass@example.com"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://localhost/admin"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://127.0.0.1:8080/api"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://169.254.169.254/latest/meta-data/"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://10.0.0.1/secret"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://172.16.0.5/internal"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://192.168.1.10/router"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://example.com/\nheader"))
        assertFalse(SecurityValidators.isSafeExternalHttpsUrl("https://example.com/" + "a".repeat(520)))
    }

    @Test
    fun `isSafeIdentifier permits normal ids and blocks injection or traversal`() {
        assertTrue(SecurityValidators.isSafeIdentifier("demo_calculus"))
        assertTrue(SecurityValidators.isSafeIdentifier("exam-abc_123"))
        assertTrue(SecurityValidators.isSafeIdentifier("550e8400-e29b-41d4-a716-446655440000"))

        assertFalse(SecurityValidators.isSafeIdentifier(""))
        assertFalse(SecurityValidators.isSafeIdentifier(null))
        assertFalse(SecurityValidators.isSafeIdentifier("../settings"))
        assertFalse(SecurityValidators.isSafeIdentifier("exam_1?foo=bar"))
        assertFalse(SecurityValidators.isSafeIdentifier("exam 1"))
        assertFalse(SecurityValidators.isSafeIdentifier("a".repeat(81)))
    }

    @Test
    fun `sanitizeDisplayText scrubs control chars and enforces length limit`() {
        val dirty = "  Server\nerror\u0000with\t\tcontrol   chars  "
        assertEquals("Server error with control chars", SecurityValidators.sanitizeDisplayText(dirty))
        assertEquals("abcde", SecurityValidators.sanitizeDisplayText("abcdefghij", maxLength = 5))
        assertEquals("", SecurityValidators.sanitizeDisplayText(null))
    }

    @Test
    fun `reminder stage offsets and alarm request codes are accurate and deterministic`() {
        val examTime = 1_800_000_000_000L
        assertEquals(examTime - TimeUnit.DAYS.toMillis(3), ReminderStage.THREE_DAYS.triggerTimeMillis(examTime))
        assertEquals(examTime - TimeUnit.DAYS.toMillis(2), ReminderStage.TWO_DAYS.triggerTimeMillis(examTime))
        assertEquals(examTime - TimeUnit.DAYS.toMillis(1), ReminderStage.ONE_DAY.triggerTimeMillis(examTime))
        assertEquals(examTime - TimeUnit.HOURS.toMillis(1), ReminderStage.ONE_HOUR.triggerTimeMillis(examTime))

        val r1 = ExamAlarmScheduler.requestCodeFor("exam_math", ReminderStage.THREE_DAYS)
        val r2 = ExamAlarmScheduler.requestCodeFor("exam_math", ReminderStage.THREE_DAYS)
        val r3 = ExamAlarmScheduler.requestCodeFor("exam_math", ReminderStage.ONE_HOUR)
        assertEquals(r1, r2)
        assertTrue(r1 >= 1 && r3 >= 1)
        assertNotEquals(r1, r3)
    }

    @Test
    fun `localAlarmStore builds only future enabled alarms for incomplete exams`() {
        val now = 1_700_000_000_000L
        val exams = listOf(
            Exam(
                id = "future_exam",
                title = "Physics Final",
                examTimeMillis = now + TimeUnit.DAYS.toMillis(4),
                remind3Days = true,
                remind2Days = false,
                remind1Day = true,
                remind1Hour = true,
                completed = false
            ),
            Exam(
                id = "done_exam",
                title = "History Quiz",
                examTimeMillis = now + TimeUnit.DAYS.toMillis(4),
                completed = true
            ),
            Exam(
                id = "past_exam",
                title = "Old Test",
                examTimeMillis = now - TimeUnit.HOURS.toMillis(2),
                completed = false
            )
        )

        val entries = LocalAlarmStore.fromExams(exams, now)
        assertEquals(3, entries.size)
        assertTrue(entries.all { it.examId == "future_exam" && it.triggerTimeMillis > now })
        assertFalse(entries.any { it.stage == ReminderStage.TWO_DAYS })
    }

    @Test
    fun `dayKeyOf handles invalid timestamps cleanly`() {
        assertEquals("", ExamViewModel.dayKeyOf(0L))
        assertEquals("", ExamViewModel.dayKeyOf(-100L))
        assertTrue(ExamViewModel.dayKeyOf(1_700_000_000_000L).matches(Regex("^\\d{4}-\\d{2}-\\d{2}$")))
    }
}
