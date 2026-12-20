package app.patro.features.calendar.di

import app.patro.features.calendar.domain.useCase.MonthUseCase
import org.koin.core.context.loadKoinModules
import org.koin.dsl.module

class CalendarInject {
    init {
        loadKoinModules(module {
            factory { MonthUseCase() }
        })
    }
}
