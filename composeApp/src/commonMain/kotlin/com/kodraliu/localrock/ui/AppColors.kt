package com.kodraliu.localrock.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/** The few colours with a meaning of their own, in the shade the current theme needs. */
object AppColors {
    /** What is chosen, or moving: the picked tab, picked rooms, progress, the robot on the map. */
    val Brand: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.tertiary

    /** Finished or confirmed. Things that are merely fine stay grey. */
    val Good: Color @Composable @ReadOnlyComposable get() = if (LocalDarkTheme.current) Color(0xFF6CCB9A) else Color(0xFF1F7A55)

    /** Needs a person, soon or now. */
    val Warn: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.error

    /** Icons in lists and menus. */
    val Quiet: Color @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant
}
