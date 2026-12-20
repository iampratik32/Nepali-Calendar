package app.patro.features.holidays.repositories

import app.patro.data.remote.ApiService
import app.patro.features.holidays.domain.interfaces.HolidayRemoteInterface
import io.ktor.client.HttpClient

class HolidayApiService(client: HttpClient) : ApiService(client), HolidayRemoteInterface {
    override suspend fun fetchIndex(): String = getText("index.json")
    override suspend fun fetchCalendar(): String = getText("calendar.json")
    override suspend fun fetchHolidays(year: Int): String = getText("holidays/$year.json")
}
