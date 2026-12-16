package com.kodraliu.localrock.ui.vacuum

import com.kodraliu.localrock.shared.vacuum.RoutineSchedule
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class NextCleanTest {
    // A Wednesday.
    private val now = LocalDateTime(2026, 12, 16, 14, 20)
    private fun at(hour: Int, minute: Int = 0, days: Set<Int> = (0..6).toSet(), enabled: Boolean = true) =
        RoutineSchedule(id = 1, hour = hour, minute = minute, days = days, enabled = enabled, timeZoneId = "Australia/Melbourne")

    @Test
    fun the_soonest_run_still_to_come_is_named() {
        assertEquals("15:00", nextCleanLabel(listOf(at(3), at(15)), now))
        assertEquals("tomorrow 03:00", nextCleanLabel(listOf(at(3), at(14, 20)), now))
        assertEquals("Fri 09:05", nextCleanLabel(listOf(at(9, 5, days = setOf(5))), now))
        assertEquals("Wed 09:00", nextCleanLabel(listOf(at(9, days = setOf(3))), now))
    }

    @Test
    fun nothing_is_named_without_a_schedule_that_is_on() {
        assertEquals(null, nextCleanLabel(emptyList(), now))
        assertEquals(null, nextCleanLabel(listOf(at(15, enabled = false), at(16, days = emptySet())), now))
    }
}
