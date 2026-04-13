package com.example.doomblock

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.doomblock.data.bootstrap.AppDirectoryBootstrap
import com.example.doomblock.ui.screen.*
import com.example.doomblock.ui.theme.DoomBlockTheme
import com.example.doomblock.ui.theme.IndigoPrimary
import com.example.doomblock.ui.theme.NavyDeep
import com.example.doomblock.ui.theme.OnDarkVariant
import com.example.doomblock.ui.theme.SpaceBlack
import com.example.doomblock.ui.viewmodel.AppUsageViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Dashboard : Screen("dashboard", "Today",     Icons.Filled.Home)
    object Stats     : Screen("stats",     "Stats",     Icons.Filled.DateRange)
    object History   : Screen("history",   "Instagram", Icons.AutoMirrored.Filled.List)
    object Settings  : Screen("settings",  "Settings",  Icons.Filled.Settings)
}

private val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Stats,
    Screen.History,
    Screen.Settings,
)

// Routes that should hide the bottom nav bar
private val fullScreenRoutes = setOf("app_detail/{packageName}")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch(Dispatchers.IO) {
            AppDirectoryBootstrap.runIfNeeded(applicationContext)
        }

        setContent {
            DoomBlockTheme {
                DoomBlockApp()
            }
        }
    }
}

@Composable
fun DoomBlockApp() {
    val vm: AppUsageViewModel = viewModel()
    val perms by vm.permissions.collectAsState()

    val anyMissing = !perms.hasUsageStats || !perms.hasOverlay || !perms.hasAccessibility

    // Once the user taps "Enter App", we remember they chose to proceed.
    // We reset this flag whenever Usage Access (the required permission) is revoked —
    // in that case the app cannot function at all, so onboarding must show again.
    var skipOnboarding by rememberSaveable { mutableStateOf(false) }

    val showOnboarding = anyMissing && (!skipOnboarding || !perms.hasUsageStats)

    if (showOnboarding) {
        OnboardingScreen(vm = vm, onEnterApp = { skipOnboarding = true })
        return
    }

    MainApp(vm)
}

@Composable
private fun MainApp(vm: AppUsageViewModel) {
    val navController = rememberNavController()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Hide bottom bar on detail screen
    val showBottomBar = currentRoute?.startsWith("app_detail") != true

    val navigateToDetail = { pkg: String ->
        navController.navigate("app_detail/$pkg")
    }

    Scaffold(
        modifier       = Modifier.fillMaxSize(),
        containerColor = SpaceBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = NavyDeep) {
                    val currentDest = navBackStackEntry?.destination
                    bottomNavItems.forEach { screen ->
                        val selected = currentDest?.hierarchy?.any { it.route == screen.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick  = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState    = true
                                }
                            },
                            icon   = { Icon(screen.icon, contentDescription = screen.label) },
                            label  = { Text(screen.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor   = IndigoPrimary,
                                selectedTextColor   = IndigoPrimary,
                                indicatorColor      = IndigoPrimary.copy(alpha = 0.15f),
                                unselectedIconColor = OnDarkVariant,
                                unselectedTextColor = OnDarkVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = Screen.Dashboard.route,
            modifier         = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Dashboard.route) {
                DashboardScreen(vm, onAppClick = navigateToDetail)
            }
            composable(Screen.Stats.route) {
                StatsScreen(vm, onAppClick = navigateToDetail)
            }
            composable(Screen.History.route) {
                HistoryScreen(vm)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(vm)
            }
            composable(
                route     = "app_detail/{packageName}",
                arguments = listOf(navArgument("packageName") { type = NavType.StringType })
            ) { backStackEntry ->
                val pkg = backStackEntry.arguments?.getString("packageName") ?: return@composable
                AppDetailScreen(
                    vm          = vm,
                    packageName = pkg,
                    onBack      = { navController.navigateUp() }
                )
            }
        }
    }
}
