import SwiftUI
import Shared

struct DaySheet: View {
    @Environment(\.theme) private var theme
    @StateObject private var viewModel: ObservableViewModel<DayViewModel>
    @State private var state: DayState?
    let onAddEvent: () -> Void
    let onOpenEvent: (String) -> Void

    init(epochDay: Int32, onAddEvent: @escaping () -> Void, onOpenEvent: @escaping (String) -> Void) {
        _viewModel = StateObject(wrappedValue: ObservableViewModel(DayViewModel(epochDay: epochDay)))
        self.onAddEvent = onAddEvent
        self.onOpenEvent = onOpenEvent
    }

    var body: some View {
        ScrollView {
            if let state {
                VStack(alignment: .leading, spacing: 0) {
                    header(state)
                    if !state.holidays.isEmpty { holidays(state.holidays) }
                    events(state)
                }
                .padding(.horizontal, 24)
                .padding(.vertical, 28)
            }
        }
        .background(theme.card)
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
        .onAppear {
            guard state == nil else { return }
            viewModel.current.collectStateFromSwift(flow: viewModel.current.state) { state = $0 }
        }
    }

    private func header(_ state: DayState) -> some View {
        HStack(spacing: 16) {
            DayNumber(state: state)
            VStack(alignment: .leading, spacing: 2) {
                Text(state.title).font(.patroTitle).foregroundStyle(theme.fg)
                Text(state.subtitle).font(.patroSmall).foregroundStyle(theme.dim)
            }
        }
    }

    private func holidays(_ rows: [HolidayRow]) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(Strings.shared.HOLIDAY)
            ForEach(Array(rows.enumerated()), id: \.offset) { _, holiday in
                HStack(spacing: 10) {
                    Dot(color: holiday.isDayOff ? theme.accent : theme.dim, size: 8)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(holiday.title)
                            .font(.patroBody)
                            .foregroundStyle(holiday.isDayOff ? theme.accent : theme.fg)
                        Text(holiday.subtitle).font(.patroSmall).foregroundStyle(theme.dim)
                    }
                }
            }
        }
        .padding(.top, 20)
    }

    @ViewBuilder
    private func events(_ state: DayState) -> some View {
        HStack {
            SectionLabel(Strings.shared.EVENTS)
            Spacer()
            if state.canReadCalendar {
                Pill(text: Strings.shared.ADD_EVENT, action: onAddEvent)
            }
        }
        .padding(.top, 20)
        .padding(.bottom, 4)
        if !state.canReadCalendar {
            Pill(text: Strings.shared.ALLOW_CALENDAR, action: CalendarAccess.request).padding(.top, 8)
        } else if state.events.isEmpty {
            Text(Strings.shared.NO_EVENTS).font(.patroBody).foregroundStyle(theme.dim).padding(.vertical, 8)
        } else {
            ForEach(Array(state.events.enumerated()), id: \.offset) { _, event in
                Button { onOpenEvent(event.eventId) } label: {
                    HStack(spacing: 12) {
                        Dot(color: Color(argb: event.color), size: 8)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(event.title).font(.patroBody).foregroundStyle(theme.fg).lineLimit(2)
                            Text(event.time).font(.patroSmall).foregroundStyle(theme.dim)
                        }
                        Spacer(minLength: 0)
                    }
                    .padding(.vertical, 10)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
            }
        }
    }
}

private struct DayNumber: View {
    @Environment(\.theme) private var theme
    @ScaledMetric(relativeTo: .largeTitle) private var size: CGFloat = 52
    let state: DayState

    var body: some View {
        let color = state.isDayOff ? theme.accent : theme.fg
        Group {
            if FeatureFlags.shared.DOT_MATRIX_DIGITS {
                DotText(text: state.day, dot: 6, color: color)
            } else {
                Text(state.day).font(.system(size: size, weight: .medium)).foregroundStyle(color)
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(state.description_)
    }
}
