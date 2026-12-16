package io.github.gongkddz.debtbook.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.isSystemInDarkTheme

val Indigo = Color(0xFF2B3A67)
val Copper = Color(0xFFC08457)
val NightBg = Color(0xFF12141A)
val NightSurface = Color(0xFF1A1D26)
val NightText = Color(0xFFECEFF4)

private val DarkScheme = darkColorScheme(
    primary = Copper,
    onPrimary = Color(0xFF1A1206),
    primaryContainer = Color(0xFF3A2A18),
    onPrimaryContainer = Color(0xFFF2D9BE),
    secondary = Color(0xFF8FA3D9),
    onSecondary = Color(0xFF101728),
    secondaryContainer = Color(0xFF232A3C),
    onSecondaryContainer = Color(0xFFC7D3F0),
    tertiary = Color(0xFF8FBF9C),
    background = NightBg,
    onBackground = NightText,
    surface = NightSurface,
    onSurface = NightText,
    surfaceVariant = Color(0xFF232734),
    onSurfaceVariant = Color(0xFFB9C0D4),
    surfaceContainer = NightSurface,
    surfaceContainerHigh = Color(0xFF22262F),
    surfaceContainerHighest = Color(0xFF2A2F3A),
    surfaceContainerLow = Color(0xFF161921),
    surfaceContainerLowest = NightBg,
    outline = Color(0xFF5A6172),
    outlineVariant = Color(0xFF2E3340),
    error = Color(0xFFE08A7E),
)

private val LightScheme = lightColorScheme(
    primary = Indigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3E8F7),
    onPrimaryContainer = Indigo,
    secondary = Copper,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E6D8),
    onSecondaryContainer = Color(0xFF6B4A2A),
    tertiary = Color(0xFF3F7D58),
    background = Color(0xFFF6F7FA),
    onBackground = Color(0xFF14171F),
    surface = Color.White,
    onSurface = Color(0xFF14171F),
    surfaceVariant = Color(0xFFEDEFF5),
    onSurfaceVariant = Color(0xFF4A5164),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFF1F2F7),
    surfaceContainerHighest = Color(0xFFE8EAF1),
    surfaceContainerLow = Color(0xFFFAFAFD),
    surfaceContainerLowest = Color.White,
    outline = Color(0xFF8A8F9C),
    outlineVariant = Color(0xFFE2E5EC),
    error = Color(0xFFB3261E),
)

@Composable
fun DebtBookTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, content = content)
}
