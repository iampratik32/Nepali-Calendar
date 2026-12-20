package app.patro.data.remote

import app.patro.features.events.di.EventsInject
import app.patro.features.events.repositories.provideEventDevice
import app.patro.features.holidays.di.HolidaysInject
import app.patro.features.holidays.domain.useCase.HolidayStore
import app.patro.features.settings.di.SettingsInject
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import sql.provideDatabase

private val apiModule: Module = module {
    single { provideKtorClient() }
}

private val databaseModule: Module = module {
    single { provideDatabase() }
}

private val deviceModule: Module = module {
    single { provideEventDevice() }
}

/** In-memory data every screen and widget shares. Loaded once here so reloading a feature can't reset it. */
private val storeModule: Module = module {
    single { HolidayStore() }
}

/** Called once per process: by each app at launch, and by the iOS widget extension. */
fun startBaseKoin() {
    val koin = startKoin {
        modules(databaseModule)
        modules(apiModule)
        modules(deviceModule)
        modules(storeModule)
    }.koin
    // Widgets need these without any screen having been opened.
    SettingsInject()
    EventsInject()
    HolidaysInject()
    koin.get<HolidayStore>().ensureLoaded()
}
