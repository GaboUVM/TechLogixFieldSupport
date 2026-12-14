package com.techlogix.fieldsupport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.techlogix.fieldsupport.ui.components.BottomNavTab
import com.techlogix.fieldsupport.ui.screens.HistoryScreen
import com.techlogix.fieldsupport.ui.screens.HomeScreen
import com.techlogix.fieldsupport.ui.screens.LoginScreen
import com.techlogix.fieldsupport.ui.screens.ProfileScreen
import com.techlogix.fieldsupport.ui.screens.ReportFormScreen
import com.techlogix.fieldsupport.ui.theme.TechLogixFieldSupportTheme
import com.techlogix.fieldsupport.ui.viewmodel.FieldSupportViewModel

private object AppRoutes {
    const val LOGIN = "login"
    const val HOME = "home"
    const val REPORT = "report"
    const val HISTORY = "history"
    const val PROFILE = "profile"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = (application as TechLogixApplication).repository

        setContent {
            val viewModel: FieldSupportViewModel = viewModel(
                factory = FieldSupportViewModel.provideFactory(repository)
            )
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            TechLogixFieldSupportTheme(darkTheme = isDarkMode) {
                TechLogixAppNavHost(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

@Composable
private fun TechLogixAppNavHost(
    viewModel: FieldSupportViewModel,
    isDarkMode: Boolean,
    navController: NavHostController = rememberNavController()
) {
    val userSession by viewModel.userSession.collectAsStateWithLifecycle()
    val assignedOrders by viewModel.assignedOrders.collectAsStateWithLifecycle()
    val filteredAssignedOrders by viewModel.filteredAssignedOrders.collectAsStateWithLifecycle()
    val completedOrders by viewModel.completedOrders.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val inProgressCount by viewModel.inProgressCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val reportTarget by viewModel.reportTarget.collectAsStateWithLifecycle()
    val isLoggingIn by viewModel.isLoggingIn.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val isAiGenerating by viewModel.isAiGenerating.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isSavingReport by viewModel.isSavingReport.collectAsStateWithLifecycle()
    val statusBannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()
    val localStorageLabel by viewModel.localStorageLabel.collectAsStateWithLifecycle()

    val startDestination = if (userSession.isLoggedIn) AppRoutes.HOME else AppRoutes.LOGIN

    val navigateFromBottomBar: (BottomNavTab) -> Unit = { tab ->
        when (tab) {
            BottomNavTab.ORDERS -> {
                navController.navigate(AppRoutes.HOME) {
                    popUpTo(AppRoutes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
            BottomNavTab.REPORT -> {
                viewModel.selectNewReportTarget()
                navController.navigate(AppRoutes.REPORT) {
                    launchSingleTop = true
                }
            }
            BottomNavTab.HISTORY -> {
                navController.navigate(AppRoutes.HISTORY) {
                    popUpTo(AppRoutes.HOME) { inclusive = false }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(AppRoutes.LOGIN) {
            LoginScreen(
                isLoading = isLoggingIn,
                errorMessage = loginError,
                onClearError = viewModel::clearLoginError,
                onLoginClick = { email, password ->
                    viewModel.login(email, password) {
                        navController.navigate(AppRoutes.HOME) {
                            popUpTo(AppRoutes.LOGIN) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(AppRoutes.HOME) {
            HomeScreen(
                technicianName = userSession.name,
                searchQuery = searchQuery,
                totalOrdersCount = assignedOrders.size,
                inProgressCount = inProgressCount,
                orders = filteredAssignedOrders,
                pendingSyncCount = pendingSyncCount,
                isDarkTheme = isDarkMode,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onOrderClick = { order ->
                    viewModel.selectOrderForReport(order)
                    navController.navigate(AppRoutes.REPORT) {
                        launchSingleTop = true
                    }
                },
                onFabClick = {
                    viewModel.selectNewReportTarget()
                    navController.navigate(AppRoutes.REPORT) {
                        launchSingleTop = true
                    }
                },
                onProfileClick = {
                    navController.navigate(AppRoutes.PROFILE) {
                        launchSingleTop = true
                    }
                },
                onBottomNavClick = navigateFromBottomBar
            )
        }

        composable(AppRoutes.REPORT) {
            ReportFormScreen(
                target = reportTarget,
                availableOrders = assignedOrders,
                isAiGenerating = isAiGenerating,
                isSaving = isSavingReport,
                isDarkTheme = isDarkMode,
                onSelectOrder = viewModel::selectOrderForReport,
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(AppRoutes.HOME) {
                            launchSingleTop = true
                        }
                    }
                },
                onRequestAiAssist = { currentNotes, onResult ->
                    viewModel.requestAiDiagnosis(currentNotes, onResult)
                },
                onSubmitReport = { workDescription, aiSummary, photos, gps, hasSignature ->
                    viewModel.submitServiceReport(
                        workDescription = workDescription,
                        aiDiagnosisSummary = aiSummary,
                        photoLabels = photos,
                        gpsCoordinates = gps,
                        hasSignature = hasSignature
                    ) {
                        navController.navigate(AppRoutes.HISTORY) {
                            popUpTo(AppRoutes.HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(AppRoutes.HISTORY) {
            HistoryScreen(
                completedOrders = completedOrders,
                pendingSyncCount = pendingSyncCount,
                isSyncing = isSyncing,
                statusMessage = statusBannerMessage,
                isDarkTheme = isDarkMode,
                onSyncNowClick = viewModel::syncNow,
                onDeletePendingReport = viewModel::deletePendingReport,
                onDismissStatusMessage = viewModel::clearStatusBanner,
                onBottomNavClick = navigateFromBottomBar
            )
        }

        composable(AppRoutes.PROFILE) {
            ProfileScreen(
                session = userSession,
                isDarkTheme = isDarkMode,
                localStorageLabel = localStorageLabel,
                assignedCount = assignedOrders.size,
                completedCount = completedOrders.size,
                pendingSyncCount = pendingSyncCount,
                onRefreshStorage = viewModel::refreshStorageStats,
                onToggleDarkMode = viewModel::toggleDarkMode,
                onBackClick = { navController.popBackStack() },
                onLogoutClick = {
                    viewModel.logout {
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
    }
}
