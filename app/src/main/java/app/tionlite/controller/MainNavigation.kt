package app.tionlite.controller

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController

@Composable
internal fun MainNavigation(
    homeContent: @Composable () -> Unit,
    devicesContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val selectedRoute = backStackEntry?.destination?.route ?: "home"
    BoxWithConstraints(
        modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
    ) {
        val expanded = maxWidth >= 600.dp
        Scaffold(
            bottomBar = {
                if (!expanded) {
                    NavigationBar {
                        AppDestination.entries.forEach { destination ->
                            NavigationBarItem(
                                selected = selectedRoute == destination.route,
                                onClick = { navigateTo(navController, destination.route) },
                                icon = {
                                    Icon(
                                        painterResource(destination.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.clearAndSetSemantics { },
                                    )
                                },
                                label = { Text(destination.label) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("navigation-item-${destination.route}"),
                            )
                        }
                    }
                }
            },
        ) { contentPadding ->
            Box(Modifier.fillMaxSize().padding(contentPadding)) {
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize().padding(start = if (expanded) 80.dp else 0.dp),
                ) {
                    composable("home") { homeContent() }
                    composable("devices") { devicesContent() }
                    composable("settings") { settingsContent() }
                }
                if (expanded) {
                    NavigationRail(Modifier.align(Alignment.CenterStart)) {
                        AppDestination.entries.forEach { destination ->
                            NavigationRailItem(
                                selected = selectedRoute == destination.route,
                                onClick = { navigateTo(navController, destination.route) },
                                icon = {
                                    Icon(
                                        painterResource(destination.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier.clearAndSetSemantics { },
                                    )
                                },
                                label = { Text(destination.label) },
                                alwaysShowLabel = true,
                                modifier = Modifier.testTag("navigation-item-${destination.route}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun navigateTo(navController: NavHostController, route: String) {
    if (route == "home") {
        if (!navController.popBackStack("home", inclusive = false)) {
            navController.navigate("home") { launchSingleTop = true }
        }
        return
    }
    navController.navigate(route) {
        popUpTo(navController.graph.startDestinationId) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private enum class AppDestination(val route: String, val label: String, val iconRes: Int) {
    Home("home", "Home", R.drawable.ic_home_outline),
    Devices("devices", "Devices", R.drawable.ic_airflow),
    Settings("settings", "Settings", R.drawable.ic_tune),
}
