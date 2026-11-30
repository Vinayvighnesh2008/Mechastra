package com.mechastra.app.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Home : Screen("home")
    object AdminDashboard : Screen("admin_dashboard")
    object QrScanner : Screen("qr_scanner")
    object MachineProfile : Screen("machine_profile/{machineId}") {
        fun createRoute(machineId: String) = "machine_profile/$machineId"
    }
    object Manuals : Screen("manuals/{machineId}") {
        fun createRoute(machineId: String) = "manuals/$machineId"
    }
    object SpareParts : Screen("spare_parts/{machineId}") {
        fun createRoute(machineId: String) = "spare_parts/$machineId"
    }
    object AiAssistant : Screen("ai_assistant/{machineId}") {
        fun createRoute(machineId: String) = "ai_assistant/$machineId"
    }
    object Troubleshooting : Screen("troubleshooting/{machineId}") {
        fun createRoute(machineId: String) = "troubleshooting/$machineId"
    }
    object MaintenanceHistory : Screen("maintenance_history/{machineId}") {
        fun createRoute(machineId: String) = "maintenance_history/$machineId"
    }
}
