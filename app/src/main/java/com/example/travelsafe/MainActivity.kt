package com.example.travelsafe

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.travelsafe.data.UserPreferences
import com.google.firebase.auth.FirebaseAuth
import com.example.travelsafe.ui.EmergencyContactsScreen
import com.example.travelsafe.ui.FakeCallScreen
import com.example.travelsafe.ui.HomeScreen
import com.example.travelsafe.ui.LoginScreen
import com.example.travelsafe.ui.RegistrationScreen
import com.example.travelsafe.ui.SettingsScreen
import com.example.travelsafe.ui.theme.TRAVELSAFETheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val userPrefs = remember { UserPreferences(context) }
            val isDarkMode by userPrefs.isDarkMode.collectAsState(initial = false)

            TRAVELSAFETheme(darkTheme = isDarkMode) {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    val auth = FirebaseAuth.getInstance()
    val startDestination = if (auth.currentUser != null) "home" else "login"

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(
                route = "login?loginId={loginId}",
                arguments = listOf(navArgument("loginId") { 
                    defaultValue = ""
                    type = NavType.StringType 
                })
            ) { backStackEntry ->
                val loginId = backStackEntry.arguments?.getString("loginId") ?: ""
                LoginScreen(navController = navController, initialLoginId = loginId)
            }
            composable("registration") {
                RegistrationScreen(navController = navController)
            }
            composable("home") {
                HomeScreen(navController = navController)
            }
            composable("emergency_contacts") {
                EmergencyContactsScreen(navController = navController)
            }
            composable("fake_call") {
                FakeCallScreen(navController = navController)
            }
            composable("settings") {
                SettingsScreen(navController = navController)
            }
        }
    }
}
