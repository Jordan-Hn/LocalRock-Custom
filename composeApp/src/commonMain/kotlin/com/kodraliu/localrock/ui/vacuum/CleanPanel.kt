package com.kodraliu.localrock.ui.vacuum

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kodraliu.localrock.shared.model.Scene
import com.kodraliu.localrock.shared.vacuum.VacuumStateCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStatus
import com.kodraliu.localrock.ui.AppColors
import com.kodraliu.localrock.ui.LocalDarkTheme
import com.kodraliu.localrock.ui.components.Icon
import com.kodraliu.localrock.ui.icons.Icons

internal enum class CleanTarget(val label: String) { FULL("Whole home"), ROOM("Rooms"), ZONE("Zone"), ROUTINE("Routines") }

/**
 * The floating panel under the map. At rest it says what Start will clean and how; during a clean it shows how far
 * along that is, with the controls for it.
 */
@Composable
internal fun CleanPanel(
    status: VacuumStatus,
    busy: Boolean,
    target: CleanTarget,
    modeTitle: String,
    modeDetail: String?,
    selectedRoomNames: List<String>,
    onTargetChange: (CleanTarget) -> Unit,
    onClean: () -> Unit,
    onCleanRooms: () -> Unit,
    onClearSelection: () -> Unit,
    onPause: () -> Unit,
    onSkipRoom: () -> Unit,
    onResume: () -> Unit,
    onStop: () -> Unit,
    onDock: () -> Unit,
    onCleaningMode: () -> Unit,
    onDockMenu: () -> Unit,
    selectedRoutine: Scene?,
    onRunRoutine: (Scene) -> Unit,
    routineStrip: @Composable () -> Unit,
) {
    val isCleaning = status.state in ACTIVE_CLEANING_STATES
    val isPaused = status.state == VacuumStateCodes.PAUSED
    val dark = LocalDarkTheme.current

    Surface(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = if (dark) 0.dp else 8.dp,
        border = if (dark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        Column(Modifier.animateContentSize()) {
            if (isCleaning || isPaused) {
                CleanProgress(status)
                Row(
                    Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isPaused) MainAction(Icons.Default.PlayArrow, "Resume", !busy, Modifier.weight(1f), onResume)
                    else MainAction(Icons.Default.Pause, "Pause", !busy, Modifier.weight(1f), onPause)
                    // Whole-home and room cleans go room by room; the robot can leave the one it is in.
                    if (status.state == VacuumStateCodes.CLEANING || status.state == VacuumStateCodes.SEGMENT_CLEANING) {
                        SquareAction(Icons.Default.SkipNext, "Skip this room", !busy, onSkipRoom)
                    }
                    SquareAction(Icons.Default.Stop, "Stop", !busy, onStop)
                    SquareAction(Icons.Default.Home, "Return to dock", !busy, onDock)
                }
            } else {
                TargetTabs(target, enabled = !busy, onSelect = onTargetChange)
                if (target == CleanTarget.ROOM) RoomSelectionLine(selectedRoomNames, onClear = onClearSelection)
                if (target == CleanTarget.ROUTINE) Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 10.dp)) { routineStrip() }
                Row(
                    Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !busy, onClickLabel = "Change cleaning mode", onClick = onCleaningMode)
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null)
                        Column {
                            Text(modeTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (modeDetail != null) Text(
                                modeDetail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    SquareAction(Icons.Default.Home, "Dock", !busy, onDockMenu)
                    val ready = when (target) {
                        CleanTarget.ROOM -> selectedRoomNames.isNotEmpty()
                        CleanTarget.ROUTINE -> selectedRoutine != null
                        else -> true
                    }
                    MainAction(Icons.Default.PlayArrow, "Start", !busy && ready) {
                        when (target) {
                            CleanTarget.ROOM -> onCleanRooms()
                            CleanTarget.ROUTINE -> selectedRoutine?.let(onRunRoutine)
                            else -> onClean()
                        }
                    }
                }
            }
        }
    }
}

/** How far the clean has got, with its ground, time and battery to the right. */
@Composable
private fun CleanProgress(status: VacuumStatus) {
    val percent = status.cleanPercent?.coerceIn(0, 100)
    // clean_area is in mm².
    val area = status.cleanArea?.takeIf { it > 0 }?.let { "${(it + 500_000) / 1_000_000} m²" }
    val minutes = status.cleanTime?.takeIf { it > 0 }?.let { "${it / 60} min" }
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                percent?.let { "$it%" } ?: area ?: "Starting",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    listOfNotNull(area.takeIf { percent != null }, minutes).joinToString(" in "),
                    style = MaterialTheme.typography.bodyMedium,
                )
                status.battery?.let {
                    Text(
                        "Battery $it%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (it <= 15) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
        if (percent != null) {
            Spacer(Modifier.height(10.dp))
            ThinProgress(percent, Modifier.fillMaxWidth())
        }
    }
}

/** A hairline bar: the accent over the panel's own line colour. */
@Composable
internal fun ThinProgress(percent: Int, modifier: Modifier = Modifier, color: Color = AppColors.Brand) = LinearProgressIndicator(
    progress = { percent / 100f },
    modifier = modifier.height(3.dp),
    color = color,
    trackColor = MaterialTheme.colorScheme.outlineVariant,
    strokeCap = StrokeCap.Round,
    gapSize = 0.dp,
    drawStopIndicator = {},
)

@Composable
private fun TargetTabs(target: CleanTarget, enabled: Boolean, onSelect: (CleanTarget) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
    ) {
        CleanTarget.entries.forEach { t ->
            val selected = t == target
            Column(
                Modifier
                    .width(IntrinsicSize.Max)
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(selected, enabled = enabled, role = Role.Tab) { onSelect(t) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    t.label,
                    style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Spacer(Modifier.height(5.dp))
                Surface(
                    color = if (selected) AppColors.Brand else Color.Transparent,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                ) {}
            }
        }
    }
}

/** Under the Rooms tab: a hint until rooms are tapped, then the picked rooms in cleaning order. */
@Composable
private fun RoomSelectionLine(roomNames: List<String>, onClear: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (roomNames.isEmpty()) "Tap rooms on the map to choose them"
            else roomNames.mapIndexed { i, n -> "${i + 1}. $n" }.joinToString("   "),
            style = MaterialTheme.typography.bodySmall,
            color = if (roomNames.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(vertical = 4.dp),
        )
        if (roomNames.isNotEmpty()) TextButton(onClick = onClear) { Text("Clear") }
    }
}

/** The one filled button of the panel. */
@Composable
private fun MainAction(icon: ImageVector, label: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (enabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Row(
            Modifier.padding(start = 14.dp, end = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.titleSmall, maxLines = 1)
        }
    }
}

@Composable
private fun SquareAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
    ) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label) }
    }
}
