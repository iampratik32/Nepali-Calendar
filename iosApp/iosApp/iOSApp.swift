import SwiftUI
import Shared

@main
struct iOSApp: App {

    init() {
        startKoin()
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                // Widget tap: back to the month view at today.
                .onOpenURL { _ in DataUpdateBus.shared.publish(update: .showToday) }
        }
    }
}
