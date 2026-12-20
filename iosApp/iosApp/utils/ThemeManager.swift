import SwiftUI
import Shared

private struct ThemeKey: EnvironmentKey {
    static let defaultValue = PatroTheme.dark
}

extension EnvironmentValues {
    var theme: PatroTheme {
        get { self[ThemeKey.self] }
        set { self[ThemeKey.self] = newValue }
    }
}

/// Applies the theme chosen in Settings, or the system's.
struct ThemedRootView<Content: View>: View {
    let mode: ThemeMode
    @ViewBuilder let content: () -> Content

    var body: some View {
        ThemedContent(content: content)
            .preferredColorScheme(preferredScheme)
    }

    private var preferredScheme: ColorScheme? {
        switch mode {
        case .dark: return .dark
        case .light: return .light
        default: return nil
        }
    }
}

/// Reads the colour scheme below `preferredColorScheme`, so an override is already applied.
struct ThemedContent<Content: View>: View {
    @Environment(\.colorScheme) private var colorScheme
    @ViewBuilder let content: () -> Content

    var body: some View {
        let theme = PatroTheme.of(colorScheme)
        ZStack {
            theme.bg.ignoresSafeArea()
            content()
        }
        .environment(\.theme, theme)
        .tint(theme.accent)
    }
}
