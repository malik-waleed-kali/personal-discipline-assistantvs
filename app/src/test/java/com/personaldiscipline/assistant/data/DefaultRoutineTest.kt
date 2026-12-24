package com.personaldiscipline.assistant.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DefaultRoutineTest {
    @Test
    fun defaultRoutineContainsExactlyTwentySixTasksAndFourSections() {
        assertEquals(26, DefaultRoutine.tasks.size)
        assertEquals(4, DefaultRoutine.sections.size)
        assertEquals(26, DefaultRoutine.tasks.map { it.title }.distinct().size)
    }

    @Test
    fun onlyExplicitDefaultTimesAreAssigned() {
        assertEquals("04:00", DefaultRoutine.tasks.single { it.title == "Wake Up" }.scheduledTime)
        assertEquals("21:00", DefaultRoutine.tasks.single { it.title == "Sleep" }.scheduledTime)
        assertTrue(DefaultRoutine.tasks.filter { it.title !in listOf("Wake Up", "Sleep") }.all { it.scheduledTime == null })
    }

    @Test
    fun weeklyRepeatScheduleRespectsWeekdaysAndValidityDates() {
        val monday = LocalDate.of(2026, 12, 21)
        val task = DefaultRoutine.tasks.first().copy(repeatDays = "1,3,5")

        assertTrue(TaskScheduleRules.isScheduled(task, monday))
        assertFalse(TaskScheduleRules.isScheduled(task, monday.plusDays(1)))
        assertFalse(TaskScheduleRules.isScheduled(task.copy(validFrom = "2026-12-22"), monday))
        assertFalse(TaskScheduleRules.isScheduled(task.copy(validUntil = "2026-12-20"), monday))
    }

    @Test
    fun trainingCycleMatchesSpecifiedSevenDayOutline() {
        assertEquals(7, TrainingSplit.days.size)
        assertEquals(listOf(3, 6, 7), TrainingSplit.days.filter { it.restDay }.map { it.day })
        assertEquals("(A) Upper Body — V-Taper Focus", TrainingSplit.days[0].title)
        assertEquals("(B) Lower Body & Core", TrainingSplit.days[4].title)
    }
}
