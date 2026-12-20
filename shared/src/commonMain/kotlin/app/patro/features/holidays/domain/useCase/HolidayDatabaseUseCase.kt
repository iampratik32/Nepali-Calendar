package app.patro.features.holidays.domain.useCase

import app.patro.features.holidays.domain.interfaces.HolidayDatabaseInterface
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class HolidayDatabaseUseCase : HolidayDatabaseInterface, KoinComponent {
    private val repository: HolidayDatabaseInterface by inject()

    override fun getCalendar(): String? = repository.getCalendar()
    override fun saveCalendar(text: String) = repository.saveCalendar(text)
    override fun getHolidays(): Map<Int, String> = repository.getHolidays()
    override fun saveHolidays(year: Int, text: String) = repository.saveHolidays(year, text)
}
