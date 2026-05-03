package com.hiringintelligence.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.hiringintelligence.app.core.datastore.UserPreferences
import com.hiringintelligence.app.navigation.AppNavGraph
import com.hiringintelligence.app.navigation.Routes
import com.hiringintelligence.app.shared.components.LoadingScreen
import com.hiringintelligence.app.ui.theme.HiringIntelligenceTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Single Activity for the entire app.
 * Reads token + role from DataStore to determine initial navigation destination.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferences: UserPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            HiringIntelligenceTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    var startDestination by remember { mutableStateOf<String?>(null) }
                    val coroutineScope = rememberCoroutineScope()

                    // Determine start destination based on stored auth state (async)
                    LaunchedEffect(Unit) {
                        val token = userPreferences.getToken()
                        val role = userPreferences.getRole()

                        startDestination = when {
                            token.isNullOrEmpty() -> Routes.AuthGraph.route
                            role == "Recruiter" -> Routes.RecruiterGraph.route
                            role == "Applicant" -> Routes.ApplicantGraph.route
                            else -> Routes.AuthGraph.route
                        }
                    }

                    // Show loading while determining start destination
                    if (startDestination == null) {
                        LoadingScreen(message = "Loading...")
                    } else {
                        AppNavGraph(
                            navController = navController,
                            startDestination = startDestination!!,
                            onLogout = {
                                coroutineScope.launch {
                                    userPreferences.clearAll()
                                }
                                navController.navigate(Routes.AuthGraph.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
