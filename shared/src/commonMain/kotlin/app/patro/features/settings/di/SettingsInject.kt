package app.patro.features.settings.di

import app.patro.features.settings.domain.interfaces.SettingsDatabaseInterface
import app.patro.features.settings.domain.useCase.SettingsDatabaseUseCase
import app.patro.features.settings.repositories.SettingsDatabaseImplementation
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

class SettingsInject {
    init {
        loadKoinModules(module {
            factory { SettingsDatabaseUseCase() }
            factory<SettingsDatabaseInterface> { SettingsDatabaseImplementation(inject()) }
        })
    }
}
