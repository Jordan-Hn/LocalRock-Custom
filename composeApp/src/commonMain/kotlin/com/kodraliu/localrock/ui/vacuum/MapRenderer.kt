package com.kodraliu.localrock.ui.vacuum

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import com.kodraliu.localrock.shared.vacuum.map.MapZone
import com.kodraliu.localrock.shared.vacuum.map.ParsedMap
import com.kodraliu.localrock.shared.vacuum.map.ParsedMapPoint
import com.kodraliu.localrock.shared.vacuum.map.VirtualWall
import com.kodraliu.localrock.shared.vacuum.map.roomIdAtCell
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Zone overlays are translucent, so one pair reads over both the light and dark palettes.
private val NO_GO_FILL = Color(0x33f44336)    // translucent red
private val NO_GO_STROKE = Color(0xccf44336)
private val NO_MOP_FILL = Color(0x332196f3)   // translucent blue
private val NO_MOP_STROKE = Color(0xcc2196f3)
private val WALL_STROKE = Color(0xffe53935)     // solid red, drawn as a line
private val CARPET_FILL = Color(0x40a1887f)     // translucent brown
private val CARPET_STROKE = Color(0xcca1887f)
private val THRESHOLD_FILL = Color(0x66ffb300)  // amber, small strips across doorways
private val THRESHOLD_STROKE = Color(0xffffb300)

/**
 * The map is the signature surface, so it gets a palette per theme instead of one light bitmap
 * that glows in a dark UI. Room tints stay in a narrow luminance band so no single room shouts,
 * and markers differ in shape as well as colour so they don't rely on colour alone.
 */
private class MapPalette(
    val wall: Color,
    val floor: Color,
    val rooms: List<Color>,
    val path: Color,
    /** The wide faint band under the route, for the ground the robot has covered. */
    val pathBand: Color,
    val charger: Color,
    val robot: Color,
    /** Drawn behind both markers so they stay readable on any room tint. */
    val markerRing: Color,
)

// Quiet tints in the order rooms are numbered, then grey for a room without a colour slot. Ground that has been
// cleaned, and rooms that are picked, take the accent on top of them.
private val LightPalette = MapPalette(
    wall = Color(0xFFB4BAC6),
    floor = Color(0xFFE7EAF0),
    rooms = listOf(Color(0xFFDDE2FB), Color(0xFFEFE6DD), Color(0xFFD5E5E6), Color(0xFFE9E3F0), Color(0xFFE5E8EE)),
    path = Color(0x8C4B5BFF),
    pathBand = Color(0xFFBFC8FF),
    charger = Color(0xFF15181E),
    robot = Color(0xFF4B5BFF),
    markerRing = Color(0xFFFFFFFF),
)

private val DarkPalette = MapPalette(
    wall = Color(0xFF3A4150),
    floor = Color(0xFF1F242D),
    rooms = listOf(Color(0xFF232935), Color(0xFF2B303B), Color(0xFF20282F), Color(0xFF29293A), Color(0xFF242830)),
    path = Color(0x8C8B97FF),
    pathBand = Color(0xFF3A4380),
    charger = Color(0xFFF1F3F6),
    robot = Color(0xFF8B97FF),
    markerRing = Color(0xFF0C0E12),
)

/**
 * Follows whatever scheme is actually applied — including platform dynamic colour — rather than
 * the raw system setting, so the map never disagrees with the surface it sits on.
 */
@Composable
fun rememberMapBitmap(map: ParsedMap, drawRestrictions: Boolean = true, floorPlan: Boolean = true): ImageBitmap {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return remember(map, dark, drawRestrictions, floorPlan) {
        renderMap(map, if (dark) DarkPalette else LightPalette, drawRestrictions, floorPlan)
    }
}

/**
 * How many times larger than the grid the detail screen draws its layers: as large as keeps the
 * biggest side under about 2400 pixels, and at most 3. Each step is 9x the memory, so a very large
 * map falls back to the grid's own size rather than risking running out.
 */
internal fun supersampleFor(map: ParsedMap): Int = (2400 / maxOf(map.width, map.height, 1)).coerceIn(1, 3)

/**
 * The map as (floor, overlay) at [scale] times the grid. The floor is the rooms and walls; the
 * overlay is the robot's path, zones and markers, drawn over a selected room's tint rather than
 * under it.
 */
@Composable
fun rememberMapLayers(map: ParsedMap, scale: Int): Pair<ImageBitmap, ImageBitmap> {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val palette = if (dark) DarkPalette else LightPalette
    // A live update replaces the map object every few seconds. The floor and the zones only depend on the
    // grid, rooms and restrictions, so neither is redrawn for a robot that has merely moved; the route and
    // the markers are drawn as vectors on top.
    val floorKey = remember(map) { map.floorKey() }
    val floor = remember(floorKey, dark, scale) { renderLayer(map, palette, scale, overlay = false) }
    val overlay = remember(map.restrictionsKey(), dark, scale) { renderLayer(map, palette, scale, overlay = true) }
    return floor to overlay
}

