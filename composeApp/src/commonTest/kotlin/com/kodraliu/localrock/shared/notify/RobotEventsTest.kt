package com.kodraliu.localrock.shared.notify

import com.kodraliu.localrock.shared.vacuum.CarePart
import com.kodraliu.localrock.shared.vacuum.ConsumableStatus
import com.kodraliu.localrock.shared.vacuum.DockErrorCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStateCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStatus
import com.kodraliu.localrock.shared.vacuum.dockProblems
import com.kodraliu.localrock.shared.vacuum.partsDue
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class RobotEventsTest {

    private val docked = VacuumStatus(state = VacuumStateCodes.CHARGING, errorCode = 0, dockErrorStatus = 0, inCleaning = 0)
    private val cleaning = docked.copy(state = VacuumStateCodes.CLEANING, inCleaning = 1)

    private fun events(vararg statuses: VacuumStatus): List<RobotEvent> {
        val detector = RobotEventDetector()
        return statuses.flatMap { detector.update(it) }
    }

    @Test
    fun what_is_already_wrong_when_watching_starts_is_not_announced() {
        assertEquals(emptyList(), events(docked.copy(errorCode = 8, dockErrorStatus = DockErrorCodes.WATER_EMPTY)))
    }

    @Test
    fun a_new_error_is_announced_once() {
        val stuck = cleaning.copy(state = VacuumStateCodes.ERROR, errorCode = 8)
        assertEquals(listOf(RobotEvent.Error(8)), events(cleaning, stuck, stuck))
    }

    @Test
    fun an_error_that_changes_or_comes_back_is_announced_again() {
        val stuck = cleaning.copy(errorCode = 8)
        val brush = cleaning.copy(errorCode = 5)
        assertEquals(
            listOf(RobotEvent.Error(8), RobotEvent.Error(5), RobotEvent.Error(8)),
            events(cleaning, stuck, brush, cleaning, stuck),
        )
    }

    @Test
    fun an_error_pushed_before_any_status_is_known_is_not_announced() {
        assertEquals(emptyList(), events(VacuumStatus(errorCode = 8)))
    }

    @Test
    fun dock_problems_are_announced_when_they_appear() {
        val empty = docked.copy(dockErrorStatus = DockErrorCodes.WATER_EMPTY)
        val full = docked.copy(dockErrorStatus = DockErrorCodes.DIRTY_TANK_FULL)
        assertEquals(
            listOf(RobotEvent.DockAlert(DockErrorCodes.WATER_EMPTY), RobotEvent.DockAlert(DockErrorCodes.DIRTY_TANK_FULL)),
            events(docked, empty, empty, full),
        )
    }

    // dss as the a226 sent it: 1188 with the clean water empty, 1192 once refilled. 1124 is 1188 with the bag bits at 1.
    @Test
    fun a_dust_bag_problem_hidden_behind_the_water_code_is_announced() {
        val fine = docked.copy(dockStatus = 1192)
        val water = docked.copy(dockErrorStatus = DockErrorCodes.WATER_EMPTY, dockStatus = 1188)
        val both = water.copy(dockStatus = 1124)
        assertEquals(listOf(RobotEvent.DockAlert(DockErrorCodes.WATER_EMPTY)), events(fine, water, water, fine))
        assertEquals(
            listOf(RobotEvent.DockAlert(DockErrorCodes.WATER_EMPTY), RobotEvent.DockAlert(DockErrorCodes.DUST_BAG_PROBLEM)),
            events(fine, water, both, both),
        )
        val bag = docked.copy(dockErrorStatus = DockErrorCodes.DUCT_BLOCKAGE, dockStatus = 1128)
        assertEquals(
            listOf(RobotEvent.DockAlert(DockErrorCodes.DUCT_BLOCKAGE), RobotEvent.DockAlert(DockErrorCodes.WATER_EMPTY)),
            events(fine, bag, both),
        )
    }

    @Test
    fun a_low_detergent_cartridge_counts_only_while_the_dock_uses_it() {
        // The a226 with no detergent in: dss bits 10 and 11 read 1 whether or not the switch is on.
        assertEquals(emptySet(), docked.copy(dockStatus = 1192, commonStatus = 0).dockProblems())
        assertEquals(setOf(DockErrorCodes.DETERGENT_LOW), docked.copy(dockStatus = 1192, commonStatus = 2).dockProblems())
    }

    private val steps = mutableMapOf<CarePart, Int>()
    private val reminders = CareReminders(lastStep = { steps[it] ?: 0 }, saveStep = { part, step -> steps[part] = step })

    @Test
    fun parts_are_announced_once_at_each_step_even_when_already_overdue() {
        // get_consumable from the a226 on 2026-12-16: only the sensors (44 of 30 hours) are due.
        val now = ConsumableStatus.parse(Json.parseToJsonElement(
            """[{"main_brush_work_time":116685,"side_brush_work_time":159672,"filter_work_time":116685,"filter_element_work_time":0,"sensor_dirty_time":159011,"strainer_work_times":74,"dust_collection_work_times":56}]""",
        ))!!
        assertEquals(listOf(CarePart.SENSORS), now.partsDue())
        assertEquals("The sensors need a wipe", reminders.check(now)?.toNotification("d1", "S8")?.body)
        assertEquals(null, reminders.check(now))
        // Wiped and reset, then due again.
        assertEquals(null, reminders.check(now.copy(sensorDirtyTime = 0)))
        assertEquals(setOf(CarePart.SENSORS), reminders.check(now.copy(sensorDirtyTime = 30 * 3600))?.parts?.keys)
    }

    @Test
    fun every_part_reminds_when_it_is_due_and_parts_to_buy_a_little_before() {
        for (part in CarePart.entries) {
            val stepsSeen = listOf(part.life * 89 / 100, part.life * 9 / 10, part.life - 1, part.life, part.life + part.life / 4 + 1).map(part::reminderStep)
            assertEquals(if (part.replace) listOf(0, 1, 1, 2, 3) else listOf(0, 0, 0, 2, 3), stepsSeen, part.title)
        }
        val worn = ConsumableStatus(mainBrushWorkTime = 300 * 3600, filterWorkTime = 140 * 3600, cleaningBrushWorkTime = 300)
        assertEquals(
            "The main brush is due for replacement. Filter nearly due for replacement. The dock's maintenance brush is due for replacement",
            reminders.check(worn)?.toNotification("d1", "S8")?.body,
        )
    }

    @Test
    fun a_run_that_ends_on_the_dock_is_finished() {
        val returning = cleaning.copy(state = VacuumStateCodes.RETURNING_HOME)
        val washing = cleaning.copy(state = VacuumStateCodes.WASHING_MOP)
        val done = docked.copy(cleanArea = 42_460_000L, cleanTime = 3_290L)
        assertEquals(
            listOf(RobotEvent.CleanFinished(42_460_000L, 3_290L)),
            events(docked, cleaning, returning, washing, done, done),
        )
    }

    @Test
    fun recharging_partway_through_a_job_is_not_the_end_of_it() {
        val recharging = cleaning.copy(state = VacuumStateCodes.CHARGING)
        assertEquals(emptyList(), events(cleaning, recharging, cleaning))
        assertEquals(listOf(RobotEvent.CleanFinished(null, null)), events(cleaning, recharging, cleaning, docked))
    }

    @Test
    fun pausing_or_stopping_away_from_the_dock_is_not_finished() {
        assertEquals(
            emptyList(),
            events(cleaning, cleaning.copy(state = VacuumStateCodes.PAUSED), cleaning.copy(state = VacuumStateCodes.IDLE, inCleaning = 0)),
        )
    }

    @Test
    fun a_robot_that_does_not_report_in_cleaning_is_finished_once_it_charges() {
        val bare = VacuumStatus(state = VacuumStateCodes.CLEANING, errorCode = 0)
        assertEquals(
            listOf(RobotEvent.CleanFinished(null, null)),
            events(bare, bare.copy(state = VacuumStateCodes.CHARGING)),
        )
    }

    @Test
    fun a_robot_carried_back_to_the_dock_with_an_error_is_not_finished() {
        assertEquals(
            listOf(RobotEvent.Error(8)),
            events(cleaning, cleaning.copy(errorCode = 8), docked.copy(errorCode = 8)),
        )
    }

    @Test
    fun a_run_is_in_progress_from_the_first_cleaning_state_until_it_ends() {
        val detector = RobotEventDetector()
        fun inProgressAfter(status: VacuumStatus): Boolean {
            detector.update(status)
            return detector.runInProgress
        }
        assertEquals(false, inProgressAfter(docked))
        assertEquals(true, inProgressAfter(cleaning))
        assertEquals(true, inProgressAfter(cleaning.copy(state = VacuumStateCodes.WASHING_MOP)))
        assertEquals(true, inProgressAfter(cleaning.copy(state = VacuumStateCodes.CHARGING)))
        assertEquals(true, inProgressAfter(cleaning.copy(state = VacuumStateCodes.RETURNING_HOME, inCleaning = 0)))
        assertEquals(false, inProgressAfter(docked))
    }

    @Test
    fun a_run_stopped_out_on_the_floor_is_over_without_being_finished() {
        val detector = RobotEventDetector()
        detector.update(cleaning)
        assertEquals(emptyList(), detector.update(cleaning.copy(state = VacuumStateCodes.IDLE, inCleaning = 0)))
        assertEquals(false, detector.runInProgress)
    }

    @Test
    fun progress_text() {
        val status = cleaning.copy(
            state = VacuumStateCodes.SEGMENT_CLEANING,
            cleanPercent = 42,
            cleanArea = 12_460_000L,
            cleanTime = 1_090L,
            battery = 64,
        )
        assertEquals(
            RobotProgress("d1", "S8: Room cleaning in Kitchen", "42% · 12.5 m² · 18 min · Battery 64%", 42),
            progressOf("d1", "S8", status, room = "Kitchen"),
        )
        // The room is where it is cleaning, so it is left out once it is doing something else.
        assertEquals(
            "S8: Returning home",
            progressOf("d1", "S8", status.copy(state = VacuumStateCodes.RETURNING_HOME), room = "Kitchen").title,
        )
        assertEquals("S8: The robot is trapped or stuck", progressOf("d1", "S8", status.copy(errorCode = 8), room = "Kitchen").title)
        assertEquals(
            RobotProgress("d1", "S8: Cleaning", "", null),
            progressOf("d1", "S8", VacuumStatus(state = VacuumStateCodes.CLEANING), room = null),
        )
    }

    @Test
    fun notification_text() {
        assertEquals(
            RobotNotification("d1", "S8", "The robot is trapped or stuck", alert = true),
            RobotEvent.Error(8).toNotification("d1", "S8"),
        )
        assertEquals(
            RobotNotification("d1", "S8", "Clean water tank empty", alert = true),
            RobotEvent.DockAlert(DockErrorCodes.WATER_EMPTY).toNotification("d1", "S8"),
        )
        assertEquals(
            RobotNotification("d1", "S8", "Cleaning finished: 42.5 m² in 55 min", alert = false),
            RobotEvent.CleanFinished(42_460_000L, 3_290L).toNotification("d1", "S8"),
        )
        assertEquals("Cleaning finished", RobotEvent.CleanFinished(null, 0).toNotification("d1", "S8").body)
    }
}
