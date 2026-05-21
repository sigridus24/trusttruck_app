package com.valentinesgarage.ui.main

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.valentinesgarage.ui.auth.LoginScreen
import com.valentinesgarage.ui.auth.RegisterScreen
import com.valentinesgarage.ui.checkin.CheckInScreen
import com.valentinesgarage.ui.checkout.CheckOutScreen
import com.valentinesgarage.ui.dashboard.DashboardScreen
import com.valentinesgarage.ui.reports.EmployeeReportScreen
import com.valentinesgarage.ui.reports.KmHistoryScreen
import com.valentinesgarage.ui.reports.ReportsScreen
import com.valentinesgarage.ui.service.ServiceScreen
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel

// ─── Shared transition constants ──────────────────────────────────────────────
// All durations are locked to the same values to guarantee visual consistency.
private const val TRANSITION_MS   = 350
private const val FADE_EXIT_MS    = 250
private val NAV_EASING            = FastOutSlowInEasing

// Top-level tabs crossfade instead of slide — no directional movement needed
private val topLevelRoutes = setOf(
    Screen.Dashboard.route,
    Screen.Reports.route,
    Screen.Profile.route
)

@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    truckViewModel: TruckViewModel,
    startDestination: String = Screen.Login.route,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    NavHost(
        navController    = navController,
        startDestination = startDestination,

        // ── Enter: slide in from right + fade ─────────────────────────────
        enterTransition = {
            if (targetState.destination.route in topLevelRoutes) {
                fadeIn(tween(TRANSITION_MS, easing = NAV_EASING))
            } else {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec  = tween(TRANSITION_MS, easing = NAV_EASING)
                ) + fadeIn(tween(TRANSITION_MS, easing = NAV_EASING))
            }
        },

        // ── Exit: slide out to left + fade ────────────────────────────────
        exitTransition = {
            if (targetState.destination.route in topLevelRoutes) {
                fadeOut(tween(FADE_EXIT_MS, easing = NAV_EASING))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { -it / 4 },
                    animationSpec  = tween(TRANSITION_MS, easing = NAV_EASING)
                ) + fadeOut(tween(FADE_EXIT_MS, easing = NAV_EASING))
            }
        },

        // ── Pop-Enter: slide back in from left + fade ─────────────────────
        popEnterTransition = {
            if (initialState.destination.route in topLevelRoutes) {
                fadeIn(tween(TRANSITION_MS, easing = NAV_EASING))
            } else {
                slideInHorizontally(
                    initialOffsetX = { -it / 4 },
                    animationSpec  = tween(TRANSITION_MS, easing = NAV_EASING)
                ) + fadeIn(tween(TRANSITION_MS, easing = NAV_EASING))
            }
        },

        // ── Pop-Exit: slide out to right + fade ───────────────────────────
        popExitTransition = {
            if (initialState.destination.route in topLevelRoutes) {
                fadeOut(tween(FADE_EXIT_MS, easing = NAV_EASING))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec  = tween(TRANSITION_MS, easing = NAV_EASING)
                ) + fadeOut(tween(FADE_EXIT_MS, easing = NAV_EASING))
            }
        }
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                viewModel      = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                truckViewModel       = truckViewModel,
                authViewModel        = authViewModel,
                onNavigateToCheckIn  = { navController.navigate(Screen.CheckIn.route) },
                onNavigateToService  = { id, plate ->
                    navController.navigate(Screen.Service.createRoute(id, plate))
                },
                onNavigateToCheckOut = { id ->
                    navController.navigate(Screen.CheckOut.createRoute(id))
                },
                contentPadding       = contentPadding
            )
        }

        composable(Screen.CheckIn.route) {
            CheckInScreen(
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                contentPadding = contentPadding
            )
        }

        composable(
            route = Screen.Service.route,
            arguments = listOf(
                navArgument("checkInId")  { type = NavType.StringType },
                navArgument("truckPlate") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val checkInId  = backStackEntry.arguments?.getString("checkInId")  ?: ""
            val truckPlate = backStackEntry.arguments?.getString("truckPlate") ?: ""
            ServiceScreen(
                checkInId      = checkInId,
                truckPlate     = truckPlate,
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                contentPadding = contentPadding
            )
        }

        composable(
            route = Screen.CheckOut.route,
            arguments = listOf(
                navArgument("jobCardId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val jobCardId = backStackEntry.arguments?.getString("jobCardId") ?: ""
            CheckOutScreen(
                jobCardId      = jobCardId,
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                contentPadding = contentPadding
            )
        }

        composable(Screen.Reports.route) {
            ReportsScreen(
                truckViewModel = truckViewModel,
                contentPadding = contentPadding
            )
        }

        composable(
            route = Screen.KmHistory.route,
            arguments = listOf(
                navArgument("plate") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val plate = backStackEntry.arguments?.getString("plate") ?: ""
            KmHistoryScreen(
                initialPlate   = plate,
                truckViewModel = truckViewModel,
                contentPadding = contentPadding
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                authViewModel = authViewModel,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
                onNavigateToMyActivity = {
                    navController.navigate(Screen.EmployeeReport.route)
                },
                contentPadding = contentPadding
            )
        }

        composable(Screen.EmployeeReport.route) {
            EmployeeReportScreen(
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                contentPadding = contentPadding
            )
        }
    }
}
