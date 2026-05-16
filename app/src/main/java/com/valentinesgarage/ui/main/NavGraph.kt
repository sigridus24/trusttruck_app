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
import com.valentinesgarage.ui.reports.MyActivityScreen
import com.valentinesgarage.ui.reports.ReportsScreen
import com.valentinesgarage.ui.service.ServiceScreen
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel
import androidx.compose.ui.unit.dp
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState

/**
    * Defines the navigation graph for the app, connecting all screens and passing necessary arguments.
 */
@Composable
fun NavGraph(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    truckViewModel: TruckViewModel,
    snackbarHostState: SnackbarHostState,
    innerPadding: PaddingValues = PaddingValues(0.dp),
    startDestination: String = Screen.Login.route
) {
    val onShowSnackbar: suspend (String) -> Unit = { message ->
        snackbarHostState.showSnackbar(message)
    }
    
    val user by authViewModel.currentUser.observeAsState()

    NavHost(
        navController = navController,
        startDestination = startDestination,

        // Forward: new screen slides in from the right over the current one
        enterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Left,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
        },
        // Forward: old screen stays in place and gently fades (no slide-away)
        exitTransition = {
            fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
        },
        // Back: old screen fades back in (it was faded, now it reappears)
        popEnterTransition = {
            fadeIn(animationSpec = tween(300, easing = FastOutSlowInEasing))
        },
        // Back: current screen slides out to the right
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing))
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
                onShowSnackbar = onShowSnackbar,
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
                onNavigateToKmHistory = { plate ->
                    navController.navigate(Screen.KmHistory.createRoute(plate))
                },
                innerPadding = innerPadding
            )
        }

        composable(Screen.CheckIn.route) {
            CheckInScreen(
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
                onShowSnackbar = onShowSnackbar,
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
                onShowSnackbar = onShowSnackbar,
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
                onShowSnackbar = onShowSnackbar,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Reports.route) {
            ReportsScreen(
                truckViewModel = truckViewModel,
                innerPadding = innerPadding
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
                onNavigateToMyActivity = { navController.navigate(Screen.MyActivity.route) },
                onShowSnackbar = onShowSnackbar,
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                innerPadding = innerPadding
            )
        }

        composable(Screen.MyActivity.route) {
            MyActivityScreen(
                truckViewModel = truckViewModel,
                authViewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
