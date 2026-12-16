package com.kodraliu.localrock.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodraliu.localrock.ui.AppColors
import com.kodraliu.localrock.ui.LocalDarkTheme
import com.kodraliu.localrock.ui.icons.Icons

/** One line of a menu or sheet: an icon, what it is, and what it is set to. Without [onClick] it only tells. */
@Composable
internal fun MenuRow(
    icon: ImageVector,
    title: String,
    value: String? = null,
    enabled: Boolean = true,
    attention: Boolean = false,
    inset: Dp = 20.dp,
    onClick: (() -> Unit)?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .padding(horizontal = inset),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, tint = AppColors.Quiet)
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        value?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = if (attention) AppColors.Warn else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 190.dp),
            )
        }
        if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(16.dp), MaterialTheme.colorScheme.outline)
    }
}

/** A few choices side by side in one tray, the chosen one raised. */
@Composable
internal fun Segments(options: List<String>, selectedIndex: Int, enabled: Boolean = true, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val dark = LocalDarkTheme.current
    Surface(
        modifier = modifier.fillMaxWidth().height(38.dp),
        shape = RoundedCornerShape(13.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(Modifier.padding(3.dp)) {
            options.forEachIndexed { i, option ->
                val selected = i == selectedIndex
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected, enabled = enabled, role = Role.RadioButton) { onSelect(i) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (!selected) Color.Transparent else if (dark) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = if (selected && !dark) 1.dp else 0.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            option,
                            style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
