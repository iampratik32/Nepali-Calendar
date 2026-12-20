package sql

import app.cash.sqldelight.driver.native.NativeSqliteDriver
import app.patro.data.utils.err
import co.touchlab.sqliter.DatabaseConfiguration
import platform.Foundation.NSFileManager

/** Shared by the app and the widget extension, which run as separate processes. */
const val APP_GROUP = "group.com.axiluxtech.patro"

actual fun provideDatabase(): AppDatabase {
    // Null when the build isn't signed with the app group; the app then keeps its own private copy.
    val groupDir = NSFileManager.defaultManager.containerURLForSecurityApplicationGroupIdentifier(APP_GROUP)?.path
    if (groupDir == null) err("App group $APP_GROUP is unavailable; widgets won't see settings or synced data")
    val driver = NativeSqliteDriver(
        schema = AppDatabase.Schema,
        name = DB_NAME,
        onConfiguration = { config ->
            if (groupDir == null) config
            else config.copy(extendedConfig = DatabaseConfiguration.Extended(basePath = groupDir))
        },
    )
    return AppDatabase(driver)
}
