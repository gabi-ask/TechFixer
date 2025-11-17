package com.example.techfixer

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.techfixer.pages.HomePage
import com.example.techfixer.pages.LeaderboardPage
import com.example.techfixer.pages.LoginPage
import com.example.techfixer.pages.ProfilePage
import com.example.techfixer.pages.ServicesPage
import com.example.techfixer.pages.SignupPage

@Composable
@androidx.annotation.RequiresPermission(allOf = [android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION])
fun MyAppNavigation(modifier: Modifier = Modifier, authViewModel: AuthViewModel,
                    navController: NavHostController = rememberNavController(),
                    initialLat: Double?,
                    initialLon: Double?) {


    NavHost(navController = navController, startDestination = "login", builder = {
        composable("login"){
            LoginPage(modifier, navController,authViewModel)
        }
        composable("signup"){
            SignupPage(modifier, navController,authViewModel)
        }
        composable(
            route = "home?centerLat={centerLat}&centerLon={centerLon}",
            arguments = listOf(
                navArgument("centerLat") {
                    type = NavType.FloatType
                    defaultValue = 0.0
                },
                navArgument("centerLon") {
                    type = NavType.FloatType
                    defaultValue = 0.0
                }
            )
        ) { backStackEntry ->
            val lat = backStackEntry.arguments?.getFloat("centerLat")
            val lon = backStackEntry.arguments?.getFloat("centerLon")
            val lat2 = lat?.toDouble()
            val lon2 = lon?.toDouble()
            HomePage(modifier, navController,authViewModel,initialLat,
                initialLon,lat2,lon2)
        }

        composable("services") { ServicesPage(modifier, navController,authViewModel) }
        composable("leaderboard") { LeaderboardPage(modifier, navController,authViewModel) }
        composable("profile") { ProfilePage(modifier, navController,authViewModel) }
    } )
}
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object ServiceList : Screen("service_list")
    object Map : Screen("map")
}
