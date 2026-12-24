package com.personaldiscipline.assistant.data

import java.time.LocalDate
import java.time.LocalTime

object TaskStatusEngine {
    fun displayStatus(
        status: TaskStatus,
        scheduledDate: LocalDate,
        scheduledTime: LocalTime?,
        deadlineTime: LocalTime?,
        now: LocalTime,
        today: LocalDate,
        dayEnd: LocalTime = LocalTime.of(23, 59, 59)
    ): DisplayStatus {
        when (status) {
            TaskStatus.COMPLETED -> return DisplayStatus.COMPLETED
            TaskStatus.SKIPPED -> return DisplayStatus.SKIPPED
            TaskStatus.MISSED -> return DisplayStatus.MISSED
            TaskStatus.PENDING -> Unit
        }

        if (scheduledDate.isBefore(today)) return DisplayStatus.MISSED
        if (scheduledDate.isAfter(today)) return DisplayStatus.UPCOMING
        if (now.isAfter(dayEnd)) return DisplayStatus.MISSED

        if (deadlineTime != null && now.isAfter(deadlineTime)) return DisplayStatus.OVERDUE
        if (scheduledTime != null && now.isBefore(scheduledTime)) return DisplayStatus.UPCOMING
        if (scheduledTime != null) return DisplayStatus.DUE_NOW
        return DisplayStatus.PENDING
    }

    fun shouldPersistAsMissed(
        status: TaskStatus,
        scheduledDate: LocalDate,
        today: LocalDate,
        now: LocalTime,
        dayEnd: LocalTime = LocalTime.of(23, 59, 59)
    ): Boolean =
        status == TaskStatus.PENDING &&
            (scheduledDate.isBefore(today) || (scheduledDate == today && now.isAfter(dayEnd)))
}
