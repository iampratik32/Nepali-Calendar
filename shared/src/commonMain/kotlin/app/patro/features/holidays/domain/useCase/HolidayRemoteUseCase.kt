package app.patro.features.holidays.domain.useCase

import app.patro.features.holidays.domain.interfaces.HolidayRemoteInterface
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class HolidayRemoteUseCase : HolidayRemoteInterface, KoinComponent {
    private val repository: HolidayRemoteInterface by inject()

    override suspend fun fetchIndex(): String = repository.fetchIndex()
    override suspend fun fetchCalendar(): String = repository.fetchCalendar()
    override suspend fun fetchHolidays(year: Int): String = repository.fetchHolidays(year)
}
