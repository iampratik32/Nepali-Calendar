package app.patro.features.holidays.di

import app.patro.features.holidays.domain.interfaces.HolidayDatabaseInterface
import app.patro.features.holidays.domain.interfaces.HolidayRemoteInterface
import app.patro.features.holidays.domain.useCase.HolidayDatabaseUseCase
import app.patro.features.holidays.domain.useCase.HolidayRemoteUseCase
import app.patro.features.holidays.domain.useCase.SyncUseCase
import app.patro.features.holidays.repositories.HolidayApiService
import app.patro.features.holidays.repositories.HolidayDatabaseImplementation
import app.patro.features.holidays.repositories.HolidayImplementation
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

class HolidaysInject {
    init {
        loadKoinModules(module {
            factory { HolidayApiService(get()) }
            factory { HolidayRemoteUseCase() }
            factory { HolidayDatabaseUseCase() }
            factory { SyncUseCase() }
            factory<HolidayRemoteInterface> { HolidayImplementation(inject()) }
            factory<HolidayDatabaseInterface> { HolidayDatabaseImplementation(inject()) }
        })
    }
}
