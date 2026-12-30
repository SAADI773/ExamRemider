package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Exam
import com.example.data.LocalExamRepository
import com.example.data.ReminderStage
import com.example.data.ScheduledAlertItem
import com.example.data.UserPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ExamFilter(val label: String) {
    ALL("All"),
    UPCOMING("Upcoming"),
    THIS_WEEK("7 Days"),
    COMPLETED("Done")
}

sealed interface AppDestination {
    data object Tabs : AppDestination
    data class ExamDetail(val examId: String) : AppDestination
    data class AddEditExam(val examId: String? = null) : AppDestination
}

enum class AppTab(val label: String) {
    EXAMS("Exams"),
    ALERTS("Alerts"),
    TODO("To-Do"),
    FOLDERS("Folders"),
    SETTINGS("Settings")
}

class ExamViewModel(
    private val repository: LocalExamRepository,
    private val accountId: String
) : ViewModel() {

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ExamFilter.UPCOMING)
    val selectedFilter: StateFlow<ExamFilter> = _selectedFilter.asStateFlow()

    /** Optional YYYY-MM-DD day key selected from the 7-day calendar strip. */
    private val _selectedDayKey = MutableStateFlow<String?>(null)
    val selectedDayKey: StateFlow<String?> = _selectedDayKey.asStateFlow()

    private val _retryTick = MutableStateFlow(0)

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val examsState: StateFlow<UiState<List<Exam>>> = _retryTick
        .flatMapLatest {
            repository.observeExams(accountId)
                .map<List<Exam>, UiState<List<Exam>>> { list ->
                    UiState.Success(
                        list.distinctBy { it.id }
                            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
                    )
                }
                .catch { throwable ->
                    emit(
                        UiState.Error(
                            throwable.message?.takeIf { it.isNotBlank() }
                                ?: "Unexpected error while loading exams."
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(accountId)
        .catch { emit(UserPreferences(accountId = accountId)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences(accountId = accountId)
        )

    val filteredExams: StateFlow<List<Exam>> = combine(
        examsState,
        searchQuery,
        selectedFilter,
        selectedDayKey,
        nowMillis
    ) { state, query, filter, dayKey, now ->
        val all = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val weekEnd = now + TimeUnit.DAYS.toMillis(7)
        val trimmed = query.trim().lowercase()

        all.filter { exam ->
            val inProgress = exam.isInProgress(now)
            val isActiveUpcoming = !exam.completed && (exam.examTimeMillis > now || inProgress)
            val matchesFilter = when {
                dayKey != null -> dayKeyOf(exam.examTimeMillis) == dayKey
                filter == ExamFilter.ALL -> true
                filter == ExamFilter.UPCOMING -> isActiveUpcoming
                filter == ExamFilter.THIS_WEEK -> isActiveUpcoming && exam.examTimeMillis <= weekEnd
                filter == ExamFilter.COMPLETED -> !isActiveUpcoming
                else -> true
            }
            val matchesQuery = trimmed.isEmpty() ||
                exam.title.lowercase().contains(trimmed) ||
                exam.courseCode.lowercase().contains(trimmed) ||
                exam.room.lowercase().contains(trimmed) ||
                exam.subject.label.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    val scheduledAlerts: StateFlow<List<ScheduledAlertItem>> = combine(
        examsState,
        nowMillis
    ) { state, now ->
        val all = (state as? UiState.Success)?.data ?: return@combine emptyList()
        buildList {
            for (exam in all) {
                if (exam.completed || exam.examTimeMillis <= now) continue
                for (stage in ReminderStage.entries) {
                    val trigger = stage.triggerTimeMillis(exam.examTimeMillis)
                    add(
                        ScheduledAlertItem(
                            exam = exam,
                            stage = stage,
                            triggerTimeMillis = trigger,
                            enabled = exam.isStageEnabled(stage),
                            alreadyPassed = trigger <= now
                        )
                    )
                }
            }
        }.sortedWith(
            compareBy<ScheduledAlertItem> { it.alreadyPassed }
                .thenBy { it.triggerTimeMillis }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = emptyList()
    )

    init {
        viewModelScope.launch {
            while (true) {
                _nowMillis.value = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectFilter(filter: ExamFilter) {
        _selectedDayKey.value = null
        _selectedFilter.value = filter
    }

    fun selectDayKey(dayKey: String?) {
        _selectedDayKey.value = if (_selectedDayKey.value == dayKey) null else dayKey
    }

    fun clearAllFilters() {
        _searchQuery.value = ""
        _selectedDayKey.value = null
        _selectedFilter.value = ExamFilter.UPCOMING
    }

    fun retryLoad() {
        _retryTick.value += 1
    }

    fun saveExam(draft: Exam, onSaved: (String) -> Unit) {
        if (_isSaving.value) return
        _isSaving.value = true
        val result = try {
            if (draft.id.isBlank()) {
                repository.createExam(accountId, draft)
            } else {
                repository.updateExam(accountId, draft).map { draft.id }
            }
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            _isSaving.value = false
        }
        result.onSuccess { savedId ->
            _feedback.tryEmit(
                if (draft.id.isBlank()) "Exam scheduled with your selected alerts"
                else "Exam & alerts updated"
            )
            onSaved(savedId)
        }.onFailure { error ->
            _feedback.tryEmit(error.message ?: "Could not save exam. Please try again.")
        }
    }

    fun toggleReminderStage(examId: String, stage: ReminderStage, enabled: Boolean) {
        runCatching { repository.toggleReminderStage(accountId, examId, stage, enabled) }
            .getOrElse { Result.failure(it) }
            .onSuccess {
                val stateWord = if (enabled) "enabled" else "muted"
                _feedback.tryEmit("${stage.fullLabel} alert $stateWord")
            }
            .onFailure { error ->
                _feedback.tryEmit(error.message ?: "Could not update reminder")
            }
    }

    fun toggleCompleted(examId: String, completed: Boolean) {
        runCatching { repository.toggleCompleted(accountId, examId, completed) }
            .getOrElse { Result.failure(it) }
            .onSuccess {
                _feedback.tryEmit(
                    if (completed) "Marked complete — alerts paused"
                    else "Exam reopened — alerts re-armed"
                )
            }
            .onFailure { error ->
                _feedback.tryEmit(error.message ?: "Could not update status")
            }
    }

    fun deleteExam(
        examId: String,
        emitRemovedFeedback: Boolean = true,
        onDeleted: () -> Unit
    ) {
        runCatching { repository.deleteExam(accountId, examId) }
            .getOrElse { Result.failure(it) }
            .onSuccess {
                if (emitRemovedFeedback) {
                    _feedback.tryEmit("Exam removed")
                }
                onDeleted()
            }
            .onFailure { error ->
                _feedback.tryEmit(error.message ?: "Could not delete exam")
            }
    }

    fun restoreExam(exam: Exam) {
        runCatching { repository.restoreExam(accountId, exam) }
            .getOrElse { Result.failure(it) }
            .onSuccess { _feedback.tryEmit("Restored \"${exam.title}\"") }
            .onFailure { _feedback.tryEmit(it.message ?: "Could not restore exam") }
    }

    fun restoreDemoExams() {
        runCatching { repository.restoreDemoExams() }
            .getOrElse { Result.failure(it) }
            .onSuccess { count ->
                clearAllFilters()
                _feedback.tryEmit("Demo schedule restored ($count sample exams)")
            }
            .onFailure { _feedback.tryEmit("Could not restore demo exams") }
    }

    fun updateDefaultPreferences(prefs: UserPreferences) {
        runCatching { repository.saveDefaultPreferences(accountId, prefs) }
    }

    fun emitFeedback(message: String) {
        _feedback.tryEmit(message)
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun dayKeyOf(millis: Long): String {
            if (millis <= 0L) return ""
            return runCatching {
                val cal = Calendar.getInstance().apply { timeInMillis = millis }
                val y = cal.get(Calendar.YEAR)
                val m = cal.get(Calendar.MONTH) + 1
                val d = cal.get(Calendar.DAY_OF_MONTH)
                "%04d-%02d-%02d".format(y, m, d)
            }.getOrDefault("")
        }
    }
}
