package com.valentinesgarage.ui.main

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
import com.valentinesgarage.ui.reports.KmHistoryScreen
import com.valentinesgarage.ui.reports.ReportsScreen
import com.valentinesgarage.ui.service.ServiceScreen
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel

/**
    * Defines the navigation graph for the app, connecting all screens and passing necessary arguments.
 *
 * Changes:
 * - U6: [DashboardScreen] now receives [onNavigateToKmHistory] so each check-in card
 *   can deep-link directly to [KmHistoryScreen] pre-populated with the vehicle's plate.
 */
@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    truckViewModel: TruckViewModel,
    startDestination: String = Screen.Login.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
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
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToService = { id, plate ->
                    navController.navigate(Screen.Service.createRoute(id, plate))
                },
                onNavigateToCheckOut = { id ->
                    navController.navigate(Screen.CheckOut.createRoute(id))
                },
                // U6: wire KM history navigation from dashboard cards
                onNavigateToKmHistory = { plate ->
                    navController.navigate(Screen.KmHistory.createRoute(plate))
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
                navArgument("checkInId")  { type = NavType.StringType },
                navArgument("truckPlate") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            ServiceScreen(
                checkInId  = backStackEntry.arguments?.getString("checkInId")  ?: "",
                truckPlate = backStackEntry.arguments?.getString("truckPlate") ?: "",
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.CheckOut.route,
            arguments = listOf(
                navArgument("jobCardId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            CheckOutScreen(
                jobCardId      = backStackEntry.arguments?.getString("jobCardId") ?: "",
                truckViewModel = truckViewModel,
                authViewModel  = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Reports.route) {
            ReportsScreen(
                truckViewModel = truckViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.KmHistory.route,
            arguments = listOf(
                navArgument("plate") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            KmHistoryScreen(
                initialPlate   = backStackEntry.arguments?.getString("plate") ?: "",
                truckViewModel = truckViewModel,
                onNavigateBack = { navController.popBackStack() }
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
                }
            )
        }
    }
}
