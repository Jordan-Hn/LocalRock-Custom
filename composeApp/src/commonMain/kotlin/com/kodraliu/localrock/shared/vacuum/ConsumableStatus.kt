package com.kodraliu.localrock.shared.vacuum

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlin.math.ceil

@Serializable
data class ConsumableStatus(
    @SerialName("main_brush_work_time") val mainBrushWorkTime: Long? = null,
    @SerialName("side_brush_work_time") val sideBrushWorkTime: Long? = null,
    @SerialName("filter_work_time") val filterWorkTime: Long? = null,
    @SerialName("sensor_dirty_time") val sensorDirtyTime: Long? = null,
    // Wash-dock consumables; only reported by dock-equipped models. Unlike the
    // others, the "_times" ones count runs since the last reset, not seconds.
    @SerialName("cleaning_brush_work_times") val cleaningBrushWorkTime: Long? = null,
    @SerialName("strainer_work_times") val strainerWorkTime: Long? = null,
    /** Times the dock emptied the dustbin into the bag since the counter was last reset. */
    @SerialName("dust_collection_work_times") val dustCollections: Long? = null,
) {
    companion object {
        const val MAIN_BRUSH_LIFETIME_S = 300L * 3600
        const val SIDE_BRUSH_LIFETIME_S = 200L * 3600
        const val FILTER_LIFETIME_S = 150L * 3600
        const val SENSOR_LIFETIME_S = 30L * 3600
        const val CLEANING_BRUSH_LIFETIME_RUNS = 300L
        const val STRAINER_LIFETIME_RUNS = 150L

        /** The official app's figure for a bag. Nothing measures the bag, so its percentage is this count and no more. */
        const val DUST_BAG_LIFETIME_RUNS = 90L

        private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

        /** Reads a get_consumable result, which comes as the object or as a list holding it. */
        fun parse(result: JsonElement?): ConsumableStatus? {
            val obj = (if (result is JsonArray) result.firstOrNull() else result) as? JsonObject ?: return null
            return json.decodeFromJsonElement(serializer(), obj)
        }

        /** Share of the life left, rounded up and clamped to 0..100, as the official app shows it. */
        fun percentLeft(used: Long, total: Long): Int =
            ceil(100.0 * (1.0 - used.toDouble() / total)).toInt().coerceIn(0, 100)
    }
}

/**
 * Everything the robot counts towards a clean or a replacement, with the lives the official app uses (its plugin's
 * supplies list). [field] is the name get_consumable and reset_consumable share.
 */
enum class CarePart(val field: String, val title: String, val life: Long, val replace: Boolean, private val dueText: String) {
    MAIN_BRUSH("main_brush_work_time", "Main brush", ConsumableStatus.MAIN_BRUSH_LIFETIME_S, true, "The main brush is due for replacement"),
    SIDE_BRUSH("side_brush_work_time", "Side brush", ConsumableStatus.SIDE_BRUSH_LIFETIME_S, true, "The side brush is due for replacement"),
    FILTER("filter_work_time", "Filter", ConsumableStatus.FILTER_LIFETIME_S, true, "The filter is due for replacement"),
    SENSORS("sensor_dirty_time", "Sensors", ConsumableStatus.SENSOR_LIFETIME_S, false, "The sensors need a wipe"),
    CLEANING_TRAY("strainer_work_times", "Cleaning tray", ConsumableStatus.STRAINER_LIFETIME_RUNS, false, "The dock's cleaning tray needs a rinse"),
    MAINTENANCE_BRUSH("cleaning_brush_work_times", "Maintenance brush", ConsumableStatus.CLEANING_BRUSH_LIFETIME_RUNS, true, "The dock's maintenance brush is due for replacement"),
    DUST_BAG("dust_collection_work_times", "Dust bag", ConsumableStatus.DUST_BAG_LIFETIME_RUNS, true, "The dust bag is probably full");

    /** Use since the last reset, or null when the robot doesn't count this part. */
    fun used(status: ConsumableStatus): Long? = when (this) {
        MAIN_BRUSH -> status.mainBrushWorkTime
        SIDE_BRUSH -> status.sideBrushWorkTime
        FILTER -> status.filterWorkTime
        SENSORS -> status.sensorDirtyTime
        CLEANING_TRAY -> status.strainerWorkTime
        MAINTENANCE_BRUSH -> status.cleaningBrushWorkTime
        DUST_BAG -> status.dustCollections
    }

    /**
     * How far along the reminders [used] is: 0 for none, 1 for nearly due (only for parts that have to be bought),
     * 2 for due, and one more for every further quarter of its life it goes unattended.
     */
    fun reminderStep(used: Long): Int = when {
        used >= life -> 2 + ((used - life) / (life / 4)).toInt()
        replace && used * 10 >= life * 9 -> 1
        else -> 0
    }

    fun reminderText(used: Long): String = if (used >= life) dueText else "$title nearly due for replacement"
}

/** The parts at or past the end of their life, which is when the official app's home page speaks up. */
fun ConsumableStatus.partsDue(): List<CarePart> = CarePart.entries.filter { part -> (part.used(this) ?: 0L) >= part.life }
