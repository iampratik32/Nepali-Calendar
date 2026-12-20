enum NavScreenName: Hashable {
    case settings
    /// New event on `epochDay`, or edit `eventId` when it's given.
    case editor(epochDay: Int32, eventId: String?)
}
