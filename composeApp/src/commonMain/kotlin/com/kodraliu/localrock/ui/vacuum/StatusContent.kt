package com.kodraliu.localrock.ui.vacuum

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kodraliu.localrock.shared.vacuum.CarePart
import com.kodraliu.localrock.shared.vacuum.ConsumableStatus
import com.kodraliu.localrock.shared.vacuum.DockErrorCodes
import com.kodraliu.localrock.shared.vacuum.VacuumErrorCodes
import com.kodraliu.localrock.shared.vacuum.VacuumStatus
import com.kodraliu.localrock.shared.vacuum.detergentInUse
import com.kodraliu.localrock.shared.vacuum.dockProblems
import com.kodraliu.localrock.shared.vacuum.hasDetergentCartridge
import com.kodraliu.localrock.shared.vacuum.partsDue
import com.kodraliu.localrock.ui.AppColors
import com.kodraliu.localrock.ui.components.Button
import com.kodraliu.localrock.ui.components.Icon
import com.kodraliu.localrock.ui.components.OutlinedButton
import com.kodraliu.localrock.ui.icons.Icons

/** How many things want a person: a robot error, dock problems and parts past their life. */
internal fun attentionCount(status: VacuumStatus, consumables: ConsumableStatus?): Int =
    (if ((status.errorCode ?: 0) != 0) 1 else 0) + status.dockProblems().size + (consumables?.partsDue()?.size ?: 0)

/** The robot, its dock and its parts at a glance. Opened from the robot's page and from its settings. */
@Composable
internal fun StatusContent(
    status: VacuumStatus,
    consumables: ConsumableStatus?,
    busy: Boolean,
    onResolved: () -> Unit,
    onPartDone: (CarePart) -> Unit,
    onMaintenance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val problems = status.dockProblems()
    var confirming by remember { mutableStateOf<CarePart?>(null) }
    confirming?.let { part ->
        ResetPartDialog(part, onConfirm = { confirming = null; onPartDone(part) }, onDismiss = { confirming = null })
    }
    Column(modifier.fillMaxWidth()) {
        // What needs doing comes first, each with the button that clears it.
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            status.dockErrorStatus?.takeIf { it != DockErrorCodes.OK }?.let {
                TaskCard(DockErrorCodes.describe(it), "Put it right at the dock, then clear it.", "Fixed", busy, onResolved)
            }
            consumables?.partsDue()?.forEach { part ->
                val used = part.used(consumables) ?: 0L
                TaskCard(part.reminderText(used), part.usage(used), "Done", busy) { confirming = part }
            }
        }

        SectionLabel("Dock")
        val unknown = status.dockErrorStatus == null && status.dockStatus == null
        fun shown(problem: String?, fine: String = "OK") = if (unknown) "Unknown" else problem ?: fine
        val cleanWater = when {
            DockErrorCodes.REFILL_ERROR in problems -> "Refill error"
            DockErrorCodes.WATER_EMPTY in problems -> "Empty"
            else -> null
        }
        StatusRow(Icons.Default.WaterDrop, "Clean water", shown(cleanWater), cleanWater != null)
        val dirtyWater = when {
            DockErrorCodes.DRAIN_ERROR in problems -> "Drain error"
            DockErrorCodes.DIRTY_TANK_LATCH_OPEN in problems -> "Cover not secured"
            DockErrorCodes.DIRTY_TANK_FULL in problems -> "Full or not installed"
            else -> null
        }
        StatusRow(Icons.Default.Bucket, "Dirty water", shown(dirtyWater), dirtyWater != null)
        val bag = when (problems.firstOrNull { it in DockErrorCodes.DUST_CODES }) {
            null -> null
            DockErrorCodes.DUCT_BLOCKAGE -> "Full or blocked"
            DockErrorCodes.NO_DUSTBIN, DockErrorCodes.DUST_BAG_PROBLEM -> "Not installed"
            else -> "Can't empty"
        }
        // Counted, not measured: see ConsumableStatus.DUST_BAG_LIFETIME_RUNS.
        val filled = consumables?.dustCollections?.let { "About ${(it * 100 / ConsumableStatus.DUST_BAG_LIFETIME_RUNS).coerceAtMost(100)}% full" }
        StatusRow(Icons.Default.Delete, "Dust bag", shown(bag, filled ?: "OK"), bag != null)
        if (status.hasDetergentCartridge) {
            val low = DockErrorCodes.DETERGENT_LOW in problems
            StatusRow(Icons.Default.Bottle, "Detergent", if (low) "Low" else if (status.detergentInUse) "OK" else "Not in use", low)
        }
        // Anything the rows above have no place for, such as a blocked cleaning tray.
        val covered = DockErrorCodes.DUST_CODES + setOf(
            DockErrorCodes.REFILL_ERROR, DockErrorCodes.WATER_EMPTY, DockErrorCodes.DRAIN_ERROR,
            DockErrorCodes.DIRTY_TANK_LATCH_OPEN, DockErrorCodes.DIRTY_TANK_FULL, DockErrorCodes.DETERGENT_LOW,
        )
        (problems - covered).forEach { StatusRow(Icons.Default.Home, "Dock", DockErrorCodes.describe(it), bad = true) }
        val error = status.errorCode
        StatusRow(
            Icons.Default.ErrorOutline, "Errors",
            if (error == null) "Unknown" else if (error == 0) "None" else VacuumErrorCodes.describe(error),
            bad = (error ?: 0) != 0, last = true,
        )

        SectionLabel("Life left")
        val parts = consumables?.let { c -> CarePart.entries.mapNotNull { part -> part.used(c)?.let { part to it } } }.orEmpty()
        if (parts.isEmpty()) Text(
            "The robot hasn't reported its parts yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        parts.chunked(3).forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth().padding(vertical = 13.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { (part, used) -> PartLife(part, used, Modifier.weight(1f)) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(onClick = onMaintenance, modifier = Modifier.fillMaxWidth()) { Text("Open maintenance") }
    }
}

