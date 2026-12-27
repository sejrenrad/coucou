package app.coucou.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

// Black and white: the widgets bring the colours.
private val Ink = Color(0xFF17181C)
private val Paper = Color(0xFFF4F4F6)

private val Light = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Ink,
    onPrimaryContainer = Color.White,
    secondary = Ink,
    onSecondary = Color.White,
    secondaryContainer = Ink,
    onSecondaryContainer = Color.White,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    // What is raised stays white: Material would turn it grey.
    surfaceTint = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFECECEF),
    onSurfaceVariant = Color(0xFF55575F),
    outline = Color(0xFF767880),
    outlineVariant = Color(0xFFD4D5DA),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8F8F9),
    surfaceContainer = Color(0xFFF3F3F5),
    surfaceContainerHigh = Color(0xFFF3F3F5),
    surfaceContainerHighest = Color(0xFFE6E6EA),
)

private val Dark = darkColorScheme(
    primary = Paper,
    onPrimary = Ink,
    primaryContainer = Paper,
    onPrimaryContainer = Ink,
    secondary = Paper,
    onSecondary = Ink,
    secondaryContainer = Paper,
    onSecondaryContainer = Ink,
    background = Ink,
    onBackground = Paper,
    surface = Ink,
    onSurface = Paper,
    surfaceVariant = Color(0xFF33353C),
    onSurfaceVariant = Color(0xFFBBBDC6),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF43454D),
    surfaceContainerLowest = Color(0xFF101114),
    surfaceContainerLow = Color(0xFF1D1E23),
    surfaceContainer = Color(0xFF23252B),
    surfaceContainerHigh = Color(0xFF282A31),
    surfaceContainerHighest = Color(0xFF383A42),
)

/** For the few big titles. */
@Composable
fun titleStyle(): TextStyle {
    val assets = LocalContext.current.assets
    val serif = remember(assets) { FontFamily(Font("fonts/instrument-serif.ttf", assets)) }
    return TextStyle(fontFamily = serif, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = (-.02).em)
}

@OptIn(ExperimentalTextApi::class)
@Composable
fun CoucouTheme(content: @Composable () -> Unit) {
    val assets = LocalContext.current.assets
    val typography = remember(assets) {
        val figtree = FontFamily(
            listOf(400, 500, 600, 700).map {
                Font("fonts/figtree.ttf", assets, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
            },
        )
        fun TextStyle.ours(weight: Int) = copy(fontFamily = figtree, fontWeight = FontWeight(weight), letterSpacing = 0.sp)
        with(Typography()) {
            Typography(
                displayLarge = displayLarge.ours(400), displayMedium = displayMedium.ours(400), displaySmall = displaySmall.ours(400),
                headlineLarge = headlineLarge.ours(500), headlineMedium = headlineMedium.ours(500), headlineSmall = headlineSmall.ours(500),
                titleLarge = titleLarge.ours(600), titleMedium = titleMedium.ours(600), titleSmall = titleSmall.ours(600),
                bodyLarge = bodyLarge.ours(500), bodyMedium = bodyMedium.ours(500), bodySmall = bodySmall.ours(500),
                labelLarge = labelLarge.ours(600).copy(fontSize = 15.sp), labelMedium = labelMedium.ours(600), labelSmall = labelSmall.ours(600),
            )
        }
    }
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = typography, content = content)
}
