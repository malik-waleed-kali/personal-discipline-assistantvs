package com.personaldiscipline.assistant.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personaldiscipline.assistant.data.DailyReview
import com.personaldiscipline.assistant.data.DaySummary
import com.personaldiscipline.assistant.data.DisciplineRepository
import com.personaldiscipline.assistant.data.DisplayStatus
import com.personaldiscipline.assistant.data.TaskDefinition
import com.personaldiscipline.assistant.data.TaskDisplay
import com.personaldiscipline.assistant.data.TaskStatus
import com.personaldiscipline.assistant.data.TaskStatusEngine
import com.personaldiscipline.assistant.data.UserPreferences
import com.personaldiscipline.assistant.data.UserPreferencesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class HomeState(
    val selectedDate: LocalDate = LocalDate.now(),
    val tasks: List<TaskDisplay> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val review: DailyReview? = null,
    val message: String? = null
) {
    val summary: DaySummary
        get() = DaySummary(
            total = tasks.size,
            completed = tasks.count { it.occurrence.status == TaskStatus.COMPLETED.name },
            missed = tasks.count { it.occurrence.status == TaskStatus.MISSED.name },
            skipped = tasks.count { it.occurrence.status == TaskStatus.SKIPPED.name }
        )
}

class DisciplineViewModel(
    private val repository: DisciplineRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {
    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val clockPulse = MutableStateFlow(0L)
    private val review = MutableStateFlow<DailyReview?>(null)
    private val message = MutableStateFlow<String?>(null)
    private val calendarSummaries = MutableStateFlow<Map<String, DaySummary>>(emptyMap())
    val calendar: StateFlow<Map<String, DaySummary>> = calendarSummaries.asStateFlow()
    val definitions: StateFlow<List<TaskDefinition>> = repository.definitions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val dateTasks = selectedDate.flatMapLatest { date ->
        combine(repository.definitions, repository.occurrences(date), clockPulse) { definitions, occurrences, _ ->
            val now = LocalTime.now()
            occurrences.mapNotNull { occurrence ->
                val definition = definitions.firstOrNull { it.id == occurrence.taskId } ?: return@mapNotNull null
                val stored = runCatching { TaskStatus.valueOf(occurrence.status) }.getOrDefault(TaskStatus.PENDING)
                if (!definition.active &&
                    occurrence.scheduledDate >= LocalDate.now().toString() &&
                    stored == TaskStatus.PENDING
                ) return@mapNotNull null
                val displayState = TaskStatusEngine.displayStatus(
                    status = stored,
                    scheduledDate = date,
                    scheduledTime = occurrence.scheduledTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
                    deadlineTime = occurrence.deadlineTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() },
                    now = now,
                    today = LocalDate.now()
                )
                TaskDisplay(
                    definition = definition,
                    occurrence = occurrence,
                    displayStatus = displayState
                )
            }.sortedWith(compareBy<TaskDisplay>({ it.definition.sortOrder }, { it.definition.id }))
        }
    }

    val state: StateFlow<HomeState> = combine(
        selectedDate,
        dateTasks,
        preferencesRepository.preferences,
        review,
        message
    ) { date, tasks, preferences, dailyReview, currentMessage ->
        HomeState(date, tasks, preferences, dailyReview, currentMessage)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())

    init {
        viewModelScope.launch {
            try {
                repository.initialize()
                repository.refreshMissed(LocalDate.now(), LocalTime.now())
                repository.ensureOccurrences(selectedDate.value)
                loadReview(selectedDate.value)
                loadCalendar(selectedDate.value)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                message.value = "Could not load your routine. Please restart the app and try again."
            }
        }
        viewModelScope.launch {
            var lastDate = LocalDate.now()
            while (isActive) {
                delay(30_000)
                clockPulse.value += 1
                val currentDate = LocalDate.now()
                if (currentDate != lastDate) {
                    try {
                        repository.refreshMissed(currentDate, LocalTime.now())
                        if (selectedDate.value == lastDate) selectDate(currentDate)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        message.value = "Could not refresh today's task statuses."
                    }
                    lastDate = currentDate
                }
            }
        }
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        viewModelScope.launch {
            runSafely("Could not load this date's routine.") {
                repository.ensureOccurrences(date)
                loadReview(date)
                loadCalendar(date)
            }
        }
    }

    fun moveDate(days: Long) = selectDate(selectedDate.value.plusDays(days))

    fun setStatus(task: TaskDisplay, status: TaskStatus) {
        viewModelScope.launch {
            runSafely("Could not update this task. Please try again.") {
                repository.setStatus(task.occurrence, status)
                loadCalendar(selectedDate.value)
                message.value = null
            }
        }
    }

    fun undoStatus(task: TaskDisplay, expectedCurrentStatus: TaskStatus) {
        viewModelScope.launch {
            runSafely("Could not undo that task update.") {
                repository.restoreOccurrence(task.occurrence, expectedCurrentStatus)
            }
        }
    }

    fun saveTask(task: TaskDefinition) {
        viewModelScope.launch {
            runSafely("Could not save this task. Please check the details.") {
                repository.saveTask(task)
                repository.ensureOccurrences(selectedDate.value)
                loadCalendar(selectedDate.value)
                message.value = null
            }
        }
    }

    fun archiveTask(id: Long) {
        viewModelScope.launch {
            runSafely("Could not disable this task.") {
                repository.archiveTask(id)
                loadCalendar(selectedDate.value)
                message.value = "Task disabled. Past records are preserved."
            }
        }
    }

    fun reorder(task: TaskDisplay, direction: Int) {
        val siblings = state.value.tasks
            .filter { it.definition.section == task.definition.section }
            .sortedBy { it.definition.sortOrder }
        val currentIndex = siblings.indexOfFirst { it.definition.id == task.definition.id }
        val other = siblings.getOrNull(currentIndex + direction) ?: return
        viewModelScope.launch {
            runSafely("Could not reorder tasks.") {
                repository.swapTaskOrder(task.definition.id, other.definition.id)
            }
        }
    }

    fun saveReview(rating: Int, wentWell: String, improveTomorrow: String, notes: String) {
        viewModelScope.launch {
            runSafely("Could not save your reflection.") {
                repository.saveReview(
                    DailyReview(
                        date = selectedDate.value.toString(),
                        rating = rating.coerceIn(1, 5),
                        wentWell = wentWell,
                        improveTomorrow = improveTomorrow,
                        personalNotes = notes
                    )
                )
                loadReview(selectedDate.value)
                message.value = "Reflection saved on this device."
            }
        }
    }

    fun updateName(name: String) {
        viewModelScope.launch {
            runSafely("Could not update your profile.") { preferencesRepository.updateName(name) }
        }
    }

    fun updateTheme(theme: String) {
        viewModelScope.launch {
            runSafely("Could not save the theme preference.") { preferencesRepository.updateTheme(theme) }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private suspend fun loadReview(date: LocalDate) {
        review.value = repository.review(date)
    }

    private suspend fun loadCalendar(date: LocalDate) {
        val firstDay = date.withDayOfMonth(1)
        val nextMonth = firstDay.plusMonths(1)
        val rows = repository.occurrencesBetween(firstDay, nextMonth)
        calendarSummaries.value = rows.groupBy { it.scheduledDate }.mapValues { (_, occurrences) ->
            DaySummary(
                total = occurrences.size,
                completed = occurrences.count { it.status == TaskStatus.COMPLETED.name },
                missed = occurrences.count { it.status == TaskStatus.MISSED.name },
                skipped = occurrences.count { it.status == TaskStatus.SKIPPED.name }
            )
        }
    }

    private suspend fun runSafely(errorMessage: String, action: suspend () -> Unit) {
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            message.value = errorMessage
        }
    }
}
