import SwiftUI
import Shared
import WidgetKit

struct RootView: View {
    @Environment(\.scenePhase) private var scenePhase
    @StateObject private var viewModel = ObservableViewModel(CalendarViewModel())
    @State private var state: CalendarState?
    @State private var updates: Closeable?

    var body: some View {
        ThemedRootView(mode: state?.theme ?? .system) {
            if let state {
                NavGraph(viewModel: viewModel.current, state: state)
            }
        }
        .onAppear {
            guard updates == nil else { return }
            updates = DataUpdateBus.shared.watch { update in
                if update == .events || update == .holidays {
                    WidgetCenter.shared.reloadAllTimelines()
                }
            }
            viewModel.current.collectStateFromSwift(flow: viewModel.current.state) { state = $0 }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { viewModel.current.onResume() }
        }
    }
}
