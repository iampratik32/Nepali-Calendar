package sql

import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import app.patro.AppContext

actual fun provideDatabase(): AppDatabase {
    val driver = AndroidSqliteDriver(
        schema = AppDatabase.Schema,
        context = AppContext.get(),
        name = DB_NAME,
    )
    return AppDatabase(driver)
}
