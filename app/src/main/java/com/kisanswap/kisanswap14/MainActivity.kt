package com.kisanswap.kisanswap14

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.navigation.compose.hiltViewModel
import com.kisanswap.kisanswap14.ui.screens.*
import com.kisanswap.kisanswap14.ui.theme.KisanSwap14Theme
import com.kisanswap.kisanswap14.ui.viewmodel.HomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

sealed class Screen(val route: String, val labelResId: Int, val icon: ImageVector) {
    object Home : Screen("home", R.string.nav_home, Icons.Default.Home)
    object Prediction : Screen("prediction", R.string.scan_tab_prediction, Icons.Default.BatchPrediction)
    object Scan : Screen("scan", R.string.nav_scan, Icons.Default.CameraAlt)
    object Profile : Screen("profile", R.string.nav_profile, Icons.Default.AccountCircle)
    object Calculator : Screen("calculator", R.string.calc_title, Icons.Default.Calculate)
}

fun Context.updateLocale(languageCode: String) {
    val locale = Locale(languageCode)
    Locale.setDefault(locale)
    val config = resources.configuration
    config.setLocale(locale)
    
    // Create localized context
    val localizedContext = createConfigurationContext(config)
    
    // Save to SharedPreferences so it persists
    val prefs = getSharedPreferences("settings", Context.MODE_PRIVATE)
    prefs.edit().putString("lang", languageCode).apply()
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val prefs = newBase.getSharedPreferences("settings", Context.MODE_PRIVATE)
        val lang = prefs.getString("lang", "kn") ?: "kn"
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KisanSwap14Theme {
                MainApp(onLanguageChange = { recreate() })
            }
        }
    }
}

@Composable
fun MainApp(onLanguageChange: () -> Unit) {
    var isLoggedIn by remember { mutableStateOf(false) }

    if (!isLoggedIn) {
        LoginScreen(
            onLoginSuccess = { isLoggedIn = true },
            onLanguageChange = onLanguageChange
        )
    } else {
        val navController = rememberNavController()
        val homeViewModel: HomeViewModel = hiltViewModel()
        val items = listOf(
            Screen.Home,
            Screen.Prediction,
            Screen.Scan,
            Screen.Profile
        )

        Scaffold(
            bottomBar = {
                NavigationBar {
                    val navBackStackEntry by navController.currentBackStackEntryAsState()
                    val currentDestination = navBackStackEntry?.destination
                    items.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = stringResource(screen.labelResId)) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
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
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable(Screen.Home.route) { HomeScreen(navController = navController, viewModel = homeViewModel) }
                composable(Screen.Prediction.route) { PredictionScreen(viewModel = homeViewModel) }
                composable(Screen.Scan.route) { ScanScreen(homeViewModel = homeViewModel) }
                composable(Screen.Calculator.route) { CalculatorScreen(navController = navController) }
                composable(Screen.Profile.route) { 
                    ProfileScreen(
                        viewModel = homeViewModel,
                        onLogout = { isLoggedIn = false }
                    ) 
                }
            }
        }
    }
}
