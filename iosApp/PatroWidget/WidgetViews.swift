import SwiftUI
import Shared
import WidgetKit

struct DayWidgetView: View {
    @Environment(\.widgetFamily) private var family
    @Environment(\.colorScheme) private var colorScheme
    let content: WidgetContent

    var body: some View {
        let isLockScreen = family == .accessoryCircular
        let theme = PatroTheme.of(colorScheme)
        let color = content.isDayOff ? theme.accent : theme.fg
        ZStack {
            if isLockScreen { AccessoryWidgetBackground() }
            VStack(spacing: isLockScreen ? -2 : 0) {
                Text(content.day)
                    .font(.system(size: isLockScreen ? 28 : 84, weight: .medium))
                    .minimumScaleFactor(0.5)
                Text(content.month)
                    .font(.system(size: isLockScreen ? 11 : 20, weight: .medium))
                    .minimumScaleFactor(0.7)
            }
            .lineLimit(1)
            .foregroundStyle(isLockScreen ? AnyShapeStyle(.primary) : AnyShapeStyle(color))
            .padding(isLockScreen ? 4 : 0)
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(content.day) \(content.month)")
    }
}

/// The first two lines (the dates) are large, the rest small.
struct LinesWidgetView: View {
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.widgetFamily) private var family
    let content: WidgetContent

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            ForEach(Array(content.lines.enumerated()), id: \.offset) { i, line in
                Text(line.text)
                    .font(.system(size: size(i), weight: i < 3 ? .medium : .regular))
                    .foregroundStyle(color(line.tone))
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
    }

    private func size(_ line: Int) -> CGFloat {
        switch line {
        case 0: return family == .systemSmall ? 20 : 22
        case 1: return family == .systemSmall ? 18 : 20
        default: return 15
        }
    }

    private func color(_ tone: WidgetTone) -> Color {
        let theme = PatroTheme.of(colorScheme)
        switch tone {
        case .red: return theme.accent
        case .dim: return theme.dim
        default: return theme.fg
        }
    }
}

extension View {
    /// Background and tap target shared by every widget. Tapping opens the app at today.
    func patroWidget() -> some View {
        modifier(PatroWidgetStyle())
    }
}

private struct PatroWidgetStyle: ViewModifier {
    @Environment(\.colorScheme) private var colorScheme

    func body(content: Content) -> some View {
        content
            .containerBackground(PatroTheme.of(colorScheme).card, for: .widget)
            .widgetURL(URL(string: "patro://today"))
    }
}
