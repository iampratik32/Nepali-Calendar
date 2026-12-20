package app.patro

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import app.patro.data.utils.DataUpdate
import app.patro.data.utils.DataUpdateBus
import app.patro.features.calendar.viewModel.CalendarViewModel
import app.patro.navigation.NavScreenName
import app.patro.navigation.navGraph
import app.patro.utils.rememberViewModel
import app.patro.wrappers.AppTheme
import app.patro.wrappers.LocalColors

private val CALENDAR_PERMISSIONS = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

@Composable
fun App() {
    val viewModel = rememberViewModel { CalendarViewModel() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        DataUpdateBus.publish(DataUpdate.EVENTS)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }
    LaunchedEffect(state.jumpToToday) {
        if (state.jumpToToday > 0) navController.popBackStack(NavScreenName.MONTH_SCREEN, inclusive = false)
    }

    AppTheme(state.theme) {
        Box(Modifier.fillMaxSize().background(LocalColors.current.bg)) {
            NavHost(navController, startDestination = NavScreenName.MONTH_SCREEN) {
                navGraph(
                    navController = navController,
                    calendarViewModel = viewModel,
                    onRequestCalendar = { permission.launch(CALENDAR_PERMISSIONS) },
                )
            }
        }
    }
}
