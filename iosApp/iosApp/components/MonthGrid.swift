import SwiftUI
import Shared

/// Sunday-first grid. Saturdays and day-off holidays are red; festivals get a red dot,
/// dates with events a plain dot; today has a ring; `selected` (an epoch day) is filled.
struct MonthGrid: View {
    @Environment(\.theme) private var theme
    let month: MonthUi
    var selected: Int32?
    var compact = false
    let onTap: (Int32) -> Void

    var body: some View {
        let lead = Int(month.lead)
        let days = month.days
        let rows = (lead + days.count + 6) / 7
        VStack(spacing: 0) {
            HStack(spacing: 0) {
                ForEach(Array(month.weekdays.enumerated()), id: \.offset) { i, name in
                    Text(name)
                        .font(.patroLabel)
                        .foregroundStyle(i == 6 ? theme.accent : theme.dim)
                        .frame(maxWidth: .infinity)
                }
            }
            .padding(.bottom, 6)
            .accessibilityHidden(true)
            ForEach(0..<rows, id: \.self) { row in
                HStack(spacing: 0) {
                    ForEach(0..<7, id: \.self) { col in
                        let index = row * 7 + col - lead
                        Group {
                            if days.indices.contains(index) {
                                DayCell(day: days[index], isSelected: days[index].epochDay == selected, compact: compact) {
                                    onTap(days[index].epochDay)
                                }
                            } else {
                                Color.clear
                            }
                        }
                        .padding(2)
                        .aspectRatio(compact ? 1.1 : 0.82, contentMode: .fit)
                        .frame(maxWidth: .infinity)
                    }
                }
            }
        }
    }
}

private struct DayCell: View {
    @Environment(\.theme) private var theme
    let day: DayUi
    let isSelected: Bool
    let compact: Bool
    let onTap: () -> Void

    var body: some View {
        let shape = RoundedRectangle(cornerRadius: 14)
        Button(action: onTap) {
            Text(day.main)
                .font(.system(size: compact ? 16 : 21, weight: day.isToday ? .semibold : .regular))
                .foregroundStyle(mainColor)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .overlay(alignment: .topTrailing) {
                    Text(day.corner)
                        .font(.system(size: compact ? 8 : 9))
                        .foregroundStyle(isSelected ? theme.bg.opacity(0.7) : theme.dim)
                        .lineLimit(1)
                        .padding(.top, 4)
                        .padding(.trailing, 6)
                }
                .overlay(alignment: .bottom) {
                    HStack(spacing: 3) {
                        if day.isFestival { Dot(color: theme.accent, size: 4) }
                        if day.hasEvents { Dot(color: isSelected ? theme.bg : theme.fg, size: 4) }
                    }
                    .padding(.bottom, 5)
                }
                .background(isSelected ? theme.fg : .clear, in: shape)
                .overlay { if day.isToday && !isSelected { shape.strokeBorder(theme.fg, lineWidth: 1.5) } }
                .contentShape(shape)
        }
        .buttonStyle(.plain)
        .accessibilityLabel(day.description_)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private var mainColor: Color {
        if isSelected { return theme.bg }
        return day.isDayOff ? theme.accent : theme.fg
    }
}
