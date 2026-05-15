package com.valentinesgarage.ui.main

import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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

// Premium easing for a professional feel.
private val premiumEasing = FastOutSlowInEasing

// Screens that are top-level (bottom nav tabs) — they crossfade instead of sliding.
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
    startDestination: String = Screen.Login.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination,
        // Premium Transitions: Combine slide, scale, and alpha for a high-end feel.
        enterTransition = {
            val isTopLevel = targetState.destination.route in topLevelRoutes
            if (isTopLevel) {
                fadeIn(animationSpec = tween(400, easing = premiumEasing)) +
                        scaleIn(initialScale = 0.95f, animationSpec = tween(400, easing = premiumEasing))
            } else {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(500, easing = premiumEasing)
                ) + fadeIn(animationSpec = tween(400, easing = premiumEasing)) +
                        scaleIn(initialScale = 0.9f, animationSpec = tween(500, easing = premiumEasing))
            }
        },
        exitTransition = {
            val isTopLevel = targetState.destination.route in topLevelRoutes
            if (isTopLevel) {
                fadeOut(animationSpec = tween(300, easing = premiumEasing))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = tween(500, easing = premiumEasing)
                ) + fadeOut(animationSpec = tween(300, easing = premiumEasing)) +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(500, easing = premiumEasing))
            }
        },
        popEnterTransition = {
            val isTopLevel = initialState.destination.route in topLevelRoutes
            if (isTopLevel) {
                fadeIn(animationSpec = tween(400, easing = premiumEasing))
            } else {
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = tween(500, easing = premiumEasing)
                ) + fadeIn(animationSpec = tween(400, easing = premiumEasing)) +
                        scaleIn(initialScale = 0.9f, animationSpec = tween(500, easing = premiumEasing))
            }
        },
        popExitTransition = {
            val isTopLevel = initialState.destination.route in topLevelRoutes
            if (isTopLevel) {
                fadeOut(animationSpec = tween(300, easing = premiumEasing))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(500, easing = premiumEasing)
                ) + fadeOut(animationSpec = tween(300, easing = premiumEasing)) +
                        scaleOut(targetScale = 0.9f, animationSpec = tween(500, easing = premiumEasing))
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
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
                onNavigateToCheckIn = { navController.navigate(Screen.CheckIn.route) },
                onNavigateToService = { id, plate ->
                    navController.navigate(Screen.Service.createRoute(id, plate))
                },
                onNavigateToCheckOut = { id ->
                    navController.navigate(Screen.CheckOut.createRoute(id))
                }
            )
        }
        composable(Screen.CheckIn.route) {
            CheckInScreen(
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = Screen.Service.route,
            arguments = listOf(
                navArgument("checkInId") { type = NavType.StringType },
                navArgument("truckPlate") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val checkInId  = backStackEntry.arguments?.getString("checkInId") ?: ""
            val truckPlate = backStackEntry.arguments?.getString("truckPlate") ?: ""
            ServiceScreen(
                checkInId    = checkInId,
                truckPlate   = truckPlate,
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel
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
                authViewModel  = authViewModel
            )
        }
        composable(Screen.Reports.route) {
            ReportsScreen(
                truckViewModel = truckViewModel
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
                truckViewModel = truckViewModel
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(
                authViewModel = authViewModel,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) {
                            inclusive = true
                        }
                    }
                },
                onNavigateToMyActivity = {
                    navController.navigate(Screen.EmployeeReport.route)
                }
            )
        }
        composable(Screen.EmployeeReport.route) {
            EmployeeReportScreen(
                truckViewModel = truckViewModel,
                authViewModel = authViewModel
            )
        }
    }
}
