package com.example.techfixer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState

@Composable
fun BottomNavigationBar(navController: NavController) {
    val items = listOf(
        BottomNavItem("Mapa", "home?centerLat={service.latitude}&centerLon={service.longitude}", Icons.Default.Place),
        BottomNavItem("Servisi", "services", Icons.Default.Build),
        BottomNavItem("Rang lista", "leaderboard", Icons.Default.Menu),
        BottomNavItem("Profil", "profile", Icons.Default.AccountCircle)
    )

    NavigationBar {
        val currentDestination = navController.currentBackStackEntryAsState().value?.destination
        items.forEach { item ->
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.title) },
                label = { Text(item.title) },
                selected = currentDestination?.route == item.route,
                onClick = {
                    navController.navigate(item.route) {

                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }
    }
}
data class BottomNavItem(
    val title: String,
    val route: String,
    val icon: ImageVector
)