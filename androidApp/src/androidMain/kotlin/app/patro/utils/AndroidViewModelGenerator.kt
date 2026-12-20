package app.patro.utils

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import app.patro.interfaces.ViewModelInterface

class AndroidViewModelGenerator<T : ViewModelInterface<*>>(
    factory: () -> T
) : ViewModel() {

    val viewModel: T = factory()

    override fun onCleared() {
        super.onCleared()
        viewModel.cancelJob()
    }
}

/**
 * Keeps a shared ViewModel for as long as the current navigation destination (or the activity, outside
 * the nav graph) and cancels its work afterwards.
 *
 * [AndroidViewModelGenerator] is generic and erased at runtime, so the type's own name is the key;
 * [key] tells apart several ViewModels of one type in the same destination.
 */
@Composable
inline fun <reified T : ViewModelInterface<*>> rememberViewModel(key: String = "", noinline factory: () -> T): T {
    val generator: AndroidViewModelGenerator<T> = viewModel(
        key = T::class.java.name + key,
        factory = object : ViewModelProvider.Factory {
            override fun <U : ViewModel> create(modelClass: Class<U>): U {
                @Suppress("UNCHECKED_CAST")
                return AndroidViewModelGenerator(factory) as U
            }
        }
    )
    return generator.viewModel
}
