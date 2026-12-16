package com.kodraliu.localrock.ui.vacuum

import com.kodraliu.localrock.shared.vacuum.RoutineSchedule
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber

private val DAY_NAMES = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

/** When the next of [schedules] runs after [now]: "15:00" today, else "tomorrow 15:00" or "Fri 15:00". Null with none on. */
internal fun nextCleanLabel(schedules: List<RoutineSchedule>, now: LocalDateTime): String? {
    val today = now.dayOfWeek.isoDayNumber % 7
    val minuteNow = now.hour * 60 + now.minute
    // Day 7 is today again, for a weekly run whose time has already passed.
    val (day, minute) = schedules.filter { it.enabled }.flatMap { s ->
        (0..7).filter { (today + it) % 7 in s.days }.map { it to s.hour * 60 + s.minute }
    }.filter { (day, minute) -> day > 0 || minute > minuteNow }.minByOrNull { (day, minute) -> day * 1440 + minute } ?: return null
    val time = "${(minute / 60).toString().padStart(2, '0')}:${(minute % 60).toString().padStart(2, '0')}"
    return when (day) {
        0 -> time
        1 -> "tomorrow $time"
        else -> "${DAY_NAMES[(today + day) % 7]} $time"
    }
}
