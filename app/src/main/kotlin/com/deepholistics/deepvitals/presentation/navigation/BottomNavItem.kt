package com.deepholistics.deepvitals.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Home : BottomNavItem(
        route = Screen.Dashboard.route,
        title = "Home",
        icon = Icons.Filled.Home
    )

    object Activity : BottomNavItem(
        route = Screen.Activity.route,
        title = "Activity",
        icon = Icons.Filled.DirectionsWalk
    )

    object Nutrition : BottomNavItem(
        route = Screen.Nutrition.route,
        title = "Nutrition",
        icon = Icons.Filled.Restaurant
    )

    object Analytics : BottomNavItem(
        route = Screen.Analytics.route,
        title = "Analytics",
        icon = Icons.Filled.Analytics
    )

    object Profile : BottomNavItem(
        route = Screen.Profile.route,
        title = "Profile",
        icon = Icons.Filled.Person
    )

    companion object {
        val items = listOf(Home, Activity, Nutrition, Analytics, Profile)
    }
}
