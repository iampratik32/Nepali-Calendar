import SwiftUI
import Shared

/// Text styles matching the Android app. They scale with the user's text size.
extension Font {
    static let patroLabel = Font.system(.caption2, weight: .medium)
    static let patroSmall = Font.system(.footnote)
    static let patroBody = Font.system(.callout)
    static let patroTitle = Font.system(.title2)
    static let patroHeadline = Font.system(.title)
}

struct SectionLabel: View {
    @Environment(\.theme) private var theme
    let text: String
    var color: Color?

    init(_ text: String, color: Color? = nil) {
        self.text = text
        self.color = color
    }

    var body: some View {
        Text(text.uppercased())
            .font(.patroLabel)
            .tracking(1.6)
            .foregroundStyle(color ?? theme.dim)
            .accessibilityLabel(text)
            .accessibilityAddTraits(.isHeader)
    }
}

struct PatroCard<Content: View>: View {
    @Environment(\.theme) private var theme
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: 0, content: content)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(20)
            .background(theme.card, in: RoundedRectangle(cornerRadius: 24))
    }
}

/// Small rounded text button (outlined pill).
struct Pill: View {
    @Environment(\.theme) private var theme
    @Environment(\.isEnabled) private var isEnabled
    let text: String
    var selected = false
    var accent = false
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(text)
                .font(.patroSmall)
                .foregroundStyle(foreground)
                .padding(.horizontal, 16)
                .padding(.vertical, 9)
                .background(background, in: Capsule())
                .overlay { if !accent && !selected { Capsule().stroke(theme.line) } }
                .contentShape(Capsule())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private var background: Color {
        if accent { return theme.accent.opacity(isEnabled ? 1 : 0.5) }
        return selected ? theme.fg : .clear
    }

    private var foreground: Color {
        if accent { return theme.onAccent }
        if selected { return theme.bg }
        return isEnabled ? theme.fg : theme.dim
    }
}

struct RoundButton: View {
    @Environment(\.theme) private var theme
    let systemImage: String
    let label: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: systemImage)
                .foregroundStyle(theme.fg)
                .frame(width: 44, height: 44)
                .background(theme.faint, in: Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

struct Dot: View {
    let color: Color
    var size: CGFloat = 6

    var body: some View {
        Circle().fill(color).frame(width: size, height: size)
    }
}

/// Lays pills out left to right, wrapping onto new lines.
struct FlowLayout: Layout {
    var spacing: CGFloat = 8

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        arrange(width: proposal.width ?? .infinity, subviews).size
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        let origins = arrange(width: bounds.width, subviews).origins
        for (subview, origin) in zip(subviews, origins) {
            subview.place(at: CGPoint(x: bounds.minX + origin.x, y: bounds.minY + origin.y), proposal: .unspecified)
        }
    }

    private func arrange(width: CGFloat, _ subviews: Subviews) -> (size: CGSize, origins: [CGPoint]) {
        var origins: [CGPoint] = []
        var x: CGFloat = 0, y: CGFloat = 0, rowHeight: CGFloat = 0, widest: CGFloat = 0
        for subview in subviews {
            let size = subview.sizeThatFits(.unspecified)
            if x > 0, x + size.width > width {
                x = 0
                y += rowHeight + spacing
                rowHeight = 0
            }
            origins.append(CGPoint(x: x, y: y))
            x += size.width + spacing
            rowHeight = max(rowHeight, size.height)
            widest = max(widest, x - spacing)
        }
        return (CGSize(width: widest, height: y + rowHeight), origins)
    }
}
