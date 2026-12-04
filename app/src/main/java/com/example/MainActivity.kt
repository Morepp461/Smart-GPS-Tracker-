package com.example

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.components.LiquidGlassNavigationBar
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeTrackingScreen
import com.example.ui.screens.JourneyComparisonScreen
import com.example.ui.screens.JourneyDetailScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.theme.SmartGpsTrackerTheme
import com.example.ui.viewmodel.HistoryStatisticsViewModel
import com.example.ui.viewmodel.MainTrackingViewModel
import com.example.util.Formatters
import com.example.util.LocaleHelper
import kotlinx.serialization.Serializable

@Serializable
object HomeRoute

@Serializable
object HistoryRoute

@Serializable
object StatisticsRoute

@Serializable
object SettingsRoute

@Serializable
data class JourneyDetailRoute(val journeyId: Long)

@Serializable
data class JourneyComparisonRoute(val firstId: Long, val secondId: Long)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartGpsTrackerRoot()
        }
    }
}

@Composable
fun SmartGpsTrackerRoot(
    mainViewModel: MainTrackingViewModel = viewModel(),
    historyViewModel: HistoryStatisticsViewModel = viewModel()
) {
    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val trackingState by mainViewModel.trackingState.collectAsStateWithLifecycle()
    val interrupted by mainViewModel.interruptedSession.collectAsStateWithLifecycle()
    val ttsStatus by mainViewModel.ttsEngineStatus.collectAsStateWithLifecycle()

    val filteredJourneys by historyViewModel.filteredJourneys.collectAsStateWithLifecycle()
    val allCompletedJourneys by historyViewModel.completedJourneys.collectAsStateWithLifecycle()
    val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()
    val filterMode by historyViewModel.filterMode.collectAsStateWithLifecycle()
    val aggregateStats by historyViewModel.aggregateStatistics.collectAsStateWithLifecycle()

    val baseContext = LocalContext.current
    val localizedContext = remember(baseContext, preferences.language) {
        LocaleHelper.localizedContext(baseContext, preferences.language)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides localizedContext.resources.configuration
    ) {
        SmartGpsTrackerTheme(themeMode = preferences.themeMode) {
            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination

            val isTopLevel = currentDestination?.let { dest ->
                dest.hasRoute<HomeRoute>() ||
                    dest.hasRoute<HistoryRoute>() ||
                    dest.hasRoute<StatisticsRoute>() ||
                    dest.hasRoute<SettingsRoute>()
            } ?: true

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                val navigateTopLevel: (Any) -> Unit = { route ->
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (isTopLevel && !useNavRail) {
                            LiquidGlassNavigationBar {
                                NavigationBarItem(
                                    selected = currentDestination?.hasRoute<HomeRoute>() == true,
                                    onClick = { navigateTopLevel(HomeRoute) },
                                    icon = {
                                        Icon(
                                            if (currentDestination?.hasRoute<HomeRoute>() == true) Icons.Filled.MyLocation else Icons.Outlined.MyLocation,
                                            contentDescription = stringResource(R.string.nav_home)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_home)) },
                                    modifier = Modifier.testTag("nav_home")
                                )
                                NavigationBarItem(
                                    selected = currentDestination?.hasRoute<HistoryRoute>() == true,
                                    onClick = { navigateTopLevel(HistoryRoute) },
                                    icon = {
                                        Icon(
                                            if (currentDestination?.hasRoute<HistoryRoute>() == true) Icons.Filled.History else Icons.Outlined.History,
                                            contentDescription = stringResource(R.string.nav_history)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_history)) },
                                    modifier = Modifier.testTag("nav_history")
                                )
                                NavigationBarItem(
                                    selected = currentDestination?.hasRoute<StatisticsRoute>() == true,
                                    onClick = { navigateTopLevel(StatisticsRoute) },
                                    icon = {
                                        Icon(
                                            if (currentDestination?.hasRoute<StatisticsRoute>() == true) Icons.Filled.BarChart else Icons.Outlined.BarChart,
                                            contentDescription = stringResource(R.string.nav_statistics)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_statistics)) },
                                    modifier = Modifier.testTag("nav_statistics")
                                )
                                NavigationBarItem(
                                    selected = currentDestination?.hasRoute<SettingsRoute>() == true,
                                    onClick = { navigateTopLevel(SettingsRoute) },
                                    icon = {
                                        Icon(
                                            if (currentDestination?.hasRoute<SettingsRoute>() == true) Icons.Filled.Settings else Icons.Outlined.Settings,
                                            contentDescription = stringResource(R.string.nav_settings)
                                        )
                                    },
                                    label = { Text(stringResource(R.string.nav_settings)) },
                                    modifier = Modifier.testTag("nav_settings")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.background,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.045f),
                                        MaterialTheme.colorScheme.background
                                    )
                                )
                            )
                    ) {
                        if (isTopLevel && useNavRail) {
                            NavigationRail {
                                NavigationRailItem(
                                    selected = currentDestination?.hasRoute<HomeRoute>() == true,
                                    onClick = { navigateTopLevel(HomeRoute) },
                                    icon = { Icon(Icons.Filled.MyLocation, contentDescription = stringResource(R.string.nav_home)) },
                                    label = { Text(stringResource(R.string.nav_home)) }
                                )
                                NavigationRailItem(
                                    selected = currentDestination?.hasRoute<HistoryRoute>() == true,
                                    onClick = { navigateTopLevel(HistoryRoute) },
                                    icon = { Icon(Icons.Filled.History, contentDescription = stringResource(R.string.nav_history)) },
                                    label = { Text(stringResource(R.string.nav_history)) }
                                )
                                NavigationRailItem(
                                    selected = currentDestination?.hasRoute<StatisticsRoute>() == true,
                                    onClick = { navigateTopLevel(StatisticsRoute) },
                                    icon = { Icon(Icons.Filled.BarChart, contentDescription = stringResource(R.string.nav_statistics)) },
                                    label = { Text(stringResource(R.string.nav_statistics)) }
                                )
                                NavigationRailItem(
                                    selected = currentDestination?.hasRoute<SettingsRoute>() == true,
                                    onClick = { navigateTopLevel(SettingsRoute) },
                                    icon = { Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.nav_settings)) },
                                    label = { Text(stringResource(R.string.nav_settings)) }
                                )
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = HomeRoute,
                            modifier = Modifier.weight(1f)
                        ) {
                            composable<HomeRoute> {
                                HomeTrackingScreen(
                                    trackingState = trackingState,
                                    onStartJourney = { title, mode, custom ->
                                        mainViewModel.startJourney(title, mode, custom)
                                    },
                                    onPause = { mainViewModel.pauseManual() },
                                    onResume = { mainViewModel.resumeTracking() },
                                    onStopConfirmed = {
                                        mainViewModel.stopAndSaveJourney { completedId ->
                                            if (completedId != null) {
                                                // Optionally remain on Home or open Details
                                            }
                                        }
                                    },
                                    onSwitchMode = { mode, custom ->
                                        mainViewModel.switchTransportMode(mode, custom)
                                    }
                                )
                            }

                            composable<HistoryRoute> {
                                HistoryScreen(
                                    journeys = filteredJourneys,
                                    searchQuery = searchQuery,
                                    filterMode = filterMode,
                                    language = preferences.language,
                                    onSearchChange = historyViewModel::setSearchQuery,
                                    onFilterModeChange = historyViewModel::setFilterMode,
                                    onJourneyClick = { id ->
                                        navController.navigate(JourneyDetailRoute(id))
                                    },
                                    onCompareJourneys = { id1, id2 ->
                                        navController.navigate(JourneyComparisonRoute(id1, id2))
                                    }
                                )
                            }

                            composable<StatisticsRoute> {
                                StatisticsScreen(
                                    stats = aggregateStats,
                                    journeys = allCompletedJourneys
                                )
                            }

                            composable<SettingsRoute> {
                                SettingsScreen(
                                    preferences = preferences,
                                    ttsStatus = ttsStatus,
                                    onLanguageChange = mainViewModel::setLanguage,
                                    onThemeChange = mainViewModel::setThemeMode,
                                    onGpsProfileChange = mainViewModel::setGpsProfile,
                                    onNotificationIntervalChange = mainViewModel::setNotificationInterval,
                                    onAutoPauseChange = mainViewModel::setAutoPauseEnabled,
                                    onAutoResumeChange = mainViewModel::setAutoResumeEnabled,
                                    onTtsEnabledChange = mainViewModel::setTtsEnabled,
                                    onTtsLanguageChange = mainViewModel::setTtsLanguage,
                                    onTtsSpeakDurationChange = mainViewModel::setTtsSpeakDuration,
                                    onTtsSpeakDistanceChange = mainViewModel::setTtsSpeakDistance,
                                    onTtsSpeakCurrentSpeedChange = mainViewModel::setTtsSpeakCurrentSpeed,
                                    onTtsSpeakAvgSpeedChange = mainViewModel::setTtsSpeakAverageSpeed,
                                    onTtsSpeakOnPauseChange = mainViewModel::setTtsSpeakOnPause,
                                    onTestVoice = mainViewModel::testTtsVoice,
                                    onDeleteAllData = mainViewModel::deleteAllData
                                )
                            }

                            composable<JourneyDetailRoute> { entry ->
                                val route: JourneyDetailRoute = entry.toRoute()
                                val journey by historyViewModel.observeJourney(route.journeyId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val samples by historyViewModel.observeSamples(route.journeyId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                val segments by historyViewModel.observeSegments(route.journeyId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())

                                JourneyDetailScreen(
                                    journey = journey,
                                    samples = samples,
                                    segments = segments,
                                    language = preferences.language,
                                    onBack = { navController.popBackStack() },
                                    onRename = { newName -> historyViewModel.renameJourney(route.journeyId, newName) },
                                    onUpdateNotes = { notes -> historyViewModel.updateNotes(route.journeyId, notes) },
                                    onDelete = {
                                        historyViewModel.deleteJourney(route.journeyId) {
                                            navController.popBackStack()
                                        }
                                    },
                                    onExportGpx = { uri, cb -> historyViewModel.exportGpxToUri(route.journeyId, uri, cb) },
                                    onExportCsv = { uri, cb -> historyViewModel.exportCsvToUri(route.journeyId, uri, cb) },
                                    onExportPdf = { uri, cb ->
                                        historyViewModel.exportPdfToUri(route.journeyId, uri, preferences.language, cb)
                                    },
                                    onShareImage = {
                                        historyViewModel.shareJourneyImage(route.journeyId, preferences.language) { error ->
                                            Toast.makeText(
                                                localizedContext,
                                                localizedContext.getString(
                                                    R.string.export_error,
                                                    error.message ?: ""
                                                ),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    },
                                    onShareSummaryText = {
                                        historyViewModel.shareJourneySummaryText(route.journeyId, preferences.language)
                                    }
                                )
                            }

                            composable<JourneyComparisonRoute> { entry ->
                                val route: JourneyComparisonRoute = entry.toRoute()
                                val first by historyViewModel.observeJourney(route.firstId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val second by historyViewModel.observeJourney(route.secondId)
                                    .collectAsStateWithLifecycle(initialValue = null)
                                val firstSegments by historyViewModel.observeSegments(route.firstId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())
                                val secondSegments by historyViewModel.observeSegments(route.secondId)
                                    .collectAsStateWithLifecycle(initialValue = emptyList())

                                JourneyComparisonScreen(
                                    first = first,
                                    second = second,
                                    firstSegments = firstSegments,
                                    secondSegments = secondSegments,
                                    language = preferences.language,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }

            // Interrupted Session Recovery Dialog
            val pendingRecovery = interrupted
            if (pendingRecovery != null && !trackingState.isActive) {
                val j = pendingRecovery.journey
                val canRecover = trackingState.hasLocationPermission && trackingState.isLocationEnabled
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text(stringResource(R.string.recovery_title)) },
                    text = {
                        Column {
                            Text(stringResource(R.string.recovery_message))
                            if (!canRecover || trackingState.errorMessageResId != null) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = trackingState.errorMessageResId?.let { stringResource(it) }
                                        ?: stringResource(R.string.recovery_requires_location),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = j.name,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "${Formatters.formatDistanceKm(j.totalDistanceMeters)} • ${Formatters.formatDurationHms(j.totalDurationMs)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                    confirmButton = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.End
                        ) {
                            Button(
                                onClick = { mainViewModel.recoverInterrupted() },
                                enabled = canRecover,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_recover_button")
                            ) {
                                Text(stringResource(R.string.recovery_recover))
                            }
                            if (!canRecover) {
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(
                                    onClick = {
                                        val settingsIntent = if (!trackingState.hasLocationPermission) {
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.parse("package:${baseContext.packageName}")
                                            )
                                        } else {
                                            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                                        }
                                        runCatching { baseContext.startActivity(settingsIntent) }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.open_settings))
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { mainViewModel.finishInterrupted() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("recovery_finish_button")
                            ) {
                                Text(stringResource(R.string.recovery_finish))
                            }
                            TextButton(
                                onClick = { mainViewModel.discardInterrupted() },
                                modifier = Modifier.testTag("recovery_discard_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.recovery_discard),
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                )
            }
        }
    }
}
