package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Exam
import com.example.data.ExamDataSource
import com.example.data.ReminderStage
import com.example.data.ScheduledAlertItem
import com.example.data.UserPreferences
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    SETTINGS("Settings")
}

class ExamViewModel(
    private val repository: ExamDataSource,
    private val currentUserId: String
) : ViewModel() {

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(ExamFilter.UPCOMING)
    val selectedFilter: StateFlow<ExamFilter> = _selectedFilter.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    val examsState: StateFlow<UiState<List<Exam>>> = repository.observeExams(currentUserId)
        .map<List<Exam>, UiState<List<Exam>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing exams", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load exams. Please retry."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val preferencesState: StateFlow<UserPreferences> = repository.observePreferences(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing preferences", firestoreError ?: error)
            emit(UserPreferences(userId = currentUserId))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UserPreferences(userId = currentUserId)
        )

    val filteredExams: StateFlow<List<Exam>> = combine(
        examsState,
        searchQuery,
        selectedFilter,
        nowMillis
    ) { state, query, filter, now ->
        val all = (state as? UiState.Success)?.data ?: return@combine emptyList()
        val weekEnd = now + TimeUnit.DAYS.toMillis(7)
        val trimmed = query.trim().lowercase()

        all.filter { exam ->
            val matchesFilter = when (filter) {
                ExamFilter.ALL -> true
                ExamFilter.UPCOMING -> !exam.completed && exam.examTimeMillis > now - TimeUnit.HOURS.toMillis(2)
                ExamFilter.THIS_WEEK -> !exam.completed && exam.examTimeMillis in (now - TimeUnit.HOURS.toMillis(2))..weekEnd
                ExamFilter.COMPLETED -> exam.completed || exam.examTimeMillis <= now - TimeUnit.HOURS.toMillis(2)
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
        _selectedFilter.value = filter
    }

    fun saveExam(draft: Exam, onSaved: (String) -> Unit) {
        if (_isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (draft.id.isBlank()) {
                repository.createExam(draft)
            } else {
                repository.updateExam(draft).map { draft.id }
            }
            _isSaving.value = false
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
    }

    fun toggleReminderStage(examId: String, stage: ReminderStage, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleReminderStage(examId, stage, enabled)
                .onSuccess {
                    val stateWord = if (enabled) "enabled" else "muted"
                    _feedback.tryEmit("${stage.fullLabel} alert $stateWord")
                }
                .onFailure { error ->
                    _feedback.tryEmit(error.message ?: "Could not update reminder")
                }
        }
    }

    fun toggleCompleted(examId: String, completed: Boolean) {
        viewModelScope.launch {
            repository.toggleCompleted(examId, completed)
                .onSuccess {
                    _feedback.tryEmit(
                        if (completed) "Marked complete — alerts cancelled"
                        else "Exam reopened — alerts re-armed"
                    )
                }
                .onFailure { error ->
                    _feedback.tryEmit(error.message ?: "Could not update status")
                }
        }
    }

    fun deleteExam(examId: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteExam(examId)
                .onSuccess {
                    _feedback.tryEmit("Exam removed")
                    onDeleted()
                }
                .onFailure { error ->
                    _feedback.tryEmit(error.message ?: "Could not delete exam")
                }
        }
    }

    fun updateDefaultPreferences(prefs: UserPreferences) {
        viewModelScope.launch {
            repository.saveDefaultPreferences(prefs)
                .onFailure { error ->
                    _feedback.tryEmit(error.message ?: "Could not save defaults")
                }
        }
    }

    fun emitFeedback(message: String) {
        _feedback.tryEmit(message)
    }

    private companion object {
        const val TAG = "ExamViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