/**
 * What the floor, wall and selection layers are drawn from. Live updates give a new map object without
 * changing any of it, so these layers are keyed on this and not on the object.
 */
internal fun ParsedMap.floorKey(): List<Any?> = listOf(
    width, height, resolution, pixelOffsetLeft, pixelOffsetTop, format,
    grid.contentHashCode(), originalGrid?.contentHashCode(), carpetMask?.contentHashCode(), rooms,
    segmentMaterials, segmentMaterialDirections, zoneLines, eraserZones,
)

/** What the zones and virtual walls are drawn from. */
internal fun ParsedMap.restrictionsKey(): List<Any?> = listOf(
    width, height, pixelOffsetLeft, pixelOffsetTop, carpetAreas, thresholds, noMopZones, noGoZones, virtualWalls,
)

/** What stands up in the 3D view, each as a (side, top) pair: the side is stacked at rising heights and capped with the top. */
class StandingLayers(
    val walls: Pair<ImageBitmap, ImageBitmap>,
    /** Furniture and the like; null when the map can't tell it from walls. */
    val objects: Pair<ImageBitmap, ImageBitmap>?,
)

/**
 * The layers the 3D view stands up, on transparent bitmaps at [scale] times the grid, so they go through whatever
 * rotation the view is at with no geometry to rebuild. The laser marks everything it hits as wall, sofas included, so
 * where the robot sent room outlines the walls are drawn from those, and what it hit away from them is an object.
 */
@Composable
fun rememberStandingLayers(map: ParsedMap, scale: Int, enabled: Boolean): StandingLayers? {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    // Only the 3D view draws these, so the flat map does not pay for full-size bitmaps.
    if (!enabled) return null
    val floorKey = remember(map) { map.floorKey() }
    return remember(floorKey, dark, scale) {
        val wall = (if (dark) DarkPalette else LightPalette).wall
        val side = lerp(wall, if (dark) Color.White else Color.Black, 0.06f)
        val top = lerp(wall, Color.White, if (dark) 0.28f else 0.5f)
        val shapes = map.floorPlanShapes()
        if (shapes.isEmpty()) {
            val all = { i: Int -> (map.grid[i].toInt() and 0xff) == 127 && map.erasedCells?.get(i) != true }
            StandingLayers(renderCells(map, side, scale, all) to renderCells(map, top, scale, all), null)
        } else {
            val found = objectCells(map, shapes)
            val body = lerp(wall, if (dark) Color.Black else Color.White, 0.1f)
            val lid = lerp(wall, Color.White, if (dark) 0.16f else 0.45f)
            StandingLayers(
                renderOutlineWalls(map, shapes, side, scale) to renderOutlineWalls(map, shapes, top, scale),
                renderCells(map, body, scale) { found[it] } to renderCells(map, lid, scale) { found[it] },
            )
        }
    }
}

/** How far from a room's outline, in cells, the laser's marks still belong to that wall: about 25 cm. */
private const val WALL_REACH_CELLS = 5

/** Fewer marks than this together are stray hits and not an object. */
private const val MIN_OBJECT_CELLS = 5

/** The wall cells that stand inside a room and away from its outline. Internal for its test. */
internal fun objectCells(map: ParsedMap, shapes: List<FloorPlanShape>): BooleanArray {
    val w = map.width
    val h = map.height
    val nearWall = BooleanArray(w * h)
    // Doorways are part of the outline too: what the laser marks in one is the door or its frame.
    for (run in shapes.flatMap { it.outer + it.inner + it.door }) {
        val x0 = (minOf(run.from.x, run.to.x).toInt() - WALL_REACH_CELLS).coerceIn(0, w)
        val x1 = (maxOf(run.from.x, run.to.x).toInt() + WALL_REACH_CELLS).coerceIn(0, w)
        val y0 = (minOf(run.from.y, run.to.y).toInt() - WALL_REACH_CELLS).coerceIn(0, h)
        val y1 = (maxOf(run.from.y, run.to.y).toInt() + WALL_REACH_CELLS).coerceIn(0, h)
        for (drawY in y0 until y1) for (x in x0 until x1) nearWall[(h - 1 - drawY) * w + x] = true
    }
    val outlined = shapes.mapTo(HashSet()) { it.segment }
    val marked = BooleanArray(w * h) { i ->
        (map.grid[i].toInt() and 0xff) == 127 && !nearWall[i] && map.erasedCells?.get(i) != true && insideRoom(shapes, i % w + 0.5f, h - 0.5f - i / w)
    }
    if (outlined.isEmpty()) return marked
    val seen = BooleanArray(w * h)
    for (start in marked.indices) {
        if (!marked[start] || seen[start]) continue
        val group = ArrayList<Int>().apply { add(start) }
        seen[start] = true
        var next = 0
        while (next < group.size) {
            val i = group[next++]
            for (dy in -1..1) for (dx in -1..1) {
                val x = i % w + dx
                val y = i / w + dy
                if (x !in 0 until w || y !in 0 until h) continue
                val j = y * w + x
                if (marked[j] && !seen[j]) { seen[j] = true; group += j }
            }
        }
        if (group.size < MIN_OBJECT_CELLS) group.forEach { marked[it] = false }
    }
    return marked
}

