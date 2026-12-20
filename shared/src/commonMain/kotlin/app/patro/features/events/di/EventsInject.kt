package app.patro.features.events.di

import app.patro.features.events.domain.useCase.EventDeviceUseCase
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

class EventsInject {
    init {
        loadKoinModules(module {
            factory { EventDeviceUseCase() }
        })
    }
}
