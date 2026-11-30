package com.example.eventia.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.eventia.ui.screens.attendances.MyAttendancesScreen
import com.example.eventia.ui.screens.auth.LoginScreen
import com.example.eventia.ui.screens.auth.RegisterScreen
import com.example.eventia.ui.screens.detail.EventDetailScreen
import com.example.eventia.ui.screens.detail.VenueDetailScreen
import com.example.eventia.ui.screens.explore.ExploreScreen
import com.example.eventia.ui.screens.favorites.FavoritesScreen
import com.example.eventia.ui.screens.map.MapScreen
import com.example.eventia.ui.screens.profile.ProfileScreen

sealed class EventiaRoute(val route: String) {
    data object Explore : EventiaRoute("explore")
    data object Map : EventiaRoute("map")
    data object Favorites : EventiaRoute("favorites")
    data object Profile : EventiaRoute("profile")
    data object Login : EventiaRoute("login?expired={expired}") {
        fun createRoute(expired: Boolean = false) = "login?expired=$expired"
    }

    data object Register : EventiaRoute("register")
    data object MyAttendances : EventiaRoute("my_attendances")
    data object EventDetail : EventiaRoute("event/{eventId}") {
        fun createRoute(eventId: Int) = "event/$eventId"
    }

    data object VenueDetail : EventiaRoute("venue/{venueId}") {
        fun createRoute(venueId: Int) = "venue/$venueId"
    }
}

private data class BottomNavDestination(
    val route: EventiaRoute,
    val label: String,
    val icon: ImageVector
)

private val bottomNavDestinations = listOf(
    BottomNavDestination(EventiaRoute.Explore, "Explorar", Icons.Default.Search),
    BottomNavDestination(EventiaRoute.Map, "Mapa", Icons.Default.LocationOn),
    BottomNavDestination(EventiaRoute.Favorites, "Favoritos", Icons.Default.FavoriteBorder),
    BottomNavDestination(EventiaRoute.Profile, "Perfil", Icons.Default.Person)
)

@Composable
fun EventiaNavHost(
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = bottomNavDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route.route } == true
    }

    LaunchedEffect(sessionViewModel) {
        sessionViewModel.sessionExpiredEvents.collect {
            val currentRoute = navController.currentDestination?.route
            if (currentRoute != EventiaRoute.Login.route) {
                navController.navigate(EventiaRoute.Login.createRoute(expired = true)) {
                    launchSingleTop = true
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavDestinations.forEach { destination ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == destination.route.route
                        } == true

                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(destination.route.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(text = destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = EventiaRoute.Explore.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(EventiaRoute.Explore.route) {
                ExploreScreen(
                    onEventClick = { eventId ->
                        navController.navigate(EventiaRoute.EventDetail.createRoute(eventId))
                    },
                    onVenueClick = { venueId ->
                        navController.navigate(EventiaRoute.VenueDetail.createRoute(venueId))
                    }
                )
            }

            composable(EventiaRoute.Map.route) {
                MapScreen(
                    onEventClick = { eventId ->
                        navController.navigate(EventiaRoute.EventDetail.createRoute(eventId))
                    }
                )
            }

            composable(EventiaRoute.Favorites.route) {
                FavoritesScreen(
                    onEventClick = { eventId ->
                        navController.navigate(EventiaRoute.EventDetail.createRoute(eventId))
                    }
                )
            }

            composable(EventiaRoute.Profile.route) {
                ProfileScreen(
                    onNavigateToLogin = {
                        navController.navigate(EventiaRoute.Login.createRoute(expired = false))
                    },
                    onNavigateToRegister = {
                        navController.navigate(EventiaRoute.Register.route)
                    },
                    onNavigateToMyAttendances = {
                        navController.navigate(EventiaRoute.MyAttendances.route)
                    }
                )
            }

            composable(
                route = EventiaRoute.Login.route,
                arguments = listOf(
                    navArgument("expired") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val expired = backStackEntry.arguments?.getBoolean("expired") ?: false
                LoginScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToRegister = {
                        navController.navigate(EventiaRoute.Register.route)
                    },
                    onLoginSuccess = {
                        navController.popBackStack()
                    },
                    sessionExpiredNotice = expired
                )
            }

            composable(EventiaRoute.Register.route) {
                RegisterScreen(
                    onBack = { navController.popBackStack() },
                    onRegisterSuccess = {
                        val poppedLogin = navController.popBackStack(
                            route = EventiaRoute.Login.route,
                            inclusive = true
                        )
                        if (!poppedLogin) {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(EventiaRoute.MyAttendances.route) {
                MyAttendancesScreen(
                    onEventClick = { eventId ->
                        navController.navigate(EventiaRoute.EventDetail.createRoute(eventId))
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = EventiaRoute.EventDetail.route,
                arguments = listOf(navArgument("eventId") { type = NavType.IntType })
            ) {
                EventDetailScreen(
                    onBack = { navController.popBackStack() },
                    onVenueClick = { venueId ->
                        navController.navigate(EventiaRoute.VenueDetail.createRoute(venueId))
                    },
                    onRequireLogin = {
                        navController.navigate(EventiaRoute.Login.createRoute(expired = false))
                    }
                )
            }

            composable(
                route = EventiaRoute.VenueDetail.route,
                arguments = listOf(navArgument("venueId") { type = NavType.IntType })
            ) {
                VenueDetailScreen(
                    onBack = { navController.popBackStack() },
                    onEventClick = { eventId ->
                        navController.navigate(EventiaRoute.EventDetail.createRoute(eventId))
                    }
                )
            }
        }
    }
}
