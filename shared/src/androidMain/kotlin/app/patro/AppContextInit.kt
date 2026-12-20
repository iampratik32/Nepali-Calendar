package app.patro

import android.annotation.SuppressLint
import android.content.Context
import androidx.startup.Initializer

/** Hands the application context to the shared module before anything else runs. */
class AppContextInit : Initializer<Context> {
    override fun create(context: Context): Context {
        AppContext.setUp(context.applicationContext)
        return AppContext.get()
    }

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}

@SuppressLint("StaticFieldLeak") // Only ever holds the application context.
internal object AppContext {
    private var application: Context? = null

    fun setUp(context: Context) {
        application = context.applicationContext
    }

    fun get(): Context = application ?: error("Application context isn't initialized")
}
