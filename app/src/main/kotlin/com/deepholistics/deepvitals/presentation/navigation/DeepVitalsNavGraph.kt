package com.deepholistics.deepvitals.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.deepholistics.deepvitals.presentation.activity.ActivityScreen
import com.deepholistics.deepvitals.presentation.ai_chat.AIChatScreen
import com.deepholistics.deepvitals.presentation.analytics.AnalyticsScreen
import com.deepholistics.deepvitals.presentation.auth.*
import com.deepholistics.deepvitals.presentation.biomarker.BiomarkerScreen
import com.deepholistics.deepvitals.presentation.components.BottomNavBar
import com.deepholistics.deepvitals.presentation.dashboard.DashboardScreen
import com.deepholistics.deepvitals.presentation.hydration.HydrationScreen
import com.deepholistics.deepvitals.presentation.nutrition.NutritionScreen
import com.deepholistics.deepvitals.presentation.onboarding.OnboardingScreen
import com.deepholistics.deepvitals.presentation.profile.ProfileScreen
import com.deepholistics.deepvitals.presentation.sleep.SleepScreen
import com.deepholistics.deepvitals.presentation.settings.SettingsScreen
import com.deepholistics.deepvitals.presentation.splash.SplashScreen
import com.deepholistics.deepvitals.ui.theme.DeepBlack

@Composable
fun DeepVitalsNavGraph() {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.state.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    // Screens that show bottom nav
    val bottomNavRoutes = BottomNavItem.items.map { it.route }
    val showBottomNav = currentRoute in bottomNavRoutes

    Scaffold(
        containerColor = DeepBlack,
        bottomBar = {
            if (showBottomNav) {
                BottomNavBar(
                    items = BottomNavItem.items,
                    currentRoute = currentRoute,
                    onItemClick = { item ->
                        navController.navigate(item.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Splash.route,
            modifier = if (showBottomNav) Modifier.padding(bottom = innerPadding.calculateBottomPadding()) else Modifier
        ) {
            // Splash
            composable(Screen.Splash.route) {
                SplashScreen(
                    isLoggedIn = authState.isLoggedIn,
                    onNavigateToOnboarding = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToDashboard = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            // Onboarding
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            // Login
            composable(Screen.Login.route) {
                LaunchedEffect(authState.isSuccess) {
                    if (authState.isSuccess && authState.isLoggedIn) {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                        authViewModel.resetState()
                    }
                }
                LoginScreen(
                    authState = authState,
                    onLogin = { email, password -> authViewModel.login(email, password) },
                    onNavigateToSignup = { navController.navigate(Screen.Signup.route) },
                    onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) },
                    onClearError = { authViewModel.clearError() }
                )
            }

            // Signup
            composable(Screen.Signup.route) {
                LaunchedEffect(authState.isSuccess) {
                    if (authState.isSuccess && authState.isLoggedIn) {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                        authViewModel.resetState()
                    }
                }
                SignupScreen(
                    authState = authState,
                    onSignup = { name, email, pass, confirm ->
                        authViewModel.signup(name, email, pass, confirm)
                    },
                    onNavigateToLogin = { navController.popBackStack() },
                    onClearError = { authViewModel.clearError() }
                )
            }

            // Forgot Password
            composable(Screen.ForgotPassword.route) {
                ForgotPasswordScreen(
                    authState = authState,
                    onSendReset = { authViewModel.sendPasswordReset(it) },
                    onNavigateBack = { navController.popBackStack() },
                    onClearError = { authViewModel.clearError() }
                )
            }

            // Dashboard (Main)
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onNavigateToAIChat = { navController.navigate(Screen.AIChat.route) },
                    onNavigateToHydration = { navController.navigate(Screen.Hydration.route) },
                    onNavigateToActivity = { navController.navigate(Screen.Activity.route) },
                    onNavigateToNutrition = { navController.navigate(Screen.Nutrition.route) },
                    onNavigateToSleep = { navController.navigate(Screen.Sleep.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToNotifications = { navController.navigate(Screen.Notification.route) }
                )
            }

            // AI Chat
            composable(Screen.AIChat.route) {
                AIChatScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Activity
            composable(Screen.Activity.route) {
                ActivityScreen()
            }

            // Nutrition
            composable(Screen.Nutrition.route) {
                NutritionScreen()
            }

            // Hydration
            composable(Screen.Hydration.route) {
                HydrationScreen()
            }

            // Sleep
            composable(Screen.Sleep.route) {
                SleepScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // Biomarker
            composable(Screen.Biomarker.route) {
                BiomarkerScreen(
                    onNavigateToProfile = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(Screen.Dashboard.route)
                        }
                    }
                )
            }

            // Analytics
            composable(Screen.Analytics.route) {
                AnalyticsScreen()
            }

            // Profile
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) },
                    onNavigateToBiomarkers = { navController.navigate(Screen.Biomarker.route) },
                    onNavigateToHydration = { navController.navigate(Screen.Hydration.route) }
                )
            }

            // Settings
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onDeleteAccount = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Notification
            composable(Screen.Notification.route) {
                com.deepholistics.deepvitals.presentation.notifications.NotificationScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
