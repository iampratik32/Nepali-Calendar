import SwiftUI
import Shared

struct MonthScreen: View {
    @Environment(\.theme) private var theme
    let viewModel: CalendarViewModel
    let state: CalendarState
    let onNavigate: (NavScreenName) -> Void

    @State private var page: Int32?
    @State private var sheet: SheetDay?
    /// Opened once the day sheet has closed.
    @State private var pendingRoute: NavScreenName?

    private struct SheetDay: Identifiable {
        let id: Int32
    }

    var body: some View {
        VStack(spacing: 0) {
            if let today = state.today {
                TodayHeader(today: today, canReadCalendar: state.canReadCalendar) {
                    show(state.todayPage)
                    sheet = SheetDay(id: state.todayEpochDay)
                }
            }
            pager
        }
        .padding(.horizontal, 12)
        .background(theme.bg)
        // Don't hide the navigation bar here. With the pager below, iOS 26 then draws this screen
        // black after coming back from another one.
        .navigationTitle(Strings.shared.APP_NAME)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .topBarLeading) {
                Button(state.adFirst ? Strings.shared.BS : Strings.shared.AD) { viewModel.toggleAdFirst() }
            }
            ToolbarItem(placement: .topBarTrailing) {
                Button(Strings.shared.SETTINGS) { onNavigate(.settings) }
            }
        }
        .tint(theme.fg)
        .sheet(item: $sheet, onDismiss: openPendingRoute) { day in
            ThemedContent {
                DaySheet(
                    epochDay: day.id,
                    onAddEvent: { open(.editor(epochDay: day.id, eventId: nil)) },
                    onOpenEvent: { open(.editor(epochDay: day.id, eventId: $0)) }
                )
            }
        }
        .onChange(of: state.jumpToToday) {
            pendingRoute = nil
            sheet = nil
            page = state.todayPage
        }
    }

    private var pager: some View {
        ScrollView(.horizontal) {
            LazyHStack(spacing: 0) {
                ForEach(0..<state.pageCount, id: \.self) { index in
                    MonthPageView(
                        // Reading `state.revision` here is what redraws the page when data changes.
                        month: month(index, revision: state.revision),
                        onPrevious: { show(index - 1) },
                        onNext: { show(index + 1) },
                        onTap: { sheet = SheetDay(id: $0) }
                    )
                    .containerRelativeFrame(.horizontal)
                    .onAppear { viewModel.loadEvents(page: index) }
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $page)
        .scrollIndicators(.hidden)
        // Page numbers mean different months after switching BS/AD, so start a new pager at today.
        .id(state.adFirst)
        .onAppear { if page == nil { page = state.todayPage } }
        .onChange(of: state.adFirst) { page = state.todayPage }
    }

    private func month(_ index: Int32, revision: Int32) -> MonthUi {
        viewModel.month(page: index)
    }

    private func show(_ target: Int32) {
        guard (0..<state.pageCount).contains(target) else { return }
        withAnimation { page = target }
    }

    private func open(_ route: NavScreenName) {
        pendingRoute = route
        sheet = nil
    }

    private func openPendingRoute() {
        guard let route = pendingRoute else { return }
        pendingRoute = nil
        onNavigate(route)
    }
}

/// Today in both calendars, plus the next holiday. Tapping it opens today's day sheet.
private struct TodayHeader: View {
    @Environment(\.theme) private var theme
    let today: TodayUi
    let canReadCalendar: Bool
    let onTap: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            Button(action: onTap) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(today.bsText)
                        .font(.patroTitle)
                        .foregroundStyle(today.isDayOff ? theme.accent : theme.fg)
                    Text(today.adText).font(.patroBody).foregroundStyle(theme.fg)
                    ForEach(today.holidays, id: \.self) {
                        Text($0).font(.patroSmall).foregroundStyle(theme.accent)
                    }
                    if let next = today.next {
                        Text(next).font(.patroSmall).foregroundStyle(theme.dim)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 18)
                .padding(.vertical, 14)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if !canReadCalendar {
                VStack(alignment: .leading, spacing: 8) {
                    Text(Strings.shared.ALLOW_CALENDAR_HINT).font(.patroSmall).foregroundStyle(theme.dim)
                    Pill(text: Strings.shared.ALLOW_CALENDAR, action: CalendarAccess.request)
                }
                .padding(.horizontal, 18)
                .padding(.bottom, 14)
            }
        }
        .background(theme.card, in: RoundedRectangle(cornerRadius: 24))
        .padding(.top, 8)
    }
}

private struct MonthPageView: View {
    @Environment(\.theme) private var theme
    let month: MonthUi
    let onPrevious: () -> Void
    let onNext: () -> Void
    let onTap: (Int32) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 8) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(month.title).font(.patroHeadline).foregroundStyle(theme.fg)
                        Text(month.subtitle).font(.patroSmall).foregroundStyle(theme.dim)
                    }
                    Spacer()
                    RoundButton(systemImage: "chevron.left", label: Strings.shared.PREVIOUS_MONTH, action: onPrevious)
                    RoundButton(systemImage: "chevron.right", label: Strings.shared.NEXT_MONTH, action: onNext)
                }
                .padding(.vertical, 16)
                MonthGrid(month: month, onTap: onTap)
                    // Keeps the grid from growing taller than the screen on iPad and in landscape.
                    .frame(maxWidth: 560)
                    .frame(maxWidth: .infinity)
                ForEach(Array(month.holidays.enumerated()), id: \.offset) { _, holiday in
                    HStack(spacing: 10) {
                        Dot(color: holiday.isDayOff ? theme.accent : theme.dim)
                        Text(holiday.text).font(.patroSmall).foregroundStyle(theme.fg)
                    }
                    .padding(.top, 10)
                }
            }
            .padding(.horizontal, 4)
            .padding(.bottom, 16)
        }
        .scrollIndicators(.hidden)
    }
}
