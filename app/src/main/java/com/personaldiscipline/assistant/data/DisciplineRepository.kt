package com.personaldiscipline.assistant.data

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalTime

class DisciplineRepository(private val database: AppDatabase) {
    private val taskDao = database.taskDao()
    private val prayerDao = database.prayerDao()
    private val reviewDao = database.reviewDao()

    val definitions: Flow<List<TaskDefinition>> = taskDao.observeAll()

    fun occurrences(date: LocalDate): Flow<List<TaskOccurrence>> =
        taskDao.observeOccurrences(date.toString())

    fun prayers(date: LocalDate): Flow<List<PrayerRecord>> =
        prayerDao.observeForDate(date.toString())

    suspend fun initialize() {
        database.seedIfEmpty()
    }

    suspend fun ensureOccurrences(date: LocalDate) {
        database.withTransaction {
            taskDao.activeTasks()
                .filter { task -> TaskScheduleRules.isScheduled(task, date) }
                .forEach { task ->
                    taskDao.insertOccurrence(
                        TaskOccurrence(
                            taskId = task.id,
                            scheduledDate = date.toString(),
                            titleSnapshot = task.title,
                            sectionSnapshot = task.section,
                            categorySnapshot = task.category,
                            descriptionSnapshot = task.description,
                            prioritySnapshot = task.priority,
                            mandatorySnapshot = task.mandatory,
                            durationMinutesSnapshot = task.durationMinutes,
                            scheduledTime = task.scheduledTime,
                            deadlineTime = task.deadlineTime
                        )
                    )
                    val occurrence = taskDao.occurrence(task.id, date.toString()) ?: return@forEach
                    val prayerName = prayerNameFor(task.title) ?: return@forEach
                    if (prayerDao.byOccurrence(occurrence.id) == null) {
                        prayerDao.save(
                            PrayerRecord(
                                prayerName = prayerName,
                                scheduledDate = date.toString(),
                                occurrenceId = occurrence.id,
                                prayerTime = occurrence.scheduledTime,
                                status = occurrence.status,
                                completedAt = occurrence.completedAt
                            )
                        )
                    }
                }
        }
    }

    suspend fun saveTask(task: TaskDefinition): Long = database.withTransaction {
        val savedId = taskDao.saveTask(task)
        val id = if (task.id == 0L) savedId else task.id
        val saved = taskDao.taskById(id) ?: task.copy(id = id)
        taskDao.pendingOccurrencesForTask(id, LocalDate.now().toString()).forEach { old ->
            val occurrenceDate = LocalDate.parse(old.scheduledDate)
            if (!saved.active || !TaskScheduleRules.isScheduled(saved, occurrenceDate)) {
                prayerDao.deleteByOccurrence(old.id)
                taskDao.deleteOccurrence(old.id)
                return@forEach
            }
            val updated = old.copy(
                titleSnapshot = saved.title,
                sectionSnapshot = saved.section,
                categorySnapshot = saved.category,
                descriptionSnapshot = saved.description,
                prioritySnapshot = saved.priority,
                mandatorySnapshot = saved.mandatory,
                durationMinutesSnapshot = saved.durationMinutes,
                scheduledTime = saved.scheduledTime,
                deadlineTime = saved.deadlineTime
            )
            taskDao.updateOccurrence(updated)
            prayerDao.byOccurrence(old.id)?.let { prayer ->
                prayerDao.save(prayer.copy(prayerTime = updated.scheduledTime))
            }
        }
        id
    }

    suspend fun archiveTask(id: Long) {
        database.withTransaction {
            taskDao.archiveTask(id)
            taskDao.pendingOccurrencesForTask(id, LocalDate.now().toString()).forEach { occurrence ->
                prayerDao.deleteByOccurrence(occurrence.id)
                taskDao.deleteOccurrence(occurrence.id)
            }
        }
    }

    suspend fun swapTaskOrder(firstId: Long, secondId: Long) {
        database.withTransaction {
            val first = taskDao.taskById(firstId) ?: return@withTransaction
            val second = taskDao.taskById(secondId) ?: return@withTransaction
            taskDao.saveTask(first.copy(sortOrder = second.sortOrder))
            taskDao.saveTask(second.copy(sortOrder = first.sortOrder))
        }
    }

    suspend fun setStatus(occurrence: TaskOccurrence, status: TaskStatus, nowMillis: Long = System.currentTimeMillis()) {
        database.withTransaction {
            val updated = occurrence.copy(
                status = status.name,
                manualStatus = true,
                completedAt = if (status == TaskStatus.COMPLETED) nowMillis else null
            )
            taskDao.updateOccurrence(updated)
            prayerDao.byOccurrence(occurrence.id)?.let { prayer ->
                prayerDao.save(
                    prayer.copy(
                        status = status.name,
                        completedAt = updated.completedAt
                    )
                )
            }
        }
    }

    suspend fun restoreOccurrence(occurrence: TaskOccurrence, expectedCurrentStatus: TaskStatus) {
        database.withTransaction {
            val current = taskDao.occurrenceById(occurrence.id) ?: return@withTransaction
            if (current.status != expectedCurrentStatus.name) return@withTransaction
            taskDao.updateOccurrence(occurrence)
            prayerDao.byOccurrence(occurrence.id)?.let { prayer ->
                prayerDao.save(
                    prayer.copy(
                        status = occurrence.status,
                        completedAt = occurrence.completedAt
                    )
                )
            }
        }
    }

    suspend fun refreshMissed(today: LocalDate, now: LocalTime, dayEnd: LocalTime = LocalTime.of(23, 59, 59)) {
        database.withTransaction {
            val occurrences = taskDao.pendingBefore(today.toString()) +
                taskDao.occurrencesBetween(today.toString(), today.plusDays(1).toString())
            occurrences.forEach { occurrence ->
                val date = LocalDate.parse(occurrence.scheduledDate)
                val status = runCatching { TaskStatus.valueOf(occurrence.status) }.getOrDefault(TaskStatus.PENDING)
                if (!occurrence.manualStatus &&
                    TaskStatusEngine.shouldPersistAsMissed(status, date, today, now, dayEnd)
                ) {
                    val missed = occurrence.copy(status = TaskStatus.MISSED.name)
                    taskDao.updateOccurrence(missed)
                    prayerDao.byOccurrence(occurrence.id)?.let { prayer ->
                        prayerDao.save(prayer.copy(status = TaskStatus.MISSED.name, completedAt = null))
                    }
                }
            }
        }
    }

    suspend fun saveReview(review: DailyReview) {
        reviewDao.save(review)
    }

    suspend fun review(date: LocalDate): DailyReview? = reviewDao.review(date.toString())

    suspend fun occurrencesBetween(start: LocalDate, until: LocalDate): List<TaskOccurrence> =
        taskDao.occurrencesBetween(start.toString(), until.toString())

    private fun prayerNameFor(title: String): String? = when {
        title.startsWith("Fajr Prayer") -> "Fajr"
        title.startsWith("Zuhr Prayer") -> "Zuhr"
        title.startsWith("Asr Prayer") -> "Asr"
        title.startsWith("Maghrib Prayer") -> "Maghrib"
        title.startsWith("Isha Prayer") -> "Isha"
        title.startsWith("Tahajjud") -> "Tahajjud"
        else -> null
    }
}
