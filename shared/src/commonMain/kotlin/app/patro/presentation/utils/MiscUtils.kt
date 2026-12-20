package app.patro.presentation.utils

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

const val emptyString: String = ""

fun <T> CoroutineScope.collectNativelyForSwift(flow: Flow<T>, onStateCollected: (T) -> Unit) {
    launch {
        flow.collect { onStateCollected(it) }
    }
}
