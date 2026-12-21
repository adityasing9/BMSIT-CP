package com.continueo.autologin.ui.navigation

sealed class Screen(val route: String) {
    object Setup : Screen("setup")
    object Home : Screen("home")
    object Login : Screen("login")
    object Schedule : Screen("schedule")
    object IaMarks : Screen("ia_marks")
    object Settings : Screen("settings")
}
