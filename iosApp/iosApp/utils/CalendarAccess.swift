import EventKit
import Shared
import UIKit

enum CalendarAccess {
    /// Shows iOS's prompt the first time. iOS never shows it twice, so later this opens the Settings app.
    static func request() {
        if EKEventStore.authorizationStatus(for: .event) == .notDetermined {
            CalendarPermission().request()
        } else if let url = URL(string: UIApplication.openSettingsURLString) {
            UIApplication.shared.open(url)
        }
    }
}
