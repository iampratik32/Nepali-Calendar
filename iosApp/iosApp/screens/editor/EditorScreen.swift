import SwiftUI
import Shared

struct EditorScreen: View {
    @Environment(\.theme) private var theme
    @StateObject private var viewModel: ObservableViewModel<EditorViewModel>
    @State private var state: EditorState?
    @State private var title = ""
    @State private var datePicker: DateTarget?
    @State private var confirmDelete = false
    private let isNew: Bool
    private let onNavigateBack: () -> Void

    /// Which end of the event the date sheet is editing.
    private enum DateTarget: Identifiable {
        case start, end
        var id: Self { self }
    }

    init(epochDay: Int32, eventId: String?, onNavigateBack: @escaping () -> Void) {
        _viewModel = StateObject(
            wrappedValue: ObservableViewModel(EditorViewModel(epochDay: epochDay, eventId: eventId))
        )
        self.isNew = eventId == nil
        self.onNavigateBack = onNavigateBack
    }

    private var model: EditorViewModel { viewModel.current }

    var body: some View {
        ScrollView {
            if let state, state.isReady {
                VStack(alignment: .leading, spacing: 12) {
                    titleCard
                    timeCard(state)
                    calendarCard(state)
                    reminderAndRepeatCard(state)
                    if let error = state.error {
                        Text(error).font(.patroBody).foregroundStyle(theme.accent)
                    }
                    if !state.isNew {
                        Pill(text: Strings.shared.DELETE) { confirmDelete = true }
                            .disabled(state.isBusy)
                            .padding(.top, 4)
                    }
                }
                .padding(16)
            }
        }
        .scrollDismissesKeyboard(.interactively)
        .background(theme.bg)
        .navigationTitle(isNew ? Strings.shared.NEW_EVENT : Strings.shared.EDIT_EVENT)
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            ToolbarItem(placement: .confirmationAction) {
                Button(state?.isBusy == true ? Strings.shared.SAVING : Strings.shared.SAVE) { model.save() }
                    .disabled(state?.isReady != true || state?.isBusy == true)
            }
        }
        .sheet(item: $datePicker) { target in
            if let state {
                ThemedContent {
                    DatePickSheet(viewModel: model, initial: (target == .start ? state.start : state.end).epochDay) {
                        model.setDate(isStart: target == .start, epochDay: $0)
                    }
                }
            }
        }
        .alert(Strings.shared.DELETE_TITLE, isPresented: $confirmDelete) {
            Button(Strings.shared.DELETE, role: .destructive) { model.delete() }
            Button(Strings.shared.CANCEL, role: .cancel) {}
        } message: {
            Text(state?.isSeries == true ? Strings.shared.DELETE_SERIES : Strings.shared.DELETE_ONE)
        }
        .onAppear(perform: collect)
    }

    private func collect() {
        guard state == nil else { return }
        model.collectStateFromSwift(flow: model.state) { new in
            // The field keeps its own text; only take the event's title when it first loads.
            if state?.isReady != true, new.isReady { title = new.title }
            let justFinished = new.isFinished && state?.isFinished != true
            state = new
            if justFinished { onNavigateBack() }
        }
    }

    private var titleCard: some View {
        PatroCard {
            SectionLabel(Strings.shared.TITLE).padding(.bottom, 8)
            TextField(
                Strings.shared.EVENT_NAME,
                text: $title,
                prompt: Text(Strings.shared.EVENT_NAME).foregroundStyle(theme.dim)
            )
            .font(.patroTitle)
            .foregroundStyle(theme.fg)
            .onChange(of: title) { _, new in
                if new != state?.title { model.setTitle(title: new) }
            }
        }
    }

    private func timeCard(_ state: EditorState) -> some View {
        PatroCard {
            Toggle(Strings.shared.ALL_DAY, isOn: Binding(
                get: { state.allDay },
                set: { model.setAllDay(allDay: $0) }
            ))
            .font(.patroBody)
            .foregroundStyle(theme.fg)
            .padding(.bottom, 12)
            dateRow(Strings.shared.STARTS, state.start, .start, allDay: state.allDay).padding(.bottom, 12)
            dateRow(Strings.shared.ENDS, state.end, .end, allDay: state.allDay)
        }
    }

    private func dateRow(_ label: String, _ at: DateTimeUi, _ target: DateTarget, allDay: Bool) -> some View {
        HStack(spacing: 8) {
            Text(label).font(.patroSmall).foregroundStyle(theme.dim).frame(width: 48, alignment: .leading)
            Button { datePicker = target } label: {
                VStack(alignment: .leading, spacing: 2) {
                    if !at.bsText.isEmpty { Text(at.bsText).font(.patroBody).foregroundStyle(theme.fg) }
                    Text(at.adText).font(.patroSmall).foregroundStyle(theme.dim)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 12)
                .padding(.vertical, 8)
                .background(theme.faint, in: RoundedRectangle(cornerRadius: 12))
            }
            .buttonStyle(.plain)
            if !allDay {
                DatePicker(label, selection: time(at, target), displayedComponents: .hourAndMinute)
                    .labelsHidden()
            }
        }
    }

    /// The picker only edits the time of day, so any fixed date will do.
    private func time(_ at: DateTimeUi, _ target: DateTarget) -> Binding<Date> {
        let calendar = Calendar.current
        let day = calendar.startOfDay(for: Date(timeIntervalSince1970: 0))
        return Binding(
            get: { calendar.date(bySettingHour: Int(at.hour), minute: Int(at.minute), second: 0, of: day) ?? day },
            set: {
                let parts = calendar.dateComponents([.hour, .minute], from: $0)
                model.setTime(isStart: target == .start, hour: Int32(parts.hour ?? 0), minute: Int32(parts.minute ?? 0))
            }
        )
    }

    private func calendarCard(_ state: EditorState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.CALENDAR).padding(.bottom, 8)
            Menu {
                ForEach(state.calendars, id: \.id) { calendar in
                    Button("\(calendar.name)  ·  \(calendar.account)") { model.setCalendar(id: calendar.id) }
                }
            } label: {
                HStack(spacing: 10) {
                    if let calendar = state.calendar { Dot(color: Color(argb: calendar.color), size: 10) }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(state.calendar?.name ?? Strings.shared.NO_WRITABLE_CALENDAR)
                            .font(.patroBody)
                            .foregroundStyle(theme.fg)
                        if let calendar = state.calendar, calendar.account != calendar.name {
                            Text(calendar.account).font(.patroSmall).foregroundStyle(theme.dim)
                        }
                    }
                    Spacer()
                    Image(systemName: "chevron.up.chevron.down").font(.patroSmall).foregroundStyle(theme.dim)
                }
                .contentShape(Rectangle())
            }
            .disabled(state.calendars.isEmpty)
        }
    }

    private func reminderAndRepeatCard(_ state: EditorState) -> some View {
        PatroCard {
            SectionLabel(Strings.shared.REMINDER).padding(.bottom, 10)
            FlowLayout {
                ForEach(state.reminders, id: \.label) { option in
                    Pill(text: option.label, selected: option.selected) { model.setReminder(minutes: option.minutes) }
                }
            }
            SectionLabel(Strings.shared.REPEAT).padding(.top, 20).padding(.bottom, 10)
            FlowLayout {
                ForEach(state.repeats, id: \.index) { option in
                    Pill(text: option.label, selected: option.selected) { model.setRepeat(index: option.index) }
                }
            }
            if state.isSeries {
                Text(Strings.shared.REPEAT_NOTE).font(.patroSmall).foregroundStyle(theme.dim).padding(.top, 10)
            }
        }
    }
}

