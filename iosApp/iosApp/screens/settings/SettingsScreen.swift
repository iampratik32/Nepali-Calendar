import SwiftUI
import Shared

struct SettingsScreen: View {
    @Environment(\.theme) private var theme
    @StateObject private var viewModel = ObservableViewModel(SettingsViewModel())
    @State private var state: SettingsState?
    @State private var showLicences = false

    private var model: SettingsViewModel { viewModel.current }

    var body: some View {
        ScrollView {
            if let state {
                VStack(spacing: 12) {
                    holidaysCard(state)
                    calendarsCard(state)
                    displayCard(state)
                    aboutCard(state)
                }
                .padding(16)
            }
        }
        .background(theme.bg)
        .navigationTitle(Strings.shared.SETTINGS)
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            guard state == nil else { return }
            model.collectStateFromSwift(flow: model.state) { state = $0 }
        }
    }

    /// Where holidays come from.
    private func holidaysCard(_ state: SettingsState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.HOLIDAYS).padding(.bottom, 10)
            bodyText(state.deviceHolidays)
            smallText(state.deviceHolidaysHint).padding(.bottom, 10)
            bodyText(state.builtInHolidays)
            smallText(Strings.shared.BUILT_IN_NOTE).padding(.bottom, 10)
            smallText(state.lastSync)
            if let message = state.syncMessage {
                smallText(message, color: state.syncFailed ? theme.accent : theme.fg).padding(.top, 6)
            }
            Pill(text: state.isSyncing ? Strings.shared.SYNCING : Strings.shared.SYNC_NOW, accent: true) {
                model.syncNow()
            }
            .disabled(state.isSyncing)
            .padding(.top, 12)
        }
    }

    private func calendarsCard(_ state: SettingsState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.CALENDARS).padding(.bottom, 10)
            if !state.canReadCalendar {
                smallText(
                    "Patro reads and writes the calendars on this iPhone. To use Google Calendar, add your Google " +
                        "account in Settings → Apps → Calendar → Calendar Accounts."
                )
                .padding(.bottom, 12)
                Pill(text: Strings.shared.ALLOW_CALENDAR, action: CalendarAccess.request)
            } else if state.accounts.isEmpty {
                smallText("No calendars found. Add an account in Settings → Apps → Calendar → Calendar Accounts.")
            } else {
                smallText(Strings.shared.CALENDARS_HINT)
                ForEach(state.accounts, id: \.name) { account in
                    smallText(account.name).padding(.top, 12)
                    ForEach(account.calendars, id: \.id) { calendarRow($0) }
                }
            }
        }
    }

    private func calendarRow(_ calendar: CalendarChoice) -> some View {
        HStack {
            Button { model.toggleCalendar(id: calendar.id) } label: {
                HStack(spacing: 10) {
                    let isOn = calendar.isShown && !calendar.isHoliday
                    Image(systemName: isOn ? "checkmark.square.fill" : "square")
                        .font(.title3)
                        .foregroundStyle(isOn ? Color(argb: calendar.color) : theme.dim)
                        .opacity(calendar.isHoliday ? 0.4 : 1)
                    VStack(alignment: .leading, spacing: 2) {
                        bodyText(calendar.name)
                        if calendar.isHoliday { smallText(Strings.shared.SHOWN_AS_HOLIDAYS, color: theme.accent) }
                    }
                    Spacer(minLength: 0)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(calendar.isHoliday)
            .accessibilityAddTraits(calendar.isShown && !calendar.isHoliday ? .isSelected : [])
            Pill(text: Strings.shared.HOLIDAYS, selected: calendar.isHoliday) {
                model.toggleHolidayCalendar(id: calendar.id)
            }
        }
        .padding(.top, 8)
    }

    private func displayCard(_ state: SettingsState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.DISPLAY).padding(.bottom, 6)
            Toggle(isOn: Binding(get: { state.adFirst }, set: { model.setAdFirst(adFirst: $0) })) {
                VStack(alignment: .leading, spacing: 2) {
                    bodyText(Strings.shared.AD_FIRST)
                    smallText(Strings.shared.AD_FIRST_HINT)
                }
            }
            bodyText(Strings.shared.THEME).padding(.top, 16).padding(.bottom, 8)
            HStack(spacing: 8) {
                ForEach(ThemeMode.entries, id: \.self) { mode in
                    Pill(text: mode.label, selected: state.theme == mode) { model.setTheme(theme: mode) }
                }
            }
        }
    }

    private func aboutCard(_ state: SettingsState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.ABOUT).padding(.bottom, 8)
            let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""
            bodyText("\(Strings.shared.APP_NAME) \(version)")
            smallText(state.about).padding(.bottom, 8)
            Button { showLicences.toggle() } label: {
                smallText(showLicences ? Strings.shared.HIDE_LICENCES : Strings.shared.SHOW_LICENCES, color: theme.fg)
            }
            if showLicences {
                smallText(Licences.shared.TEXT).padding(.top, 8)
            }
        }
    }

    private func bodyText(_ text: String) -> some View {
        Text(text).font(.patroBody).foregroundStyle(theme.fg).multilineTextAlignment(.leading)
    }

    private func smallText(_ text: String, color: Color? = nil) -> some View {
        Text(text).font(.patroSmall).foregroundStyle(color ?? theme.dim).multilineTextAlignment(.leading)
    }
}
