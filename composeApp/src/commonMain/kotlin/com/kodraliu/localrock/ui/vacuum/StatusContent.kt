package com.kodraliu.localrock.ui.vacuum

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
    onMaintenance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val attention = attentionCount(status, consumables)
    val problems = status.dockProblems()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            when (attention) {
                0 -> "Nothing needs attention"
                1 -> "1 thing needs attention"
                else -> "$attention things need attention"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (attention == 0) AppColors.Good else MaterialTheme.colorScheme.error,
        )

        SectionTitle("Robot")
        val error = status.errorCode
        StatusRow("Errors", if (error == null) null else if (error == 0) "None" else VacuumErrorCodes.describe(error), bad = (error ?: 0) != 0)

        SectionTitle("Dock")
        val unknown = status.dockErrorStatus == null && status.dockStatus == null
        fun shown(problem: String?, fine: String = "OK"): String? = if (unknown) null else problem ?: fine
        val cleanWater = when {
            DockErrorCodes.REFILL_ERROR in problems -> "Refill error"
            DockErrorCodes.WATER_EMPTY in problems -> "Empty, refill it"
            else -> null
        }
        StatusRow("Clean water tank", shown(cleanWater), cleanWater != null)
        val dirtyWater = when {
            DockErrorCodes.DRAIN_ERROR in problems -> "Drain error"
            DockErrorCodes.DIRTY_TANK_LATCH_OPEN in problems -> "Cover not secured"
            DockErrorCodes.DIRTY_TANK_FULL in problems -> "Full or not installed"
            else -> null
        }
        StatusRow("Dirty water tank", shown(dirtyWater), dirtyWater != null)
        val bag = when (problems.firstOrNull { it in DockErrorCodes.DUST_CODES }) {
            null -> null
            DockErrorCodes.DUCT_BLOCKAGE -> "Full or blocked"
            DockErrorCodes.NO_DUSTBIN, DockErrorCodes.DUST_BAG_PROBLEM -> "Not installed"
            else -> "Can't empty"
        }
        // Counted, not measured: see ConsumableStatus.DUST_BAG_LIFETIME_RUNS.
        val filled = consumables?.dustCollections?.let { "About ${(it * 100 / ConsumableStatus.DUST_BAG_LIFETIME_RUNS).coerceAtMost(100)}% full" }
        StatusRow("Dust bag", shown(bag, filled ?: "OK"), bag != null)
        if (status.hasDetergentCartridge) {
            val low = DockErrorCodes.DETERGENT_LOW in problems
            StatusRow("Detergent cartridge", if (low) "Low" else if (status.detergentInUse) "OK" else "Not in use", low, quiet = !status.detergentInUse)
        }
        // Anything the rows above have no place for, such as a blocked cleaning tray.
        val covered = DockErrorCodes.DUST_CODES + setOf(
            DockErrorCodes.REFILL_ERROR, DockErrorCodes.WATER_EMPTY, DockErrorCodes.DRAIN_ERROR,
            DockErrorCodes.DIRTY_TANK_LATCH_OPEN, DockErrorCodes.DIRTY_TANK_FULL, DockErrorCodes.DETERGENT_LOW,
        )
        (problems - covered).forEach { StatusRow("Dock", DockErrorCodes.describe(it), bad = true) }
        if ((status.dockErrorStatus ?: 0) != 0) {
            Button(onClick = onResolved, enabled = !busy, modifier = Modifier.fillMaxWidth()) { Text("I've fixed it") }
        }

        SectionTitle("Maintenance, life left")
        if (consumables == null) StatusRow("Parts", null, bad = false)
        else CarePart.entries.forEach { part -> part.used(consumables)?.let { CareRow(part, it) } }
        OutlinedButton(onClick = onMaintenance, modifier = Modifier.fillMaxWidth()) { Text("Open maintenance") }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(
    text,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(top = 4.dp),
)

/** [value] is null while the robot has not said. */
@Composable
private fun StatusRow(label: String, value: String?, bad: Boolean, quiet: Boolean = false) {
    val color = when {
        value == null || quiet -> MaterialTheme.colorScheme.onSurfaceVariant
        bad -> MaterialTheme.colorScheme.error
        else -> AppColors.Good
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Dot(color)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value ?: "Unknown", style = MaterialTheme.typography.bodyMedium, color = color, fontWeight = FontWeight.Medium)
    }
}

/** Coloured in the official app's steps: fine above 20%, soon above 5%, then due. */
@Composable
private fun CareRow(part: CarePart, used: Long) {
    val left = ConsumableStatus.percentLeft(used, part.life)
    val color = when {
        left > 20 -> AppColors.Good
        left > 5 -> AppColors.Warn
        else -> MaterialTheme.colorScheme.error
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Dot(color)
        Text(part.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        LinearProgressIndicator(
            progress = { left / 100f },
            modifier = Modifier.weight(0.8f),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            when {
                used < part.life -> "$left%"
                part.replace -> "Replace"
                else -> "Clean"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun Dot(color: Color) = Box(Modifier.size(8.dp).background(color, CircleShape))
