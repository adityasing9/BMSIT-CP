package com.continueo.autologin.ui.navigation

sealed class Screen(val route: String) {
    object Setup : Screen("setup")
    object Home : Screen("home")
    object Login : Screen("login")
    object Schedule : Screen("schedule")
    object Settings : Screen("settings")
}
