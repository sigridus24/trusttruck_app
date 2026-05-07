package com.valentinesgarage.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.domain.usecase.LoginUseCase
import com.valentinesgarage.ui.auth.LoginScreen
import com.valentinesgarage.ui.auth.LoginViewModel

@Composable
fun NavGraph(
    authRepository: AuthRepository,
    navController: NavHostController = rememberNavController()
) {
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val user = authRepository.getCurrentUserProfile()
        startDestination = if (user != null) {
            if (user.role.equals("ADMIN", ignoreCase = true)) Routes.AdminDashboardRoute else Routes.MechanicTaskBoardRoute
        } else {
            Routes.LoginRoute
        }
    }

    if (startDestination == null) {
        // Show a loading screen while determining start destination
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else {
        NavHost(
            navController = navController,
            startDestination = startDestination!!
        ) {
            composable(Routes.LoginRoute) {
                val loginViewModel = remember { LoginViewModel(LoginUseCase(authRepository)) }
                LoginScreen(
                    viewModel = loginViewModel,
                    onLoginSuccess = { user ->
                        val destination = if (user.role.equals("ADMIN", ignoreCase = true)) Routes.AdminDashboardRoute else Routes.MechanicTaskBoardRoute
                        navController.navigate(destination) {
                            popUpTo(Routes.LoginRoute) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.AdminDashboardRoute) {
                PlaceholderScreen("Admin Dashboard - coming soon")
            }

            composable(Routes.MechanicTaskBoardRoute) {
                PlaceholderScreen("Task Board - coming soon")
            }

            composable(Routes.CheckInRoute) {
                PlaceholderScreen("Check In - coming soon")
            }

            composable(Routes.VehicleDetailRoute) {
                PlaceholderScreen("Vehicle Detail - coming soon")
            }
        }
    }
}

@Composable
fun PlaceholderScreen(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // TODO: Implement this screen for the next developer
        Text(text = text)
    }
}