private fun insideRoom(shapes: List<FloorPlanShape>, x: Float, y: Float): Boolean = shapes.any { shape ->
    var inside = false
    var j = shape.fill.lastIndex
    for (i in shape.fill.indices) {
        val a = shape.fill[i]
        val b = shape.fill[j]
        if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) inside = !inside
        j = i
    }
    inside
}

/** The rooms' walls, with the doorways left open. */
private fun renderOutlineWalls(map: ParsedMap, shapes: List<FloorPlanShape>, color: Color, scale: Int): ImageBitmap {
    val bitmap = ImageBitmap(map.width * scale, map.height * scale)
    val canvas = Canvas(bitmap)
    canvas.scale(scale.toFloat(), scale.toFloat())
    fun draw(runs: List<FloorPlanRun>, width: Float) {
        val path = Path()
        for (r in runs) {
            path.moveTo(r.from.x, r.from.y)
            path.lineTo(r.to.x, r.to.y)
        }
        canvas.drawPath(path, Paint().apply {
            this.color = color
            style = PaintingStyle.Stroke
            strokeWidth = width
            // Square ends close the corners and stop flush with the doorways.
            strokeCap = StrokeCap.Square
            strokeJoin = StrokeJoin.Miter
        })
    }
    draw(shapes.flatMap { it.inner }, INNER_WALL_CELLS)
    draw(shapes.flatMap { it.outer }, OUTER_WALL_CELLS)
    return bitmap
}

private const val OUTER_WALL_CELLS = 2.4f
private const val INNER_WALL_CELLS = 1.8f

private inline fun renderCells(map: ParsedMap, color: Color, scale: Int, included: (Int) -> Boolean): ImageBitmap {
    val bitmap = ImageBitmap(map.width * scale, map.height * scale)
    val canvas = Canvas(bitmap)
    canvas.scale(scale.toFloat(), scale.toFloat())
    val paint = Paint().apply { this.color = color }
    for (y in 0 until map.height) {
        val rowOff = y * map.width
        // Same Y flip as renderMap, so each cell lands on its own place in the floor bitmap.
        val drawY = (map.height - 1 - y).toFloat()
        for (x in 0 until map.width) {
            if (included(rowOff + x)) canvas.drawRect(Rect(x.toFloat(), drawY, x + 1f, drawY + 1f), paint)
        }
    }
    return bitmap
}

/**
 * The same hue as [color] at full strength: how a room looks when it is picked. The map shows rooms
 * in muted tints so nothing shouts; a selected room keeps its own hue but comes up bright.
 */
