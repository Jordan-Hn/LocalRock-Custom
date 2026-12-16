package com.kodraliu.localrock.shared.vacuum.map

import com.kodraliu.localrock.shared.vacuum.UNSAVED_MAP_FLAG
import com.kodraliu.localrock.shared.vacuum.VacuumStateCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStatus

/**
 * Keeps the home on screen while the robot has lost its place. Sent off or stopped away from its dock, a robot that
 * can't tell where it is starts a throwaway map and scans until that matches the saved one, then goes back to it. The
 * a226 did so twice on 2026-12-16, for 46 and 95 seconds: map_status went 3, 252, 253 and back to 3. What it sends
 * meanwhile is a scrap of floor without rooms, which is not the home and must not replace it.
 */
internal class HomeMap {
    /** [shown] is for the screen. [scan] is the throwaway map while there is one. */
    data class Placed(val shown: ParsedMap, val scan: ParsedMap?)

    private var home: ParsedMap? = null
    private var mappingRun = false

    fun place(fresh: ParsedMap, status: VacuumStatus): Placed {
        val unsaved = status.loadedMapFlag == UNSAVED_MAP_FLAG
        // A map the user asked for is new as well, but that one is meant to be seen, on the way home from it too.
        if (status.state == VacuumStateCodes.MAPPING) mappingRun = true else if (!unsaved) mappingRun = false
        val known = home
        // On the dock the robot knows where it is, so a new map there is one waiting to be saved.
        val lost = known != null && !mappingRun && status.state !in RESTING_STATES && (unsaved || fresh.rooms.isEmpty())
        if (lost) {
            // Where it is on the saved map is exactly what isn't known.
            return Placed(known!!.copy(robotMm = null, pathMm = emptyList(), pathFlags = emptyList()), scan = fresh)
        }
        if (fresh.rooms.isNotEmpty() && !unsaved) home = fresh
        return Placed(fresh, scan = null)
    }

    /** The last home map, from the phone's own copy, so a robot that is lost when the app opens is covered too. */
    fun restore(map: ParsedMap) {
        if (home == null && map.rooms.isNotEmpty()) home = map
    }

    /** Another map was loaded, or this one deleted. */
    fun forget() {
        home = null
    }

    private companion object {
        val RESTING_STATES = setOf(VacuumStateCodes.CHARGING, VacuumStateCodes.CHARGING_COMPLETE, VacuumStateCodes.DRYING_MOP)
    }
}
