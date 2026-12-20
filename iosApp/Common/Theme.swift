import SwiftUI
import Shared

extension Color {
    /// 0xAARRGGBB, as the shared module stores colours.
    init(argb: Int64) {
        self.init(
            .sRGB,
            red: Double((argb >> 16) & 0xFF) / 255,
            green: Double((argb >> 8) & 0xFF) / 255,
            blue: Double(argb & 0xFF) / 255,
            opacity: Double((argb >> 24) & 0xFF) / 255
        )
    }
}

/// The shared palette as SwiftUI colours.
struct PatroTheme {
    let bg, card, fg, dim, faint, line, accent, onAccent: Color

    private init(_ colors: ColorProvider) {
        bg = Color(argb: colors.bg)
        card = Color(argb: colors.card)
        fg = Color(argb: colors.fg)
        dim = Color(argb: colors.dim)
        faint = Color(argb: colors.faint)
        line = Color(argb: colors.line)
        accent = Color(argb: colors.accent)
        onAccent = Color(argb: colors.onAccent)
    }

    static let dark = PatroTheme(ThemeProviderKt.DarkTheme.colors)
    static let light = PatroTheme(ThemeProviderKt.LightTheme.colors)

    static func of(_ scheme: ColorScheme) -> PatroTheme { scheme == .dark ? dark : light }
}