/// The home screen's month grid as a date picker.
private struct DatePickSheet: View {
    @Environment(\.theme) private var theme
    @Environment(\.dismiss) private var dismiss
    let viewModel: EditorViewModel
    let onPick: (Int32) -> Void
    @State private var page: Int32
    @State private var selected: Int32

    init(viewModel: EditorViewModel, initial: Int32, onPick: @escaping (Int32) -> Void) {
        self.viewModel = viewModel
        self.onPick = onPick
        _page = State(initialValue: viewModel.pickerPageOf(epochDay: initial))
        _selected = State(initialValue: initial)
    }

    var body: some View {
        let month = viewModel.pickerMonth(page: page)
        let label = viewModel.describe(epochDay: selected)
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 6) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(month.title).font(.patroTitle).foregroundStyle(theme.fg)
                        Text(month.subtitle).font(.patroSmall).foregroundStyle(theme.dim)
                    }
                    Spacer()
                    RoundButton(systemImage: "chevron.left", label: Strings.shared.PREVIOUS_MONTH) {
                        if page > 0 { page -= 1 }
                    }
                    RoundButton(systemImage: "chevron.right", label: Strings.shared.NEXT_MONTH) {
                        if page < viewModel.pickerPageCount - 1 { page += 1 }
                    }
                }
                MonthGrid(month: month, selected: selected, compact: true) { selected = $0 }
                    .frame(maxWidth: 480)
                    .frame(maxWidth: .infinity)
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        if !label.bsText.isEmpty { Text(label.bsText).font(.patroBody).foregroundStyle(theme.fg) }
                        Text(label.adText).font(.patroSmall).foregroundStyle(theme.dim)
                    }
                    Spacer()
                    Pill(text: Strings.shared.CANCEL) { dismiss() }
                    Pill(text: Strings.shared.OK, accent: true) {
                        onPick(selected)
                        dismiss()
                    }
                }
            }
            .padding(24)
        }
        .background(theme.card)
        .presentationDetents([.fraction(0.7), .large])
    }
}
