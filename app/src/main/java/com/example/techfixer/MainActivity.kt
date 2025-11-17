package com.example.techfixer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.techfixer.ui.theme.TechFixerTheme

class MainActivity : ComponentActivity()
{
    private val _mapCenter = mutableStateOf<Pair<Double, Double>?>(null)
    val mapCenter = _mapCenter
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val authViewModel: AuthViewModel by viewModels()

        val extraLat = intent.getDoubleExtra("centerLat", Double.NaN)
        val extraLon = intent.getDoubleExtra("centerLon", Double.NaN)
        // Check location permission before setting content
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                100
            )
            return
        }

        setContent {
            TechFixerTheme {
                val navController = rememberNavController()
                val currentBackStackEntry = navController.currentBackStackEntryAsState().value
                val currentRoute = currentBackStackEntry?.destination?.route
                Scaffold(modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (currentRoute in listOf("home?centerLat={centerLat}&centerLon={centerLon}", "services", "leaderboard", "profile")) {
                            BottomNavigationBar(navController)
                        }
                    }
                    ) { innerPadding ->
                    MyAppNavigation(
                        modifier = Modifier.padding(innerPadding),
                        authViewModel = authViewModel,
                        navController = navController,
                        initialLat = mapCenter.value?.first,
                        initialLon = mapCenter.value?.second
                    )
                }
            }
        }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extraLat = intent.getDoubleExtra("centerLat", Double.NaN)
        val extraLon = intent.getDoubleExtra("centerLon", Double.NaN)
        if (!extraLat.isNaN() && !extraLon.isNaN()) {
            _mapCenter.value = extraLat to extraLon
        }
    }
}