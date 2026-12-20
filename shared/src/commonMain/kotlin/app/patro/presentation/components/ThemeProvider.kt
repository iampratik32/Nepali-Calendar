package app.patro.presentation.components

/** Colours as 0xAARRGGBB so Compose and SwiftUI can both build theirs from one place. */
data class ColorProvider(
    val bg: Long,
    val card: Long,
    val fg: Long,
    val dim: Long,
    val faint: Long,
    val line: Long,
    val accent: Long,
    val onAccent: Long,
)

data class AppTheme(val isDark: Boolean, val colors: ColorProvider)

val DarkTheme = AppTheme(
    isDark = true,
    colors = ColorProvider(
        bg = 0xFF000000,
        card = 0xFF141414,
        fg = 0xFFF2F2F2,
        dim = 0xFF8A8A8A,
        faint = 0xFF262626,
        line = 0xFF2A2A2A,
        accent = 0xFFD71921,
        onAccent = 0xFFFFFFFF,
    ),
)

val LightTheme = AppTheme(
    isDark = false,
    colors = ColorProvider(
        bg = 0xFFF2F2F0,
        card = 0xFFFFFFFF,
        fg = 0xFF111111,
        dim = 0xFF6E6E6E,
        faint = 0xFFE0E0DE,
        line = 0xFFDADAD8,
        accent = 0xFFD71921,
        onAccent = 0xFFFFFFFF,
    ),
)
