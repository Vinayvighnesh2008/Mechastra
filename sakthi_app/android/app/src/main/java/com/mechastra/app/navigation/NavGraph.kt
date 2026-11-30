package com.mechastra.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.mechastra.app.ui.screens.admin.AdminDashboardScreen
import com.mechastra.app.ui.screens.ai.AiAssistantScreen
import com.mechastra.app.ui.screens.auth.LoginScreen
import com.mechastra.app.ui.screens.home.HomeScreen
import com.mechastra.app.ui.screens.maintenance.MaintenanceScreen
import com.mechastra.app.ui.screens.manuals.ManualsScreen
import com.mechastra.app.ui.screens.profile.MachineProfileScreen
import com.mechastra.app.ui.screens.qr.QrScannerScreen
import com.mechastra.app.ui.screens.spares.SparePartsScreen
import com.mechastra.app.ui.screens.splash.SplashScreen
import com.mechastra.app.ui.screens.troubleshooting.TroubleshootingScreen
import com.mechastra.app.util.TokenManager

@Composable
fun MechastraNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // Screen 1: Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onSplashFinished = {
                    val target = if (TokenManager.isLoggedIn()) Screen.Home.route else Screen.Login.route
                    navController.navigate(target) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Authentication Screen (Admin / Technician Login)
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = { role ->
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                    if (role.equals("admin", ignoreCase = true)) {
                        navController.navigate(Screen.AdminDashboard.route)
                    }
                }
            )
        }

        // Screen 2: Home Dashboard
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToQrScanner = { navController.navigate(Screen.QrScanner.route) },
                onNavigateToProfile = { machineId -> navController.navigate(Screen.MachineProfile.createRoute(machineId)) },
                onNavigateToManuals = { machineId -> navController.navigate(Screen.Manuals.createRoute(machineId)) },
                onNavigateToSpareParts = { machineId -> navController.navigate(Screen.SpareParts.createRoute(machineId)) },
                onNavigateToAiAssistant = { machineId -> navController.navigate(Screen.AiAssistant.createRoute(machineId)) },
                onNavigateToTroubleshooting = { machineId -> navController.navigate(Screen.Troubleshooting.createRoute(machineId)) },
                onNavigateToMaintenanceHistory = { machineId -> navController.navigate(Screen.MaintenanceHistory.createRoute(machineId)) },
                onNavigateToAdmin = { navController.navigate(Screen.AdminDashboard.route) },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }

        // Admin Dashboard (Machine CRUD, Docs Upload, QR Engine, User Accounts)
        composable(Screen.AdminDashboard.route) {
            AdminDashboardScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMachineProfile = { machineId ->
                    navController.navigate(Screen.MachineProfile.createRoute(machineId))
                }
            )
        }

        // Screen 3: QR Scanner
        composable(Screen.QrScanner.route) {
            QrScannerScreen(
                onMachineFound = { machineId ->
                    navController.navigate(Screen.MachineProfile.createRoute(machineId)) {
                        popUpTo(Screen.QrScanner.route) { inclusive = true }
                    }
                },
                onBackClick = { navController.popBackStack() }
            )
        }

        // Screen 4: Machine Profile
        composable(
            route = Screen.MachineProfile.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            MachineProfileScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToManuals = { id -> navController.navigate(Screen.Manuals.createRoute(id)) },
                onNavigateToAiAssistant = { id -> navController.navigate(Screen.AiAssistant.createRoute(id)) },
                onNavigateToTroubleshooting = { id -> navController.navigate(Screen.Troubleshooting.createRoute(id)) },
                onNavigateToMaintenanceHistory = { id -> navController.navigate(Screen.MaintenanceHistory.createRoute(id)) }
            )
        }

        // Screen 5: Manuals & Drawings
        composable(
            route = Screen.Manuals.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            ManualsScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Spare Parts Screen
        composable(
            route = Screen.SpareParts.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            SparePartsScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Screen 6: AI Assistant
        composable(
            route = Screen.AiAssistant.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            AiAssistantScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToManuals = { id -> navController.navigate(Screen.Manuals.createRoute(id)) }
            )
        }

        // Screen 7: Troubleshooting Guide
        composable(
            route = Screen.Troubleshooting.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            TroubleshootingScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToMaintenanceHistory = { id -> navController.navigate(Screen.MaintenanceHistory.createRoute(id)) }
            )
        }

        // Screen 8: Maintenance History
        composable(
            route = Screen.MaintenanceHistory.route,
            arguments = listOf(navArgument("machineId") { type = NavType.StringType })
        ) { backStackEntry ->
            val machineId = backStackEntry.arguments?.getString("machineId") ?: "CNC001"
            MaintenanceScreen(
                machineId = machineId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
