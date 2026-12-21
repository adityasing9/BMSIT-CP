package com.continueo.autologin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.continueo.autologin.models.AccountProfile
import com.continueo.autologin.security.CredentialManager
import com.continueo.autologin.ui.navigation.Screen
import com.continueo.autologin.ui.screens.HomeScreen
import com.continueo.autologin.ui.screens.IaMarksScreen
import com.continueo.autologin.ui.screens.LoginScreen
import com.continueo.autologin.ui.screens.ScheduleScreen
import com.continueo.autologin.ui.screens.SettingsScreen
import com.continueo.autologin.ui.screens.SetupScreen
import com.continueo.autologin.ui.theme.ContineoAutoLoginTheme
import com.continueo.autologin.ui.theme.ThemeManager
import com.continueo.autologin.utils.DisplayRefreshRateHelper
import com.continueo.autologin.widget.AttendanceWidgetProvider
import com.continueo.autologin.widget.ScheduleWidgetProvider

class MainActivity : ComponentActivity() {

    private var widgetLoginRequestId by mutableStateOf(0)
    private var widgetScheduleRequestId by mutableStateOf(0)
    private lateinit var themeManager: ThemeManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        themeManager = ThemeManager(applicationContext)
        DisplayRefreshRateHelper.applyRefreshRate(
            activity = this,
            targetHz = themeManager.themeSettings.value.refreshRateMode.targetHz
        )
        handleWidgetIntent(intent)
        setContent {
            val themeSettings by themeManager.themeSettings.collectAsState()
            LaunchedEffect(themeSettings.refreshRateMode) {
                DisplayRefreshRateHelper.applyRefreshRate(
                    activity = this@MainActivity,
                    targetHz = themeSettings.refreshRateMode.targetHz
                )
            }
            ContineoAutoLoginTheme(themeSettings = themeSettings) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        themeManager = themeManager,
                        widgetLoginRequestId = widgetLoginRequestId,
                        widgetScheduleRequestId = widgetScheduleRequestId
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::themeManager.isInitialized) {
            DisplayRefreshRateHelper.applyRefreshRate(
                activity = this,
                targetHz = themeManager.themeSettings.value.refreshRateMode.targetHz
            )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && ::themeManager.isInitialized) {
            DisplayRefreshRateHelper.applyRefreshRate(
                activity = this,
                targetHz = themeManager.themeSettings.value.refreshRateMode.targetHz,
                forceReapply = true
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleWidgetIntent(intent)
    }

    private fun handleWidgetIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.getStringExtra(AttendanceWidgetProvider.EXTRA_WIDGET_ACTION) ?: intent.action
        when (action) {
            AttendanceWidgetProvider.ACTION_WIDGET_LOGIN -> {
                widgetLoginRequestId++
                intent.removeExtra(AttendanceWidgetProvider.EXTRA_WIDGET_ACTION)
                intent.action = Intent.ACTION_MAIN
            }
            ScheduleWidgetProvider.ACTION_WIDGET_SCHEDULE -> {
                widgetScheduleRequestId++
                intent.removeExtra(AttendanceWidgetProvider.EXTRA_WIDGET_ACTION)
                intent.action = Intent.ACTION_MAIN
            }
        }
    }
}

private const val NAV_TRANSITION_MS = 180

@Composable
fun AppNavigation(
    themeManager: ThemeManager,
    widgetLoginRequestId: Int = 0,
    widgetScheduleRequestId: Int = 0
) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val credentialManager = remember { CredentialManager(context) }
    val hasCredentials = remember { credentialManager.hasCredentials() }

    var editingAccount by remember { mutableStateOf<AccountProfile?>(null) }

    LaunchedEffect(widgetLoginRequestId) {
        if (widgetLoginRequestId > 0 && credentialManager.hasCredentials()) {
            navController.navigate(Screen.Login.route) {
                popUpTo(Screen.Home.route) { inclusive = false }
            }
        }
    }

    LaunchedEffect(widgetScheduleRequestId) {
        if (widgetScheduleRequestId > 0 && credentialManager.hasCredentials()) {
            navController.navigate(Screen.Schedule.route) {
                popUpTo(Screen.Home.route) { inclusive = false }
                launchSingleTop = true
            }
        }
    }

    val startDestination = if (hasCredentials) Screen.Home.route else Screen.Setup.route

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(NAV_TRANSITION_MS))
        },
        exitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                targetOffset = { it / 4 },
                animationSpec = tween(NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(NAV_TRANSITION_MS))
        },
        popEnterTransition = {
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                initialOffset = { it / 4 },
                animationSpec = tween(NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(NAV_TRANSITION_MS))
        },
        popExitTransition = {
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(NAV_TRANSITION_MS, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(NAV_TRANSITION_MS))
        }
    ) {
        composable(Screen.Setup.route) {
            val allAccounts = remember { credentialManager.getAllAccounts() }
            val canGoBack = allAccounts.isNotEmpty()

            SetupScreen(
                onNavigateToHome = {
                    editingAccount = null
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Setup.route) { inclusive = true }
                    }
                },
                onNavigateBack = if (canGoBack) {
                    {
                        editingAccount = null
                        navController.popBackStack()
                    }
                } else null,
                accountToEdit = editingAccount
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route)
                },
                onNavigateToSchedule = {
                    navController.navigate(Screen.Schedule.route)
                },
                onNavigateToIaMarks = {
                    navController.navigate(Screen.IaMarks.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToAddAccount = {
                    editingAccount = null
                    navController.navigate(Screen.Setup.route)
                },
                themeManager = themeManager
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Schedule.route) {
            ScheduleScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.IaMarks.route) {
            IaMarksScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSchedule = {
                    navController.navigate(Screen.Schedule.route)
                },
                onNavigateToAddAccount = {
                    editingAccount = null
                    navController.navigate(Screen.Setup.route)
                },
                onNavigateToEditAccount = { account ->
                    editingAccount = account
                    navController.navigate(Screen.Setup.route)
                },
                onCredentialsCleared = {
                    editingAccount = null
                    navController.navigate(Screen.Setup.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                themeManager = themeManager
            )
        }
    }
}
