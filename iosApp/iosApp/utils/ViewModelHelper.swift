import SwiftUI
import Shared

/// Keeps a shared ViewModel for as long as its screen exists, then cancels its work.
/// Use with `@StateObject`, which creates it only once.
final class ObservableViewModel<ViewModel: ViewModelInterface>: ObservableObject {
    let current: ViewModel

    init(_ viewModel: ViewModel) {
        self.current = viewModel
    }

    deinit {
        current.cancelJob()
    }
}
