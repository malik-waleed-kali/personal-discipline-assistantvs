package com.personaldiscipline.assistant.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "task_definitions")
data class TaskDefinition(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Routine",
    val section: String,
    val scheduledTime: String? = null,
    val deadlineTime: String? = null,
    val durationMinutes: Int? = null,
    val priority: String = "Normal",
    val repeatDays: String = "1,2,3,4,5,6,7",
    val mandatory: Boolean = true,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val validFrom: String = "1970-01-01",
    val validUntil: String? = null
)

@Entity(
    tableName = "task_occurrences",
    indices = [Index(value = ["taskId", "scheduledDate"], unique = true)]
)
data class TaskOccurrence(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val scheduledDate: String,
    val titleSnapshot: String,
    val sectionSnapshot: String,
    val categorySnapshot: String,
    val descriptionSnapshot: String = "",
    val prioritySnapshot: String = "Normal",
    val mandatorySnapshot: Boolean = true,
    val durationMinutesSnapshot: Int? = null,
    val scheduledTime: String?,
    val deadlineTime: String?,
    val status: String = TaskStatus.PENDING.name,
    val manualStatus: Boolean = false,
    val completedAt: Long? = null,
    val actualDurationMinutes: Int? = null,
    val notes: String = "",
    val missedReason: String? = null
)

@Entity(
    tableName = "prayer_records",
    primaryKeys = ["prayerName", "scheduledDate"],
    indices = [Index(value = ["occurrenceId"], unique = true)]
)
data class PrayerRecord(
    val prayerName: String,
    val scheduledDate: String,
    val occurrenceId: Long,
    val prayerTime: String?,
    val status: String = TaskStatus.PENDING.name,
    val completedAt: Long? = null
)

@Entity(tableName = "daily_reviews")
data class DailyReview(
    @PrimaryKey val date: String,
    val rating: Int,
    val wentWell: String,
    val improveTomorrow: String,
    val personalNotes: String
)

enum class TaskStatus {
    PENDING,
    COMPLETED,
    SKIPPED,
    MISSED
}

enum class DisplayStatus {
    UPCOMING,
    DUE_NOW,
    OVERDUE,
    PENDING,
    COMPLETED,
    SKIPPED,
    MISSED
}

data class TaskDisplay(
    val definition: TaskDefinition,
    val occurrence: TaskOccurrence,
    val displayStatus: DisplayStatus
)

data class DaySummary(
    val total: Int,
    val completed: Int,
    val missed: Int,
    val skipped: Int
) {
    val completionPercent: Int
        get() = if (total == 0) 0 else (completed * 100) / total
}
