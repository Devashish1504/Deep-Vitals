package com.deepholistics.deepvitals.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Onboarding : Screen("onboarding")
    object Login : Screen("login")
    object Signup : Screen("signup")
    object ForgotPassword : Screen("forgot_password")
    object Dashboard : Screen("dashboard")
    object AIChat : Screen("ai_chat")
    object Activity : Screen("activity")
    object Nutrition : Screen("nutrition")
    object Hydration : Screen("hydration")
    object Sleep : Screen("sleep")
    object Biomarker : Screen("biomarker")
    object Analytics : Screen("analytics")
    object Profile : Screen("profile")
    object Settings : Screen("settings")
    object Notification : Screen("notification")
}
