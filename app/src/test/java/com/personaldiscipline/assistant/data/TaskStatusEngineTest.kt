package com.personaldiscipline.assistant.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class TaskStatusEngineTest {
    private val today = LocalDate.of(2026, 12, 23)

    @Test
    fun upcomingTaskStaysPendingBeforeItsStartTime() {
        assertEquals(
            DisplayStatus.UPCOMING,
            TaskStatusEngine.displayStatus(
                TaskStatus.PENDING, today, LocalTime.of(9, 0), null,
                LocalTime.of(8, 59), today
            )
        )
    }

    @Test
    fun taskWithoutDeadlineIsDueAfterStartRatherThanImmediatelyOverdue() {
        assertEquals(
            DisplayStatus.DUE_NOW,
            TaskStatusEngine.displayStatus(
                TaskStatus.PENDING, today, LocalTime.of(9, 0), null,
                LocalTime.of(9, 1), today
            )
        )
    }

    @Test
    fun deadlineMakesAnIncompleteTaskOverdue() {
        assertEquals(
            DisplayStatus.OVERDUE,
            TaskStatusEngine.displayStatus(
                TaskStatus.PENDING, today, LocalTime.of(9, 0), LocalTime.of(10, 0),
                LocalTime.of(10, 1), today
            )
        )
    }

    @Test
    fun completedAndSkippedTasksAreNotReclassified() {
        assertEquals(
            DisplayStatus.COMPLETED,
            TaskStatusEngine.displayStatus(
                TaskStatus.COMPLETED, today.minusDays(1), null, null,
                LocalTime.NOON, today
            )
        )
        assertEquals(
            DisplayStatus.SKIPPED,
            TaskStatusEngine.displayStatus(
                TaskStatus.SKIPPED, today.minusDays(1), null, null,
                LocalTime.NOON, today
            )
        )
    }

    @Test
    fun onlyPendingTasksPastDailyCutoffBecomeMissed() {
        assertTrue(
            TaskStatusEngine.shouldPersistAsMissed(
                TaskStatus.PENDING, today, today, LocalTime.of(23, 59, 59, 1)
            )
        )
        assertFalse(
            TaskStatusEngine.shouldPersistAsMissed(
                TaskStatus.COMPLETED, today, today, LocalTime.MAX
            )
        )
        assertFalse(
            TaskStatusEngine.shouldPersistAsMissed(
                TaskStatus.SKIPPED, today.minusDays(1), today, LocalTime.NOON
            )
        )
    }
}