internal fun vividOf(color: Color): Color {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val delta = max - minOf(r, g, b)
    if (delta < 0.001f) return Color(0.78f, 0.78f, 0.78f)
    var hue = when (max) {
        r -> 60f * (((g - b) / delta) % 6f)
        g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    if (hue < 0f) hue += 360f
    return hsv(hue, saturation = 0.62f, value = 0.95f)
}

private fun hsv(hue: Float, saturation: Float, value: Float): Color {
    val c = value * saturation
    val sector = (hue / 60f) % 6f
    val x = c * (1f - kotlin.math.abs(sector % 2f - 1f))
    val m = value - c
    val (r, g, b) = when (sector.toInt()) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

/**
 * The selected rooms' floor cells at [scale] times the grid, in the colour cleaned ground takes,
 * on a transparent bitmap laid over the floor; null while nothing is selected. It
 * covers exactly the cells a tap on that room would pick.
 */
@Composable
fun rememberSelectionBitmap(map: ParsedMap, selectedRoomIds: List<Int>, scale: Int): ImageBitmap? {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val floorKey = remember(map) { map.floorKey() }
    return remember(floorKey, selectedRoomIds, dark, scale) {
        if (selectedRoomIds.isEmpty()) {
            null
        } else {
            renderSelection(map, selectedRoomIds.toSet(), if (dark) DarkPalette else LightPalette, scale)
        }
    }
}

private fun renderSelection(map: ParsedMap, selected: Set<Int>, palette: MapPalette, scale: Int): ImageBitmap {
    val bitmap = ImageBitmap(map.width * scale, map.height * scale)
    val canvas = Canvas(bitmap)
    canvas.scale(scale.toFloat(), scale.toFloat())
    val paint = Paint().apply { color = palette.pathBand }
    // An outlined room is filled to its outline; the cells alone have the furniture cut out of them.
    val outlined = map.floorPlanShapes().filter { it.segment in selected }
    canvas.drawPath(planPath(outlined), paint)
    val zoned = outlined.mapTo(HashSet()) { it.segment }
    for (y in 0 until map.height) {
        val rowOff = y * map.width
        // Same Y flip as renderMap, so the tint lands on the floor it belongs to.
        val drawY = (map.height - 1 - y).toFloat()
        for (x in 0 until map.width) {
            val room = map.roomIdAtCell(rowOff + x) ?: continue
            if (room !in selected || room in zoned) continue
            canvas.drawRect(Rect(x.toFloat(), drawY, x + 1f, drawY + 1f), paint)
        }
    }
    return bitmap
}

/**
 * Normalised bounds (0..1, in drawn-image space with Y already flipped) of the cells that actually
 * contain floor or wall. A parsed map is mostly empty grid, so a view that shows the whole bitmap
 * wastes most of its area on padding; this lets the hero frame the floor plan instead.
 */
class MapContentBounds(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val isUsable: Boolean get() = width > 0.01f && height > 0.01f
}

fun ParsedMap.contentBoundsNorm(floorPlan: Boolean = true): MapContentBounds {
    var minX = width
    var maxX = -1
    var minY = height
    var maxY = -1
    for (y in 0 until height) {
        val rowOff = y * width
        // Match renderMap's Y flip so the bounds are in the same space as the drawn bitmap.
        val drawY = height - 1 - y
        for (x in 0 until width) {
            val gv = grid[rowOff + x].toInt() and 0xff
            if (gv != 127 && gv != 128) continue
            if (erasedCells?.get(rowOff + x) == true) continue
            if (x < minX) minX = x
            if (x > maxX) maxX = x
            if (drawY < minY) minY = drawY
            if (drawY > maxY) maxY = drawY
        }
    }
    val cells = if (maxX < 0 || maxY < 0) {
        null
    } else {
        MapContentBounds(
            left = minX.toFloat() / width,
            top = minY.toFloat() / height,
            right = (maxX + 1).toFloat() / width,
            bottom = (maxY + 1).toFloat() / height,
        )
    }
    val zones = if (floorPlan) zoneLines.filter { it.segment !in erasedRoomIds } else emptyList()
    if (zones.isEmpty()) return cells ?: MapContentBounds(0f, 0f, 1f, 1f)
    return floorPlanBoundsNorm(cells, zones, width, height, FLOOR_PLAN_OUTER_WIDTH_CELLS)
}

/** [drawRestrictions] is false for the editor, which draws the shapes it is editing itself. */
private fun renderMap(map: ParsedMap, palette: MapPalette, drawRestrictions: Boolean, floorPlan: Boolean): ImageBitmap {
    val bitmap = ImageBitmap(map.width, map.height)
    val canvas = Canvas(bitmap)
    drawFloor(canvas, map, palette, floorPlan)
    drawOverlays(canvas, map, palette, drawRestrictions)
    return bitmap
}

/**
 * One of the map's two layers, drawn [scale] times larger than the grid. The detail screen draws
 * the floor, then a selected room's tint, then this overlay (path, zones, markers), so a lit-up
 * room never hides the path across it. Drawn larger, a thin path or a marker's edge stays crisp
 * when zoomed in instead of being one blurred grid cell.
 */
private fun renderLayer(map: ParsedMap, palette: MapPalette, scale: Int, overlay: Boolean): ImageBitmap {
    val bitmap = ImageBitmap(map.width * scale, map.height * scale)
    val canvas = Canvas(bitmap)
    canvas.scale(scale.toFloat(), scale.toFloat())
    if (overlay) drawOverlays(canvas, map, palette, drawRestrictions = true, includeRoute = false) else drawFloor(canvas, map, palette, strokes = false)
    return bitmap
}

/** The room polygons' outlines and walls for the floor-plan look; empty when the map has none or [floorPlan] is off. */
internal fun ParsedMap.floorPlanShapes(floorPlan: Boolean = true): List<FloorPlanShape> =
    if (originalGrid != null && floorPlan) buildFloorPlan(zoneLines.filter { it.segment !in erasedRoomIds }, FloorPlanFrame(height)) else emptyList()

private fun drawFloor(canvas: Canvas, map: ParsedMap, palette: MapPalette, floorPlan: Boolean = true, strokes: Boolean = true) {
    // The cells are masked by a rounded outline of the plan, so its edges are smooth rather than
    // stair steps. The mask is a path drawn over them, which anti-aliases where a clip would not.
    canvas.saveLayer(Rect(0f, 0f, map.width.toFloat(), map.height.toFloat()), Paint())
    val floorPaint = Paint().apply { color = palette.floor }
    val roomPaint = Paint()
    val patterns = HashMap<Int, FloorPattern>()
    val slots = roomColorSlots(map, palette.rooms.size)
    val w = map.width
    val h = map.height
    val grid = map.grid
    val raw = map.originalGrid
    val carpet = map.carpetMask
    // Rooms that have a floor-plan polygon are painted from it; the others, and every map without block 55, from the cells.
    val erased = map.erasedCells
    val shapes = map.floorPlanShapes(floorPlan)
    val zoned = shapes.mapTo(HashSet()) { it.segment }
    for (shape in shapes) {
        val room = shape.segment
        val base = palette.rooms[slots[room] ?: 0]
        val outline = Path().apply {
            moveTo(shape.fill[0].x, shape.fill[0].y)
            for (i in 1 until shape.fill.size) lineTo(shape.fill[i].x, shape.fill[i].y)
            close()
        }
        roomPaint.color = base
        canvas.drawPath(outline, roomPaint)
        val pattern = patterns.getOrPut(room) { floorPattern(map.segmentMaterials[room], map.segmentMaterialDirections[room]) }
        if (pattern == FloorPattern.NONE && carpet == null) continue
        // The texture and carpet hatching are laid cell by cell, clipped to the polygon so no ragged edge shows.
        canvas.save()
        canvas.clipPath(outline)
        val x0 = shape.fill.minOf { it.x }.toInt().coerceIn(0, w)
        val x1 = shape.fill.maxOf { it.x }.toInt().coerceIn(0, w)
        val rowTop = (h - shape.fill.maxOf { it.y }.toInt()).coerceIn(0, h)
        val rowBottom = (h - shape.fill.minOf { it.y }.toInt()).coerceIn(0, h)
        for (y in rowTop until rowBottom) {
            for (x in x0 until x1) {
                val floor = if (pattern == FloorPattern.NONE) base else shaded(base, textureShade(pattern, x, y))
                // Bit 0 is carpet; the run map also sets dirt bits 1 and 2 in the same byte.
                val onCarpet = carpet != null && (carpet[y * w + x].toInt() and 1) == 1
                if (pattern == FloorPattern.NONE && !onCarpet) continue
                if (erased?.get(y * w + x) == true) continue
                roomPaint.color = if (onCarpet) shaded(floor, carpetShade(x, y)) else floor
                val drawY = (h - 1 - y).toFloat()
                canvas.drawRect(Rect(left = x.toFloat(), top = drawY, right = (x + 1).toFloat(), bottom = drawY + 1f), roomPaint)
            }
        }
        canvas.restore()
    }
    for (y in 0 until h) {
        val rowOff = y * w
        // Flip Y so the map reads with origin at the top (matches the Roborock app).
        val drawY = (h - 1 - y).toFloat()
        for (x in 0 until w) {
            if (erased?.get(rowOff + x) == true) continue
            val gv = grid[rowOff + x].toInt() and 0xff
            val paint = when (gv) {
                127, 128 -> {
                    if (raw != null) {
                        // The flat map has no dark wall cells: a wall is painted as the room it belongs to.
                        val roomId = if (gv == 127) (flatWallRoom(grid, raw, w, h, x, y) ?: continue) else (raw[rowOff + x].toInt() ushr 3) and 0x1f
                        // Beside outlined rooms, loose cells that belong to none are only the laser's spill.
                        if (roomId in zoned || roomId in map.erasedRoomIds || (roomId == 0 && zoned.isNotEmpty())) continue
                        val base = palette.rooms[slots[roomId] ?: 0]
                        val pattern = patterns.getOrPut(roomId) {
                            floorPattern(map.segmentMaterials[roomId], map.segmentMaterialDirections[roomId])
                        }
                        val floor = if (pattern == FloorPattern.NONE) base else shaded(base, textureShade(pattern, x, y))
                        roomPaint.color = if (carpet != null && (carpet[rowOff + x].toInt() and 1) == 1) shaded(floor, carpetShade(x, y)) else floor
                        roomPaint
                    } else if (gv == 127) continue else floorPaint
                }
                else -> continue
            }
            canvas.drawRect(
                Rect(left = x.toFloat(), top = drawY, right = (x + 1).toFloat(), bottom = drawY + 1f),
                paint,
            )
        }
    }
    if (shapes.isNotEmpty()) {
        canvas.restore()
        if (strokes) drawFloorPlanStrokes(canvas, shapes, 1f / FLOOR_PLAN_BITMAP_PX_PER_CELL, if (palette === DarkPalette) FLOOR_PLAN_DARK else FLOOR_PLAN_LIGHT)
        return
    }
    val outline = mapOutlinePath(map)
    if (raw != null) {
        canvas.drawPath(roomBorderPath(roomBorderEdges(grid, raw, w, h)), Paint().apply {
            color = MAP_ROOM_BORDER_COLOR
            style = PaintingStyle.Stroke
            strokeWidth = MAP_ROOM_BORDER_WIDTH_CELLS
        })
    }
    canvas.drawPath(outline, Paint().apply { blendMode = BlendMode.DstIn })
    canvas.restore()
    canvas.drawPath(outline, Paint().apply {
        color = MAP_OUTLINE_COLOR
        style = PaintingStyle.Stroke
        strokeWidth = MAP_OUTLINE_WIDTH_CELLS
        strokeJoin = StrokeJoin.Round
    })
}

/** [cellsPerPx] converts the pixel widths of the look into cells: 1 / (screen pixels per cell). */
private fun drawFloorPlanStrokes(canvas: Canvas, shapes: List<FloorPlanShape>, cellsPerPx: Float, look: FloorPlanLook) {
    fun stroke(runs: List<FloorPlanRun>, color: Color, width: Float) {
        if (runs.isEmpty()) return
        val path = Path()
        for (r in runs) {
            path.moveTo(r.from.x, r.from.y)
            path.lineTo(r.to.x, r.to.y)
        }
        canvas.drawPath(path, Paint().apply {
            this.color = color
            style = PaintingStyle.Stroke
            strokeWidth = width * cellsPerPx
            strokeCap = StrokeCap.Round
            strokeJoin = StrokeJoin.Round
        })
    }
    stroke(shapes.flatMap { it.door }, look.door, FLOOR_PLAN_DOOR_WIDTH_PX)
    stroke(shapes.flatMap { it.inner }, look.inner, FLOOR_PLAN_INNER_WIDTH_PX)
    stroke(shapes.flatMap { it.outer }, look.outer, FLOOR_PLAN_OUTER_WIDTH_PX)
}

/** Runs [draw] in grid cells, through the map's transform. */
private inline fun DrawScope.inCells(view: MapView, scale: Int, draw: (Canvas) -> Unit) = withTransform({
    transform(view.layerMatrix(0f))
    scale(scale.toFloat(), scale.toFloat(), Offset.Zero)
}) { draw(drawContext.canvas) }

/** The floor-plan walls and doors at a constant width on screen, over the floor and tint. */
internal fun DrawScope.drawFloorPlanStrokes(shapes: List<FloorPlanShape>, view: MapView, scale: Int, dark: Boolean) {
    if (shapes.isEmpty()) return
    val cellsPerDp = density / (view.k * scale)
    inCells(view, scale) { drawFloorPlanStrokes(it, shapes, cellsPerDp, if (dark) FLOOR_PLAN_DARK else FLOOR_PLAN_LIGHT) }
}

private fun planPath(shapes: List<FloorPlanShape>): Path = Path().apply {
    for (shape in shapes) {
        moveTo(shape.fill[0].x, shape.fill[0].y)
        for (i in 1 until shape.fill.size) lineTo(shape.fill[i].x, shape.fill[i].y)
        close()
    }
}

/** A thin underside below the whole plan, drawn before the floor, so the plan sits on the page like a cut-out. */
internal fun DrawScope.drawFloorPlanEdge(shapes: List<FloorPlanShape>, view: MapView, scale: Int, dark: Boolean) {
    if (shapes.isEmpty()) return
    val path = planPath(shapes)
    val drop = 2.5f * density
    val width = FLOOR_PLAN_OUTER_WIDTH_PX * density / (view.k * scale)
    withTransform({ translate(top = drop) }) {
        inCells(view, scale) { canvas ->
            canvas.drawPath(path, Paint().apply {
                color = (if (dark) FLOOR_PLAN_DARK else FLOOR_PLAN_LIGHT).edge
                style = PaintingStyle.Stroke
                strokeWidth = width
                strokeJoin = StrokeJoin.Round
            })
        }
    }
}

/** The ground the robot has covered, lit up; kept inside the rooms, and drawn before the walls. */
internal fun DrawScope.drawCleanedGround(map: ParsedMap, shapes: List<FloorPlanShape>, view: MapView, scale: Int, dark: Boolean) {
    if (map.pathMm.size < 2) return
    val band = Paint().apply {
        color = (if (dark) DarkPalette else LightPalette).pathBand
        style = PaintingStyle.Stroke
        strokeWidth = CLEANED_WIDTH_CELLS
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
    }
    val route = routePaths(map).first
    inCells(view, scale) { canvas ->
        canvas.save()
        if (shapes.isNotEmpty()) canvas.clipPath(planPath(shapes))
        canvas.drawPath(route, band)
        canvas.restore()
    }
}

/** About the robot's own width, so neighbouring passes join up into cleaned floor. */
private const val CLEANED_WIDTH_CELLS = 6.5f

private fun drawOverlays(canvas: Canvas, map: ParsedMap, palette: MapPalette, drawRestrictions: Boolean, includeRoute: Boolean = true) {
    if (includeRoute && map.pathMm.size >= 2) drawPath(canvas, map, palette)
    if (drawRestrictions) {
        map.carpetAreas.forEach { drawZone(canvas, map, it, CARPET_FILL, CARPET_STROKE) }
        map.thresholds.forEach { drawZone(canvas, map, it, THRESHOLD_FILL, THRESHOLD_STROKE) }
        map.noMopZones.forEach { drawZone(canvas, map, it, NO_MOP_FILL, NO_MOP_STROKE) }
        map.noGoZones.forEach { drawZone(canvas, map, it, NO_GO_FILL, NO_GO_STROKE) }
        map.virtualWalls.forEach { drawWall(canvas, map, it) }
    }
    if (includeRoute) drawMarkers(canvas, map, palette)
}

// Square dock, round robot: the two markers stay distinguishable without relying on colour.
private fun drawMarkers(canvas: Canvas, map: ParsedMap, palette: MapPalette, yaw: Float = 0f, squash: Float = 1f) {
    map.chargerMm?.let { p -> upright(canvas, map, p, yaw, squash) { drawMarker(canvas, map, p, palette.charger, palette.markerRing, square = true) } }
    map.robotMm?.let { p -> upright(canvas, map, p, yaw, squash) { drawMarker(canvas, map, p, palette.robot, palette.markerRing, square = false, headingDegrees = p.angle + 180f) } }
}

/** Draws a marker undoing the map's turn and tilt around its own spot, so it stays upright on screen. */
private inline fun upright(canvas: Canvas, map: ParsedMap, point: ParsedMapPoint, yaw: Float, squash: Float, draw: () -> Unit) {
    val x = (point.x / 50f) - map.pixelOffsetLeft
    val y = (map.height - 1) - ((point.y / 50f) - map.pixelOffsetTop)
    canvas.save()
    canvas.translate(x, y)
    canvas.rotate(-yaw)
    canvas.scale(1f, 1f / squash)
    canvas.translate(-x, -y)
    draw()
    canvas.restore()
}

/**
 * The route and the two markers, drawn straight to the screen so they stay sharp at any zoom; [scale] is layer pixels per cell.
 */
internal fun DrawScope.drawRouteAndMarkers(map: ParsedMap, view: MapView, scale: Int, dark: Boolean, faintRoute: Boolean = false) {
    val palette = if (dark) DarkPalette else LightPalette
    withTransform({
        // The same matrix as the floor, so the route lies on the rooms it ran over at any heading and tilt.
        transform(view.layerMatrix(0f))
        scale(scale.toFloat(), scale.toFloat(), Offset.Zero)
    }) {
        if (map.pathMm.size >= 2) drawPath(drawContext.canvas, map, palette, faint = faintRoute, band = false)
        drawMarkers(drawContext.canvas, map, palette, view.yawDegrees, view.squash)
    }
}

private fun drawZone(canvas: Canvas, map: ParsedMap, zone: MapZone, fill: Color, stroke: Color) {
    val path = Path()
    if (zone.isRoundCarpet) {
        val a = map.mmToCell(zone.minXmm, zone.minYmm)
        val b = map.mmToCell(zone.maxXmm, zone.maxYmm)
        path.addOval(Rect(minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y)))
    } else {
        val c0 = map.mmToCell(zone.x0, zone.y0)
        path.moveTo(c0.x, c0.y)
        val c1 = map.mmToCell(zone.x1, zone.y1); path.lineTo(c1.x, c1.y)
        val c2 = map.mmToCell(zone.x2, zone.y2); path.lineTo(c2.x, c2.y)
        val c3 = map.mmToCell(zone.x3, zone.y3); path.lineTo(c3.x, c3.y)
        path.close()
    }
    canvas.drawPath(path, Paint().apply { color = fill })
    canvas.drawPath(path, Paint().apply {
        color = stroke
        style = PaintingStyle.Stroke
        strokeWidth = 1f
    })
}

private fun drawWall(canvas: Canvas, map: ParsedMap, wall: VirtualWall) {
    val a = map.mmToCell(wall.x0, wall.y0)
    val b = map.mmToCell(wall.x1, wall.y1)
    canvas.drawLine(a, b, Paint().apply {
        color = WALL_STROKE
        strokeWidth = 1.5f
        strokeCap = StrokeCap.Round
    })
}

/** The route in grid cells, as (cleaning, trips to the dock to wash the mop). */
private fun routePaths(map: ParsedMap): Pair<Path, Path> {
    val main = Path()
    val wash = Path()
    var kind = -1
    var started = false
    for ((i, point) in map.pathMm.withIndex()) {
        val flag = map.pathFlags.getOrElse(i) { 0 }
        // As the app's route parser does: only bit 1 is a wash trip; bits 3 and 4 stay on the main route.
        val now = if (flag and 0b10 != 0) 2 else 0
        val cellX = (point.x / 50f) - map.pixelOffsetLeft
        val cellY = (map.height - 1) - ((point.y / 50f) - map.pixelOffsetTop)
        if (cellX !in 0f..map.width.toFloat() || cellY !in 0f..map.height.toFloat()) {
            started = false
            continue
        }
        val target = if (now == 2) wash else main
        if (!started || now != kind) target.moveTo(cellX, cellY) else target.lineTo(cellX, cellY)
        started = true
        kind = now
    }
    return main to wash
}

private fun drawPath(canvas: Canvas, map: ParsedMap, palette: MapPalette, faint: Boolean = false, band: Boolean = true) {
    val (main, wash) = routePaths(map)
    if (faint) {
        canvas.drawPath(main, Paint().apply {
            color = palette.robot.copy(alpha = MAP_IDLE_ROUTE_ALPHA)
            style = PaintingStyle.Stroke
            strokeWidth = MAP_IDLE_ROUTE_WIDTH_CELLS
            strokeCap = StrokeCap.Round
            strokeJoin = StrokeJoin.Round
        })
        return
    }
    // The ground the robot has covered, under the thin line of its route.
    if (band) canvas.drawPath(main, Paint().apply {
        color = palette.pathBand
        style = PaintingStyle.Stroke
        strokeWidth = CLEANED_WIDTH_CELLS
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
    })
    canvas.drawPath(main, Paint().apply {
        color = palette.path
        style = PaintingStyle.Stroke
        strokeWidth = 0.6f
        strokeCap = StrokeCap.Round
        strokeJoin = StrokeJoin.Round
    })
    // The trips to the dock to wash the mop are dashed.
    canvas.drawPath(wash, Paint().apply {
        color = palette.path.copy(alpha = 0.3f)
        style = PaintingStyle.Stroke
        strokeWidth = 0.9f
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 3f))
    })
}

