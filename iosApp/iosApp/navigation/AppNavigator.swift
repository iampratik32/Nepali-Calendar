import SwiftUI

final class AppNavigator: ObservableObject {
    @Published var path = NavigationPath()

    func push(_ route: NavScreenName) {
        path.append(route)
    }

    func popToRoot() {
        guard !path.isEmpty else { return }
        path.removeLast(path.count)
    }
}
