package app.patro.data.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch

enum class DataUpdate {
    /** Holiday or month-length data was reloaded. */
    HOLIDAYS,

    /** Calendar events, the calendar selection or the calendar permission changed. */
    EVENTS,

    /** Theme or the BS/AD order changed. */
    SETTINGS,

    /** A widget was tapped: go back to the month view at today. */
    SHOW_TODAY,
}

fun interface Closeable {
    fun close()
}

/** Fire-and-forget broadcast that keeps screens and widgets, which each hold their own copy of the data, in step. */
object DataUpdateBus {
    private val _updates = MutableSharedFlow<DataUpdate>(extraBufferCapacity = 16)
    val updates: SharedFlow<DataUpdate> = _updates

    fun publish(update: DataUpdate) {
        _updates.tryEmit(update)
    }

    /** For Swift, which can't collect a flow directly. */
    fun watch(onUpdate: (DataUpdate) -> Unit): Closeable {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        scope.launch { updates.collect { onUpdate(it) } }
        return Closeable { scope.cancel() }
    }
}
