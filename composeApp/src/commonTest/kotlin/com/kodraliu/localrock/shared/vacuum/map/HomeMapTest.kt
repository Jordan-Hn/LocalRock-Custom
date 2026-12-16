package com.kodraliu.localrock.shared.vacuum.map

import com.kodraliu.localrock.shared.vacuum.VacuumStateCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class HomeMapTest {
    private val here = ParsedMapPoint(1000, 1000, 0)
    private fun map(size: Int, vararg rooms: ParsedMapRoom) =
        ParsedMap(width = size, height = size, grid = ByteArray(size * size), rooms = rooms.toList(), resolution = 0.05f, robotMm = here, pathMm = listOf(here, here))

    private val home = map(40, ParsedMapRoom(id = 7, name = "Living room"))
    private val scrap = map(10)
    private fun at(state: Int, mapStatus: Int) = VacuumStatus(state = state, mapStatus = mapStatus)

    @Test
    fun the_home_stays_up_while_the_robot_finds_its_place() {
        // The a226 on 2026-12-16, stopped just off its dock and sent home.
        val keeper = HomeMap()
        assertEquals(HomeMap.Placed(home, null), keeper.place(home, at(VacuumStateCodes.CLEANING, 3)))
        for (mapStatus in listOf(252, 253)) {
            val placed = keeper.place(scrap, at(VacuumStateCodes.RETURNING_HOME, mapStatus))
            assertSame(scrap, placed.scan)
            assertEquals(home.rooms, placed.shown.rooms)
            assertNull(placed.shown.robotMm)
            assertEquals(emptyList(), placed.shown.pathMm)
        }
        assertEquals(HomeMap.Placed(home, null), keeper.place(home, at(VacuumStateCodes.RETURNING_HOME, 3)))
    }

    @Test
    fun a_scrap_is_known_by_its_missing_rooms_before_the_status_says_so() {
        val keeper = HomeMap().apply { restore(home) }
        assertSame(scrap, keeper.place(scrap, at(VacuumStateCodes.SEGMENT_CLEANING, 3)).scan)
    }

    @Test
    fun a_mapping_run_is_shown_until_its_map_is_saved() {
        val keeper = HomeMap().apply { restore(home) }
        assertEquals(HomeMap.Placed(scrap, null), keeper.place(scrap, at(VacuumStateCodes.MAPPING, 253)))
        assertEquals(HomeMap.Placed(scrap, null), keeper.place(scrap, at(VacuumStateCodes.RETURNING_HOME, 253)))
        assertEquals(HomeMap.Placed(scrap, null), keeper.place(scrap, at(VacuumStateCodes.CHARGING, 253)))
    }

    @Test
    fun without_a_home_map_whatever_the_robot_sends_is_shown() {
        assertEquals(HomeMap.Placed(scrap, null), HomeMap().place(scrap, at(VacuumStateCodes.CLEANING, 253)))
        assertEquals(HomeMap.Placed(scrap, null), HomeMap().apply { restore(home); forget() }.place(scrap, at(VacuumStateCodes.CLEANING, 253)))
    }
}
