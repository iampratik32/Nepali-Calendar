package app.patro.interfaces

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import org.koin.core.component.KoinComponent

interface ViewModelInterface<T> : CoroutineScope, KoinComponent {

    val state: StateFlow<T>

    fun collectStateFromSwift(flow: Flow<T>, onStateCollected: (T) -> Unit)
    fun cancelJob()
}
