package app.patro.wrappers

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.patro.features.settings.domain.entities.ThemeMode
import app.patro.presentation.components.ColorProvider
import app.patro.presentation.components.DarkTheme
import app.patro.presentation.components.LightTheme

/** The shared palette as Compose colours. */
@Immutable
data class PatroColors(
    val bg: Color,
    val card: Color,
    val fg: Color,
    val dim: Color,
    val faint: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
)

private fun ColorProvider.toCompose() = PatroColors(
    bg = Color(bg),
    card = Color(card),
    fg = Color(fg),
    dim = Color(dim),
    faint = Color(faint),
    line = Color(line),
    accent = Color(accent),
    onAccent = Color(onAccent),
)

private val DarkColors = DarkTheme.colors.toCompose()
private val LightColors = LightTheme.colors.toCompose()

val LocalColors = staticCompositionLocalOf { DarkColors }

object Type {
    val hero = TextStyle(fontSize = 52.sp, lineHeight = 60.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.SansSerif)
    val label = TextStyle(fontSize = 11.sp, letterSpacing = 1.6.sp, fontWeight = FontWeight.Medium, fontFamily = FontFamily.SansSerif)
    val body = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontFamily = FontFamily.SansSerif)
    val small = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontFamily = FontFamily.SansSerif)
    val title = TextStyle(fontSize = 22.sp, lineHeight = 30.sp, fontFamily = FontFamily.SansSerif)
    val headline = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontFamily = FontFamily.SansSerif)
}

@Composable
fun AppTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    SystemBarIcons(dark)
    val c = if (dark) DarkColors else LightColors
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = c.fg, onPrimary = c.bg, secondary = c.dim, background = c.bg, onBackground = c.fg,
        surface = c.card, onSurface = c.fg, surfaceVariant = c.faint, onSurfaceVariant = c.dim,
        surfaceContainerLow = c.card, surfaceContainer = c.card, surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.faint, outline = c.line, error = c.accent,
    )
    CompositionLocalProvider(LocalColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

/** Clock and battery icons must contrast with the app's theme, which can differ from the phone's. */
@Composable
private fun SystemBarIcons(dark: Boolean) {
    val view = LocalView.current
    LaunchedEffect(dark) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).run {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
}
