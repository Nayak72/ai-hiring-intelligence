package com.hiringintelligence.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.hiringintelligence.app.auth.AuthViewModel
import com.hiringintelligence.app.auth.screens.LoginScreen
import com.hiringintelligence.app.auth.screens.RegisterScreen
import com.hiringintelligence.app.recruiter.screens.*
import com.hiringintelligence.app.applicant.screens.*
import com.hiringintelligence.app.shared.screens.ProfileScreen

/**
 * Bottom nav item data class for tab bars.
 */
data class BottomNavItem(
    val label: String,
    val icon: ImageVector,
    val route: String
)

/**
 * Main NavGraph composable with role-based routing.
 * Contains three nested graphs: auth, recruiter, applicant.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController,
    startDestination: String,
    onLogout: () -> Unit
) {
    // Determine if bottom bar should be shown
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val parentRoute = navBackStackEntry?.destination?.parent?.route

    val isInAuthGraph = parentRoute == Routes.AuthGraph.route || currentRoute in listOf(Routes.Login.route, Routes.Register.route)
    val isRecruiterGraph = parentRoute == Routes.RecruiterGraph.route
    val isApplicantGraph = parentRoute == Routes.ApplicantGraph.route

    val recruiterTabs = listOf(
        BottomNavItem("Jobs", Icons.Default.Work, Routes.JobList.route),
        BottomNavItem("Analytics", Icons.Default.Analytics, Routes.Analytics.route),
        BottomNavItem("Profile", Icons.Default.Person, Routes.RecruiterProfile.route)
    )

    val applicantTabs = listOf(
        BottomNavItem("Browse", Icons.Default.Search, Routes.JobBrowse.route),
        BottomNavItem("Resume", Icons.Default.Description, Routes.MyResume.route),
        BottomNavItem("Applications", Icons.Default.Assignment, Routes.MyApplications.route),
        BottomNavItem("Profile", Icons.Default.Person, Routes.ApplicantProfile.route)
    )

    val showBottomBar = !isInAuthGraph
    val bottomTabs = when {
        isRecruiterGraph -> recruiterTabs
        isApplicantGraph -> applicantTabs
        else -> emptyList()
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar && bottomTabs.isNotEmpty()) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = NavigationBarDefaults.Elevation
                ) {
                    bottomTabs.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    val startRoute = navController.currentBackStackEntry?.destination?.parent?.startDestinationRoute 
                                        ?: navController.graph.findStartDestination().route
                                    if (startRoute != null) {
                                        popUpTo(startRoute) {
                                            saveState = true
                                        }
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            // ─── Auth Graph ───────────────────────────────
            navigation(
                startDestination = Routes.Login.route,
                route = Routes.AuthGraph.route
            ) {
                composable(Routes.Login.route) {
                    val viewModel: AuthViewModel = hiltViewModel()
                    LoginScreen(
                        viewModel = viewModel,
                        onLoginSuccess = { role ->
                            val dest = if (role == "Recruiter") Routes.RecruiterGraph.route
                            else Routes.ApplicantGraph.route
                            navController.navigate(dest) {
                                popUpTo(Routes.AuthGraph.route) { inclusive = true }
                            }
                        },
                        onNavigateToRegister = {
                            navController.navigate(Routes.Register.route)
                        }
                    )
                }
                composable(Routes.Register.route) {
                    val viewModel: AuthViewModel = hiltViewModel()
                    RegisterScreen(
                        viewModel = viewModel,
                        onRegisterSuccess = { role ->
                            val dest = if (role == "Recruiter") Routes.RecruiterGraph.route
                            else Routes.ApplicantGraph.route
                            navController.navigate(dest) {
                                popUpTo(Routes.AuthGraph.route) { inclusive = true }
                            }
                        },
                        onNavigateToLogin = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            // ─── Recruiter Graph ──────────────────────────
            navigation(
                startDestination = Routes.JobList.route,
                route = Routes.RecruiterGraph.route
            ) {
                composable(Routes.JobList.route) {
                    JobListScreen(
                        onJobClick = { jobId ->
                            navController.navigate(Routes.RecruiterJobDetail.createRoute(jobId))
                        },
                        onCreateJob = {
                            navController.navigate(Routes.CreateJob.route)
                        },
                        onLogout = onLogout
                    )
                }
                composable(Routes.CreateJob.route) {
                    CreateEditJobScreen(
                        jobId = null,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.EditJob.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                    CreateEditJobScreen(
                        jobId = jobId,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }
                composable(
                    route = Routes.RecruiterJobDetail.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                    JobDetailScreen(
                        jobId = jobId,
                        onBack = { navController.popBackStack() },
                        onEditJob = { navController.navigate(Routes.EditJob.createRoute(jobId)) },
                        onCandidateClick = { appId ->
                            navController.navigate(Routes.CandidateDetail.createRoute(appId, jobId))
                        }
                    )
                }
                composable(
                    route = Routes.CandidateDetail.route,
                    arguments = listOf(
                        navArgument("applicationId") { type = NavType.StringType },
                        navArgument("jobId") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val applicationId = backStackEntry.arguments?.getString("applicationId") ?: ""
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                    CandidateDetailScreen(
                        applicationId = applicationId,
                        jobId = jobId,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Routes.Analytics.route) {
                    AnalyticsScreen()
                }
                composable(Routes.RecruiterProfile.route) {
                    ProfileScreen(onLogout = onLogout)
                }
            }

            // ─── Applicant Graph ──────────────────────────
            navigation(
                startDestination = Routes.JobBrowse.route,
                route = Routes.ApplicantGraph.route
            ) {
                composable(Routes.JobBrowse.route) {
                    JobBrowseScreen(
                        onJobClick = { jobId ->
                            navController.navigate(Routes.ApplicantJobDetail.createRoute(jobId))
                        }
                    )
                }
                composable(
                    route = Routes.ApplicantJobDetail.route,
                    arguments = listOf(navArgument("jobId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val jobId = backStackEntry.arguments?.getString("jobId") ?: ""
                    com.hiringintelligence.app.applicant.screens.JobDetailScreen(
                        jobId = jobId,
                        onBack = { navController.popBackStack() },
                        onNavigateToResume = {
                            navController.navigate(Routes.MyResume.route)
                        }
                    )
                }
                composable(Routes.MyResume.route) {
                    MyResumeScreen()
                }
                composable(Routes.MyApplications.route) {
                    MyApplicationsScreen(
                        onJobClick = { jobId ->
                            navController.navigate(Routes.ApplicantJobDetail.createRoute(jobId))
                        }
                    )
                }
                composable(Routes.ApplicantProfile.route) {
                    ProfileScreen(onLogout = onLogout)
                }
            }
        }
    }
}