private fun CarePart.usage(used: Long): String = when {
    life >= 3600 -> "${used / 3600} hours of use. Due every ${life / 3600}."
    else -> "$used times used. Due every $life."
}

/** One thing to do, on a raised card. */
@Composable
private fun TaskCard(title: String, detail: String, action: String, busy: Boolean, onAction: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onAction, enabled = !busy) { Text(action) }
        }
    }
}

/** A quiet heading over a group of rows. */
@Composable
internal fun SectionLabel(text: String, modifier: Modifier = Modifier) = Text(
    text,
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier.padding(top = 22.dp, bottom = 8.dp),
)

@Composable
private fun StatusRow(icon: ImageVector, label: String, value: String, bad: Boolean, last: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 46.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, contentDescription = null, tint = if (bad) AppColors.Warn else AppColors.Quiet)
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = if (bad) AppColors.Warn else AppColors.Quiet)
    }
    if (!last) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

/** Shown in the official app's steps: fine above 20%, soon above 5%, then due. */
@Composable
private fun PartLife(part: CarePart, used: Long, modifier: Modifier) {
    val left = ConsumableStatus.percentLeft(used, part.life)
    Column(modifier) {
        Text(part.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(
            if (used < part.life) "$left%" else if (part.replace) "Replace" else "Clean",
            style = MaterialTheme.typography.headlineSmall,
            color = if (left <= 5) AppColors.Warn else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Spacer(Modifier.height(8.dp))
        ThinProgress(if (used < part.life) left else 100, Modifier.fillMaxWidth(), color = if (left <= 20) AppColors.Warn else AppColors.Brand)
    }
}

/** The counters drive the reminders and can't be put back, so a stray tap must not clear one. */
@Composable
internal fun ResetPartDialog(part: CarePart, onConfirm: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Reset ${part.title.lowercase()}?") },
    text = { Text("Only do this once it has been ${if (part.replace) "replaced" else "cleaned"}. The old count can't be restored.") },
    confirmButton = { TextButton(onClick = onConfirm) { Text("Reset") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
)
