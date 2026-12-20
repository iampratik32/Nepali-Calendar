package app.patro.features.settings.domain.useCase

import app.patro.features.settings.domain.entities.AppSettings
import app.patro.features.settings.domain.interfaces.SettingsDatabaseInterface
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class SettingsDatabaseUseCase : SettingsDatabaseInterface, KoinComponent {
    private val repository: SettingsDatabaseInterface by inject()

    override fun getSettings(): AppSettings = repository.getSettings()

    override fun updateSettings(change: (AppSettings) -> AppSettings) = repository.updateSettings(change)
}
