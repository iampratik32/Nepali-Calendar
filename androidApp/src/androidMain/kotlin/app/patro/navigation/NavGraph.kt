package app.patro.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import app.patro.features.calendar.viewModel.CalendarViewModel
import app.patro.screens.editor.EditorScreen
import app.patro.screens.month.MonthScreen
import app.patro.screens.settings.SettingsScreen

fun NavGraphBuilder.navGraph(
    navController: NavHostController,
    calendarViewModel: CalendarViewModel,
    onRequestCalendar: () -> Unit,
) {
    composable(NavScreenName.MONTH_SCREEN) {
        MonthScreen(
            viewModel = calendarViewModel,
            onNavigateToSettings = { navController.navigate(NavScreenName.SETTINGS_SCREEN) { launchSingleTop = true } },
            onNavigateToEditor = { epochDay, eventId -> navController.navigate(NavScreenName.editor(epochDay, eventId)) },
            onRequestCalendar = onRequestCalendar,
        )
    }

    composable(NavScreenName.SETTINGS_SCREEN) {
        SettingsScreen(
            onNavigateBack = { navController.popBackStack(NavScreenName.MONTH_SCREEN, inclusive = false) },
            onRequestCalendar = onRequestCalendar,
        )
    }

    composable(
        NavScreenName.EDITOR_SCREEN,
        arguments = listOf(
            navArgument(NavScreenName.ARG_DATE) { type = NavType.IntType },
            navArgument(NavScreenName.ARG_EVENT) { type = NavType.StringType; nullable = true },
        ),
    ) { entry ->
        EditorScreen(
            epochDay = entry.arguments?.getInt(NavScreenName.ARG_DATE) ?: 0,
            eventId = entry.arguments?.getString(NavScreenName.ARG_EVENT),
            onNavigateBack = { navController.popBackStack(NavScreenName.MONTH_SCREEN, inclusive = false) },
        )
    }
}
