package com.valentinesgarage.ui.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.valentinesgarage.data.repository.AuthRepository
import com.valentinesgarage.data.repository.TruckRepository
import com.valentinesgarage.ui.theme.TrustTruckTheme
import com.valentinesgarage.ui.viewmodel.AuthViewModel
import com.valentinesgarage.ui.viewmodel.TruckViewModel

class MainActivity : ComponentActivity() {
    private val authViewModel: AuthViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return AuthViewModel(AuthRepository()) as T
            }
        }
    }
    private val truckViewModel: TruckViewModel by viewModels {
        object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return TruckViewModel(TruckRepository()) as T
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            TrustTruckTheme {
                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val user by authViewModel.currentUser.observeAsState()

                val items = bottomNavItems

                val showBars = currentDestination?.route !in listOf(
                    Screen.Login.route,
                    Screen.Register.route
                )

                val isTopLevel = currentDestination?.route in listOf(
                    Screen.Dashboard.route,
                    Screen.Reports.route,
                    Screen.Profile.route
                )
                
                val bottomOffset by animateFloatAsState(targetValue = if (isTopLevel) 0f else 300f, animationSpec = tween(300))

                if (showBars) {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            TopAppBar(
                                title = {
                                    val title = when {
                                        currentDestination?.route == Screen.Dashboard.route -> "Dashboard"
                                        currentDestination?.route == Screen.Reports.route -> "Reports"
                                        currentDestination?.route == Screen.Profile.route -> "Profile"
                                        currentDestination?.route == Screen.CheckIn.route -> "Check-In Truck"
                                        currentDestination?.route == Screen.MyActivity.route -> "My Activity"
                                        currentDestination?.route?.startsWith("service/") == true -> "Service Details"
                                        currentDestination?.route?.startsWith("check_out/") == true -> "Checkout Truck"
                                        currentDestination?.route?.startsWith("km_history/") == true -> "KM History"
                                        else -> "Trust Truck"
                                    }
                                    AnimatedContent(
                                        targetState = title,
                                        label = "title_animation",
                                        transitionSpec = {
                                            (slideInVertically { height -> height / 2 } + fadeIn(tween(200)))
                                                .togetherWith(slideOutVertically { height -> -height / 2 } + fadeOut(tween(150)))
                                        }
                                    ) { targetTitle ->
                                        Text(targetTitle, color = Color.White)
                                    }
                                },
                                navigationIcon = {
                                    if (!isTopLevel) {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.primary)
                            )
                        },
                        bottomBar = {
                            Box(modifier = Modifier.graphicsLayer { translationY = bottomOffset }) {
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ) {
                                    items.forEach { item ->
                                        val isVisible = !item.isAdminOnly || user?.role == "ADMIN"
                                        if (isVisible) {
                                            NavigationBarItem(
                                                icon = { Icon(item.icon, contentDescription = item.label) },
                                                label = { Text(item.label) },
                                                selected = currentDestination?.hierarchy?.any { it.route == item.route } == true,
                                                onClick = {
                                                    navController.navigate(item.route) {
                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = MaterialTheme.colorScheme.secondary,
                                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                                    unselectedIconColor = Color.White.copy(alpha = 0.6f),
                                                    unselectedTextColor = Color.White.copy(alpha = 0.6f),
                                                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f)
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(top = innerPadding.calculateTopPadding()).fillMaxSize()) {
                            NavGraph(
                                navController = navController,
                                authViewModel = authViewModel,
                                truckViewModel = truckViewModel,
                                snackbarHostState = snackbarHostState,
                                innerPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            )
                        }
                    }
                } else {
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                            NavGraph(
                                navController = navController,
                                authViewModel = authViewModel,
                                truckViewModel = truckViewModel,
                                snackbarHostState = snackbarHostState
                            )
                        }
                    }
                }
            }
        }
    }
}

