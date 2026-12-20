package app.patro.features.settings.domain.interfaces

import app.patro.features.settings.domain.entities.AppSettings

interface SettingsDatabaseInterface {
    fun getSettings(): AppSettings

    /** Reads, changes and writes the settings in one transaction. */
    fun updateSettings(change: (AppSettings) -> AppSettings)
}
