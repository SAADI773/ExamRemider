package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.Exam
import com.example.data.LocalExamRepository
import com.example.data.MaterialType
import com.example.data.ReminderStage
import com.example.data.StudyMaterial
import com.example.data.StudyWorkspaceRepository
import com.example.data.SubjectCategory
import com.example.data.TodoItem
import com.example.data.TodoPriority
import com.example.ui.components.EndOfPageFooter
import com.example.ui.theme.AppAccentPalette
import com.example.ui.theme.ExamReminderTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExamAppRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun freshContext(): Context = ApplicationProvider.getApplicationContext()

    @Test
    fun `local repository creates account, manages exams, and persists preferences`() = runTest {
        val context = freshContext()
        context.getSharedPreferences("exam_reminder_local_store", Context.MODE_PRIVATE).edit().clear().commit()
        val repo = LocalExamRepository(context)

        val account = repo.createAccount("Ali Khan", "ali@university.edu", "CS").getOrThrow()
        assertTrue(repo.createAccount("Duplicate", "ali@university.edu", "CS").isFailure)

        val examTime = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(5)
        val examId = repo.createExam(
            account.id,
            Exam(title = "Linear Algebra Midterm", courseCode = "MATH-210", examTimeMillis = examTime)
        ).getOrThrow()

        var list = repo.observeExams(account.id).first()
        assertEquals(1, list.size)
        assertEquals("Linear Algebra Midterm", list.first().title)

        repo.toggleReminderStage(account.id, examId, ReminderStage.TWO_DAYS, false)
        list = repo.observeExams(account.id).first()
        assertFalse(list.first().remind2Days)

        repo.toggleCompleted(account.id, examId, true)
        list = repo.observeExams(account.id).first()
        assertTrue(list.first().completed)

        val removed = list.first()
        repo.deleteExam(account.id, examId)
        assertTrue(repo.observeExams(account.id).first().isEmpty())

        repo.restoreExam(account.id, removed)
        assertEquals(1, repo.observeExams(account.id).first().size)

        repo.setThemeMode(ThemeMode.DARK)
        repo.setAccentPalette(AppAccentPalette.EMERALD)
        repo.setCatCompanionEnabled(false)
        assertEquals(ThemeMode.DARK, repo.themeMode.value)
        assertEquals(AppAccentPalette.EMERALD, repo.accentPalette.value)
        assertFalse(repo.catCompanionEnabled.value)
    }

    @Test
    fun `legacy plaintext supabase session is purged from local store prefs`() {
        val context = freshContext()
        val prefs = context.getSharedPreferences("exam_reminder_local_store", Context.MODE_PRIVATE)
        prefs.edit().clear().putString(
            "supabase_session_json",
            """{"userId":"u1","email":"a@b.com","fullName":"A","department":"CS","accessToken":"tok","refreshToken":"ref","expiresAtMillis":9999999999999}"""
        ).commit()

        val repo = LocalExamRepository(context)
        assertNull(
            "Legacy plaintext token must be removed immediately after loading",
            prefs.getString("supabase_session_json", null)
        )
        repo.signOut()
    }

    @Test
    fun `workspace repository manages todos, folders, and rejects insecure links`() = runTest {
        val context = freshContext()
        context.getSharedPreferences("exam_reminder_workspace_store", Context.MODE_PRIVATE).edit().clear().commit()
        val ws = StudyWorkspaceRepository(context)
        val acct = "test_student_1"

        assertTrue(ws.addTodo(acct, TodoItem(title = "   ")).isFailure)
        val todo = ws.addTodo(
            acct,
            TodoItem(title = "Revise Chapter 4", priority = TodoPriority.HIGH, subjectKey = SubjectCategory.MATH.key)
        ).getOrThrow()

        ws.toggleTodo(acct, todo.id, true)
        assertTrue(ws.observeTodos(acct).first().first().completed)
        ws.clearCompletedTodos(acct)
        assertTrue(ws.observeTodos(acct).first().isEmpty())

        val folder = ws.createFolder(acct, "Algorithms", "Trees & Graphs", SubjectCategory.CS.key).getOrThrow()

        // Insecure links must be rejected
        assertTrue(
            ws.addMaterial(
                acct,
                StudyMaterial(folderId = folder.id, title = "HTTP Link", type = MaterialType.LINK, url = "http://example.com")
            ).isFailure
        )
        assertTrue(
            ws.addMaterial(
                acct,
                StudyMaterial(folderId = folder.id, title = "JS Link", type = MaterialType.LINK, url = "javascript:alert(1)")
            ).isFailure
        )
        assertTrue(
            ws.addMaterial(
                acct,
                StudyMaterial(folderId = folder.id, title = "Metadata", type = MaterialType.LINK, url = "https://169.254.169.254/")
            ).isFailure
        )

        // Safe HTTPS link succeeds and deletes with parent folder
        assertTrue(
            ws.addMaterial(
                acct,
                StudyMaterial(
                    folderId = folder.id,
                    title = "MIT OpenCourseWare",
                    type = MaterialType.LINK,
                    url = "https://ocw.mit.edu/"
                )
            ).isSuccess
        )
        assertEquals(1, ws.observeMaterials(acct).first().size)

        ws.deleteFolder(acct, folder.id)
        assertTrue(ws.observeFolders(acct).first().isEmpty())
        assertTrue(ws.observeMaterials(acct).first().isEmpty())
    }

    @Test
    fun `end of page footer displays clear message and handles tap to top`() {
        var scrolledTop = false
        composeTestRule.setContent {
            ExamReminderTheme(themeMode = ThemeMode.LIGHT) {
                EndOfPageFooter(
                    isAtEnd = true,
                    endPulseTick = 1,
                    title = "End of exams",
                    subtitle = "No more exams below",
                    onScrollToTop = { scrolledTop = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("end_of_page_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithText("End of exams").assertIsDisplayed()
        composeTestRule.onNodeWithText("End of exams").performClick()
        composeTestRule.waitForIdle()
        assertTrue(scrolledTop)
    }
}
