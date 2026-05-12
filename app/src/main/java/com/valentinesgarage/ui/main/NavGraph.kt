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
            val checkInId = backStackEntry.arguments?.getString("checkInId") ?: ""
            val truckPlate = backStackEntry.arguments?.getString("truckPlate") ?: ""
            ServiceScreen(
                checkInId = checkInId,
                truckPlate = truckPlate,
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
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
                jobCardId = jobCardId,
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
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
            val plate = backStackEntry.arguments?.getString("plate") ?: ""
            KmHistoryScreen(
                initialPlate = plate,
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
