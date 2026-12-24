package com.personaldiscipline.assistant.data

import java.time.LocalDate

object TaskScheduleRules {
    fun isScheduled(task: TaskDefinition, date: LocalDate): Boolean {
        val weekdays = task.repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }
        return date.toString() >= task.validFrom &&
            (task.validUntil == null || date.toString() <= task.validUntil) &&
            date.dayOfWeek.value in weekdays
    }
}
