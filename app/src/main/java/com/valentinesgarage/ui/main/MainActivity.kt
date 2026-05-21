package com.valentinesgarage.ui.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
                val app = application as com.valentinesgarage.ValentinesGarageApp
                @Suppress("UNCHECKED_CAST")
                return TruckViewModel(
                    TruckRepository(app.database),
                    com.valentinesgarage.data.repository.PhotoRepository()
                ) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            TrustTruckTheme {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                val user by authViewModel.currentUser.collectAsStateWithLifecycle()

                val topLevelRoutes = listOf(
                    Screen.Dashboard.route,
                    Screen.Reports.route,
                    Screen.Profile.route
                )

                val navItems = listOf(
                    NavigationItem("Dashboard", Screen.Dashboard.route, Icons.Default.Dashboard),
                    NavigationItem("Reports",   Screen.Reports.route,   Icons.Default.Assessment, isAdminOnly = true),
                    NavigationItem("Profile",   Screen.Profile.route,   Icons.Default.Person)
                )

                val showBottomBar = currentDestination?.route in topLevelRoutes

                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    containerColor = Color.Transparent,
                    topBar = {
                        val currentRoute = currentDestination?.route
                        val isTopLevel = currentRoute in topLevelRoutes
                        val isAuth = currentRoute == Screen.Login.route || currentRoute == Screen.Register.route
                        
                        AnimatedVisibility(
                            visible = !isAuth,
                            enter = slideInVertically(
                                initialOffsetY = { -it },
                                animationSpec = tween(350, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(350, easing = FastOutSlowInEasing)),
                            exit = slideOutVertically(
                                targetOffsetY = { -it },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(250, easing = FastOutSlowInEasing))
                        ) {
                            @OptIn(ExperimentalMaterial3Api::class)
                            TopAppBar(
                                title = {
                                    val topLevelSet = remember { topLevelRoutes.toSet() }
                                    val density = androidx.compose.ui.platform.LocalDensity.current
                                    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
                                    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }
                                    androidx.compose.animation.AnimatedContent(
                                        targetState = navBackStackEntry,
                                        transitionSpec = {
                                            val initialRoute = initialState?.destination?.route
                                            val targetRoute = targetState?.destination?.route
                                            val isInitialTop = initialRoute in topLevelSet
                                            val isTargetTop = targetRoute in topLevelSet

                                            if (isInitialTop && isTargetTop) {
                                                fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) togetherWith
                                                    fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing))
                                            } else {
                                                val backStackList = navController.currentBackStack.value
                                                val initialIndex = backStackList.indexOf(initialState)
                                                val targetIndex = backStackList.indexOf(targetState)
                                                val isPop = if (initialIndex != -1 && targetIndex != -1) {
                                                    targetIndex < initialIndex
                                                } else {
                                                    initialState != null && !backStackList.contains(initialState)
                                                }

                                                if (isPop) {
                                                    // Pop transition (slide right)
                                                    (slideInHorizontally(animationSpec = tween(350, easing = FastOutSlowInEasing)) { -screenWidthPx / 4 } + fadeIn(tween(350, easing = FastOutSlowInEasing)))
                                                        .togetherWith(slideOutHorizontally(animationSpec = tween(350, easing = FastOutSlowInEasing)) { screenWidthPx } + fadeOut(tween(250, easing = FastOutSlowInEasing)))
                                                } else {
                                                    // Push transition (slide left)
                                                    (slideInHorizontally(animationSpec = tween(350, easing = FastOutSlowInEasing)) { screenWidthPx } + fadeIn(tween(350, easing = FastOutSlowInEasing)))
                                                        .togetherWith(slideOutHorizontally(animationSpec = tween(350, easing = FastOutSlowInEasing)) { -screenWidthPx / 4 } + fadeOut(tween(250, easing = FastOutSlowInEasing)))
                                                }
                                            }
                                        },
                                        label = "title_transition"
                                    ) { entry ->
                                        val route = entry?.destination?.route
                                        val titleText = when {
                                            route == Screen.Dashboard.route -> "Dashboard"
                                            route == Screen.Reports.route -> "Reports"
                                            route == Screen.Profile.route -> "Profile"
                                            route == Screen.CheckIn.route -> "Check-In Truck"
                                            route?.startsWith("service") == true -> {
                                                val plate = entry.arguments?.getString("truckPlate") ?: ""
                                                if (plate.isNotEmpty()) "Service: $plate" else "Service"
                                            }
                                            route?.startsWith("check_out") == true -> "Check-Out"
                                            route == Screen.EmployeeReport.route -> "Employee Activity"
                                            route?.startsWith("km_history") == true -> "KM History"
                                            route == Screen.Register.route -> "Register Mechanic"
                                            else -> "TrustTruck"
                                        }
                                        Text(
                                            text = titleText,
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                },
                                navigationIcon = {
                                    if (!isTopLevel) {
                                        IconButton(onClick = { navController.popBackStack() }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                                contentDescription = "Back",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                },
                                actions = {
                                    if (currentRoute == Screen.Dashboard.route && user?.role == "ADMIN") {
                                        IconButton(onClick = { navController.navigate(Screen.Register.route) }) {
                                            Icon(Icons.Default.PersonAdd, contentDescription = "Register", tint = Color.White)
                                        }
                                    }
                                    if (currentRoute == Screen.Reports.route && user?.role == "ADMIN") {
                                        IconButton(onClick = { navController.navigate(Screen.EmployeeReport.route) }) {
                                            Icon(Icons.Default.Assessment, contentDescription = "Employee Report", tint = Color.White)
                                        }
                                    }
                                },
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                    scrolledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f)
                                )
                            )
                        }
                    },
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = slideInVertically(
                                initialOffsetY = { it },
                                animationSpec = tween(350, easing = FastOutSlowInEasing)
                            ) + fadeIn(tween(280, easing = FastOutSlowInEasing)),
                            exit = slideOutVertically(
                                targetOffsetY = { it },
                                animationSpec = tween(250, easing = FastOutSlowInEasing)
                            ) + fadeOut(tween(200, easing = FastOutSlowInEasing))
                        ) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.90f),
                                contentColor   = Color.White,
                                tonalElevation = Dp.Unspecified
                            ) {
                                navItems.forEach { item ->
                                    val visible = !item.isAdminOnly || user?.role == "ADMIN"
                                    if (visible) {
                                        val isSelected = currentDestination
                                            ?.hierarchy
                                            ?.any { it.route == item.route } == true

                                        val iconScale by animateFloatAsState(
                                            targetValue = if (isSelected) 1.2f else 1f,
                                            animationSpec = spring(
                                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                                stiffness    = Spring.StiffnessLow
                                            ),
                                            label = "nav_icon_scale"
                                        )

                                        NavigationBarItem(
                                            icon    = {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = item.label,
                                                    modifier = Modifier.graphicsLayer {
                                                        scaleX = iconScale
                                                        scaleY = iconScale
                                                    }
                                                )
                                            },
                                            label   = { Text(item.label) },
                                            selected = isSelected,
                                            onClick = {
                                                if (currentDestination?.route != item.route) {
                                                    navController.navigate(item.route) {
                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState    = true
                                                    }
                                                }
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor   = MaterialTheme.colorScheme.secondary,
                                                selectedTextColor   = MaterialTheme.colorScheme.secondary,
                                                unselectedIconColor = Color.White.copy(alpha = 0.55f),
                                                unselectedTextColor = Color.White.copy(alpha = 0.55f),
                                                indicatorColor      = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        NavGraph(
                            navController  = navController,
                            authViewModel  = authViewModel,
                            truckViewModel = truckViewModel,
                            contentPadding = innerPadding
                        )
                    }
                }
            }
        }
    }
}

data class NavigationItem(
    val label: String,
    val route: String,
    val icon: ImageVector,
    val isAdminOnly: Boolean = false
)
