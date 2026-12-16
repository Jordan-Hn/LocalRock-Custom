package com.kodraliu.localrock.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kodraliu.localrock.resources.Res
import com.kodraliu.localrock.resources.geist_medium
import com.kodraliu.localrock.resources.geist_regular
import com.kodraliu.localrock.resources.geist_semibold
import org.jetbrains.compose.resources.Font

/**
 * Makes the status and navigation bar icons readable over the app's own theme. The app draws
 * edge to edge, so the bars are transparent over its content; their icon colour must follow
 * the theme the app chose (Light/Dark/System setting), not the phone's dark mode.
 */
@Composable
expect fun SystemBarsAppearance(darkTheme: Boolean)

// Ink on cool grey, with white panels. Ink also fills the main buttons; the one accent marks what is chosen
// or moving, and orange only what needs a person.
private val Ink = Color(0xFF15181E)
private val Paper = Color(0xFFF4F5F7)
private val Night = Color(0xFF0C0E12)
private val Snow = Color(0xFFF1F3F6)

private val LightColors = lightColorScheme(
    primary = Ink, onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E7FF), onPrimaryContainer = Color(0xFF2A35A8),
    inversePrimary = Color(0xFF8B97FF),
    secondary = Color(0xFF5D636E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7E9EE), onSecondaryContainer = Ink,
    tertiary = Color(0xFF4B5BFF), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE4E7FF), onTertiaryContainer = Color(0xFF2A35A8),
    background = Paper, onBackground = Ink,
    surface = Paper, onSurface = Ink, surfaceTint = Paper,
    surfaceVariant = Color(0xFFE7E9EE), onSurfaceVariant = Color(0xFF666C77),
    surfaceBright = Color.White, surfaceDim = Color(0xFFE0E3E8),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFEEF0F3),
    outline = Color(0xFFBFC4CD), outlineVariant = Color(0xFFE3E5EA),
    error = Color(0xFFC8400C), onError = Color.White,
    errorContainer = Color(0xFFFBE7DD), onErrorContainer = Color(0xFF6E2405),
    inverseSurface = Ink, inverseOnSurface = Snow, scrim = Color.Black,
)

private val DarkColors = darkColorScheme(
    primary = Snow, onPrimary = Night,
    primaryContainer = Color(0xFF262C55), onPrimaryContainer = Color(0xFFD5DAFF),
    inversePrimary = Color(0xFF4B5BFF),
    secondary = Color(0xFFA9AFBB), onSecondary = Night,
    secondaryContainer = Color(0xFF242932), onSecondaryContainer = Snow,
    tertiary = Color(0xFF8B97FF), onTertiary = Night,
    tertiaryContainer = Color(0xFF262C55), onTertiaryContainer = Color(0xFFD5DAFF),
    background = Night, onBackground = Snow,
    surface = Night, onSurface = Snow, surfaceTint = Night,
    surfaceVariant = Color(0xFF242932), onSurfaceVariant = Color(0xFF8F96A3),
    surfaceBright = Color(0xFF242932), surfaceDim = Night,
    surfaceContainerLowest = Color(0xFF12151A), surfaceContainerLow = Color(0xFF16191F),
    surfaceContainer = Color(0xFF16191F), surfaceContainerHigh = Color(0xFF16191F), surfaceContainerHighest = Color(0xFF242932),
    outline = Color(0xFF4A515E), outlineVariant = Color(0xFF23272F),
    error = Color(0xFFFF8A5B), onError = Night,
    errorContainer = Color(0xFF43200F), onErrorContainer = Color(0xFFFFD9C8),
    inverseSurface = Snow, inverseOnSurface = Ink, scrim = Color.Black,
)

internal val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
private fun appTypography(): Typography {
    val geist = FontFamily(
        Font(Res.font.geist_regular, FontWeight.Normal),
        Font(Res.font.geist_medium, FontWeight.Medium),
        Font(Res.font.geist_semibold, FontWeight.SemiBold),
        Font(Res.font.geist_semibold, FontWeight.Bold),
    )
    fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) =
        TextStyle(fontFamily = geist, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp)
    return Typography(
        displayLarge = style(40, 46, FontWeight.Medium, -1f),
        displayMedium = style(34, 40, FontWeight.Medium, -0.8f),
        displaySmall = style(30, 36, FontWeight.Medium, -0.6f),
        headlineLarge = style(28, 34, FontWeight.Medium, -0.5f),
        headlineMedium = style(26, 30, FontWeight.Medium, -0.5f),
        headlineSmall = style(21, 26, FontWeight.Medium, -0.4f),
        titleLarge = style(17, 22, FontWeight.SemiBold, -0.2f),
        titleMedium = style(15, 20, FontWeight.Medium, -0.1f),
        titleSmall = style(14, 19, FontWeight.Medium),
        bodyLarge = style(14, 20),
        bodyMedium = style(13, 18),
        bodySmall = style(12, 16),
        labelLarge = style(13, 18, FontWeight.Medium),
        labelMedium = style(12, 16, FontWeight.Medium),
        labelSmall = style(11, 14, FontWeight.Medium),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LocalRockTheme(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides dark) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = appTypography(),
            shapes = AppShapes,
            content = content,
        )
    }
}
