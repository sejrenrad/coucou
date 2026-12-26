package app.coucou.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// The greens and the yellow of the icon, on quiet surfaces: the widgets bring the colours.
private val Light = lightColorScheme(
    primary = Color(0xFF1F4A38),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6C945),
    onPrimaryContainer = Color(0xFF2E2503),
    secondary = Color(0xFF4B6357),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE8DF),
    onSecondaryContainer = Color(0xFF12291E),
    background = Color(0xFFFBFAF5),
    onBackground = Color(0xFF1C1D1A),
    surface = Color(0xFFFBFAF5),
    onSurface = Color(0xFF1C1D1A),
    surfaceVariant = Color(0xFFE6E6DD),
    onSurfaceVariant = Color(0xFF494B44),
    outline = Color(0xFF797B73),
    outlineVariant = Color(0xFFCACBC1),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F4EE),
    surfaceContainer = Color(0xFFF0EFE8),
    surfaceContainerHigh = Color(0xFFEAEAE2),
    surfaceContainerHighest = Color(0xFFE4E4DC),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFA9D2BC),
    onPrimary = Color(0xFF0E3323),
    primaryContainer = Color(0xFFF6C945),
    onPrimaryContainer = Color(0xFF2E2503),
    secondary = Color(0xFFB3CCBE),
    onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF2F463A),
    onSecondaryContainer = Color(0xFFD3E7DA),
    background = Color(0xFF131512),
    onBackground = Color(0xFFE4E4DD),
    surface = Color(0xFF131512),
    onSurface = Color(0xFFE4E4DD),
    surfaceVariant = Color(0xFF41443D),
    onSurfaceVariant = Color(0xFFC5C7BD),
    outline = Color(0xFF8F9188),
    outlineVariant = Color(0xFF44473F),
    surfaceContainerLowest = Color(0xFF0E100D),
    surfaceContainerLow = Color(0xFF1B1D1A),
    surfaceContainer = Color(0xFF1F221E),
    surfaceContainerHigh = Color(0xFF2A2C28),
    surfaceContainerHighest = Color(0xFF353732),
)

@Composable
fun CoucouTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, content = content)
