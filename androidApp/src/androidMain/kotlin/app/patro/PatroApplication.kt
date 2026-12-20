package app.patro

import android.app.Application
import android.content.pm.ApplicationInfo
import app.patro.data.remote.startBaseKoin
import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.data.utils.LogConfig
import app.patro.widgets.Widgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class PatroApplication : Application() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onCreate() {
        super.onCreate()
        LogConfig.enabled = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        startBaseKoin()
        scope.launch {
            DataUpdateBus.updates.collect {
                if (it == DataUpdate.EVENTS || it == DataUpdate.HOLIDAYS) Widgets.updateAllAsync(this@PatroApplication)
            }
        }
    }
}