private fun drawMarker(
    canvas: Canvas,
    map: ParsedMap,
    point: ParsedMapPoint,
    color: Color,
    ring: Color,
    square: Boolean,
    radius: Float = 4.4f,
    headingDegrees: Float = 0f,
) {

    val cellX = (point.x / 50f) - map.pixelOffsetLeft
    val cellYBottom = (point.y / 50f) - map.pixelOffsetTop
    // Flip Y to match the rendered orientation above.
    val cellY = (map.height - 1) - cellYBottom
    if (cellX !in 0f..map.width.toFloat() || cellY !in 0f..map.height.toFloat()) return
    val ringPaint = Paint().apply { this.color = ring }
    val fillPaint = Paint().apply { this.color = color }
    if (square) {
        val r = radius * 0.8f
        canvas.drawRoundRect(cellX - r - 1f, cellY - r - 1f, cellX + r + 1f, cellY + r + 1f, 2.5f, 2.5f, ringPaint)
        canvas.drawRoundRect(cellX - r, cellY - r, cellX + r, cellY + r, 2f, 2f, fillPaint)
        // A small house for the dock.
        val house = Path().apply {
            moveTo(cellX, cellY - r * 0.6f)
            lineTo(cellX + r * 0.6f, cellY - r * 0.05f)
            lineTo(cellX + r * 0.4f, cellY - r * 0.05f)
            lineTo(cellX + r * 0.4f, cellY + r * 0.55f)
            lineTo(cellX - r * 0.4f, cellY + r * 0.55f)
            lineTo(cellX - r * 0.4f, cellY - r * 0.05f)
            lineTo(cellX - r * 0.6f, cellY - r * 0.05f)
            close()
        }
        canvas.drawPath(house, Paint().apply { this.color = ring })
    } else {
        canvas.drawCircle(Offset(cellX, cellY), radius + 1.4f, ringPaint)
        drawRobotBody(canvas, Offset(cellX, cellY), radius, headingDegrees, color, ring)
    }
}

/** The robot as an accent disc with its laser turret on the side it is heading for. */
private fun drawRobotBody(canvas: Canvas, c: Offset, r: Float, headingDegrees: Float, color: Color, ring: Color) {
    canvas.drawCircle(c, r, Paint().apply { this.color = color })
    val rad = headingDegrees / 180f * PI.toFloat()
    val turret = Offset(c.x + r * 0.45f * cos(rad), c.y - r * 0.45f * sin(rad))
    canvas.drawCircle(turret, r * 0.26f, Paint().apply { this.color = ring })
}
