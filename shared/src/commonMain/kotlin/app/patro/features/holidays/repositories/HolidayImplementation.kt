package app.patro.features.holidays.repositories

import app.patro.features.holidays.domain.interfaces.HolidayRemoteInterface
import org.koin.core.component.KoinComponent

class HolidayImplementation(private val apiService: Lazy<HolidayApiService>) : HolidayRemoteInterface, KoinComponent {
    override suspend fun fetchIndex(): String = apiService.value.fetchIndex()
    override suspend fun fetchCalendar(): String = apiService.value.fetchCalendar()
    override suspend fun fetchHolidays(year: Int): String = apiService.value.fetchHolidays(year)
}
