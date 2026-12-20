import SwiftUI
import Shared

struct NavGraph: View {
    let viewModel: CalendarViewModel
    let state: CalendarState

    @StateObject private var navigator = AppNavigator()

    var body: some View {
        NavigationStack(path: $navigator.path) {
            MonthScreen(viewModel: viewModel, state: state, onNavigate: navigator.push)
                .navigationDestination(for: NavScreenName.self) { route in
                    switch route {
                    case .settings:
                        SettingsScreen()
                    case .editor(let epochDay, let eventId):
                        EditorScreen(epochDay: epochDay, eventId: eventId, onNavigateBack: navigator.popToRoot)
                    }
                }
        }
        .onChange(of: state.jumpToToday) { navigator.popToRoot() }
    }
}
