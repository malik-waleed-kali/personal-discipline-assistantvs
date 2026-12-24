package com.personaldiscipline.assistant.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.withTransaction

@Dao
interface TaskDao {
    @Query("SELECT * FROM task_definitions ORDER BY sortOrder, id")
    fun observeAll(): kotlinx.coroutines.flow.Flow<List<TaskDefinition>>

    @Query("SELECT * FROM task_definitions WHERE active = 1 ORDER BY sortOrder, id")
    suspend fun activeTasks(): List<TaskDefinition>

    @Query("SELECT * FROM task_definitions WHERE id = :id LIMIT 1")
    suspend fun taskById(id: Long): TaskDefinition?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTask(task: TaskDefinition): Long

    @Query("UPDATE task_definitions SET active = 0 WHERE id = :id")
    suspend fun archiveTask(id: Long)

    @Query("SELECT * FROM task_occurrences WHERE scheduledDate = :date ORDER BY id")
    fun observeOccurrences(date: String): kotlinx.coroutines.flow.Flow<List<TaskOccurrence>>

    @Query("SELECT * FROM task_occurrences WHERE taskId = :taskId AND scheduledDate = :date LIMIT 1")
    suspend fun occurrence(taskId: Long, date: String): TaskOccurrence?

    @Query("SELECT * FROM task_occurrences WHERE id = :id LIMIT 1")
    suspend fun occurrenceById(id: Long): TaskOccurrence?

    @Query("SELECT * FROM task_occurrences WHERE scheduledDate >= :from AND scheduledDate < :until")
    suspend fun occurrencesBetween(from: String, until: String): List<TaskOccurrence>

    @Query("SELECT * FROM task_occurrences WHERE scheduledDate < :date AND status = 'PENDING' AND manualStatus = 0")
    suspend fun pendingBefore(date: String): List<TaskOccurrence>

    @Query("SELECT * FROM task_occurrences WHERE taskId = :taskId AND scheduledDate >= :from AND status = 'PENDING'")
    suspend fun pendingOccurrencesForTask(taskId: Long, from: String): List<TaskOccurrence>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOccurrence(occurrence: TaskOccurrence): Long

    @Update
    suspend fun updateOccurrence(occurrence: TaskOccurrence)

    @Query("DELETE FROM task_occurrences WHERE id = :id")
    suspend fun deleteOccurrence(id: Long)

    @Query("SELECT COUNT(*) FROM task_definitions")
    suspend fun definitionCount(): Int
}

@Dao
interface PrayerDao {
    @Query("SELECT * FROM prayer_records WHERE scheduledDate = :date ORDER BY prayerTime, prayerName")
    fun observeForDate(date: String): kotlinx.coroutines.flow.Flow<List<PrayerRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(record: PrayerRecord)

    @Query("SELECT * FROM prayer_records WHERE occurrenceId = :occurrenceId LIMIT 1")
    suspend fun byOccurrence(occurrenceId: Long): PrayerRecord?

    @Query("DELETE FROM prayer_records WHERE occurrenceId = :occurrenceId")
    suspend fun deleteByOccurrence(occurrenceId: Long)
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM daily_reviews WHERE date = :date LIMIT 1")
    suspend fun review(date: String): DailyReview?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(review: DailyReview)
}

@Database(
    entities = [TaskDefinition::class, TaskOccurrence::class, PrayerRecord::class, DailyReview::class],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun prayerDao(): PrayerDao
    abstract fun reviewDao(): ReviewDao

    suspend fun seedIfEmpty() {
        withTransaction {
            if (taskDao().definitionCount() == 0) {
                DefaultRoutine.tasks.forEach { taskDao().saveTask(it) }
            }
        }
    }
}
