import Shared

/// Starts the shared module. The app and the widget extension are separate processes and each call this once.
func startKoin() {
    #if DEBUG
    LogConfig.shared.enabled = true
    #endif
    KoinModuleKt.startBaseKoin()
}
