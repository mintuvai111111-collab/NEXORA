package com.nexoraradar.ai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.nexoraradar.ai.domain.model.SupportedMarkets
import com.nexoraradar.ai.service.FloatingRadarOverlayService
import com.nexoraradar.ai.ui.screens.AboutScreen
import com.nexoraradar.ai.ui.screens.AnalysisHistoryScreen
import com.nexoraradar.ai.ui.screens.ChartScreen
import com.nexoraradar.ai.ui.screens.DashboardScreen
import com.nexoraradar.ai.ui.screens.DataProviderSettingsScreen
import com.nexoraradar.ai.ui.screens.FloatingBotSettingsScreen
import com.nexoraradar.ai.ui.screens.MarketSessionClockScreen
import com.nexoraradar.ai.ui.screens.MultiTimeframeScreen
import com.nexoraradar.ai.ui.screens.NotificationSettingsScreen
import com.nexoraradar.ai.ui.screens.OnboardingScreen
import com.nexoraradar.ai.ui.screens.PrivacyPolicyScreen
import com.nexoraradar.ai.ui.screens.SecuritySettingsScreen
import com.nexoraradar.ai.ui.screens.SplashScreen
import com.nexoraradar.ai.ui.screens.TechnicalAnalysisScreen
import com.nexoraradar.ai.ui.screens.WatchlistScreen
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.NavySurface
import com.nexoraradar.ai.ui.theme.NexoraRadarTheme
import com.nexoraradar.ai.ui.theme.ObsidianBg
import com.nexoraradar.ai.ui.viewmodel.AppRoute
import com.nexoraradar.ai.ui.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            NexoraRadarTheme {
                val route by viewModel.currentRoute.collectAsState()
                val settings by viewModel.settings.collectAsState()
                val radarState by viewModel.radarState.collectAsState()
                val analysis by viewModel.analysisResult.collectAsState()
                val candles by viewModel.candles.collectAsState()
                val watchlist by viewModel.watchlist.collectAsState()
                val history by viewModel.history.collectAsState()
                val clock by viewModel.sessionClock.collectAsState()
                val hasApiKey by viewModel.hasApiKey.collectAsState()

                if (route == AppRoute.SPLASH) {
                    SplashScreen()
                } else if (route == AppRoute.ONBOARDING) {
                    OnboardingScreen(
                        language = settings.language,
                        onComplete = viewModel::completeOnboarding
                    )
                } else {
                    val isRootTab = route in setOf(
                        AppRoute.DASHBOARD,
                        AppRoute.CHART,
                        AppRoute.TECHNICAL_ANALYSIS,
                        AppRoute.SESSION_CLOCK
                    )
                    Scaffold(
                        containerColor = ObsidianBg,
                        topBar = {
                            if (!isRootTab) {
                                TopAppBar(
                                    title = { Text(route.name.replace('_', ' '), color = Color.White) },
                                    navigationIcon = {
                                        IconButton(onClick = { viewModel.navigate(AppRoute.DASHBOARD) }) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CyanGlow)
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(containerColor = NavySurface)
                                )
                            }
                        },
                        bottomBar = {
                            NavigationBar(containerColor = NavySurface) {
                                NavigationBarItem(
                                    selected = route == AppRoute.DASHBOARD,
                                    onClick = { viewModel.navigate(AppRoute.DASHBOARD) },
                                    icon = { Icon(Icons.Default.Dashboard, null) },
                                    label = { Text("Radar") }
                                )
                                NavigationBarItem(
                                    selected = route == AppRoute.CHART,
                                    onClick = { viewModel.navigate(AppRoute.CHART) },
                                    icon = { Icon(Icons.Default.CandlestickChart, null) },
                                    label = { Text("Chart") }
                                )
                                NavigationBarItem(
                                    selected = route == AppRoute.TECHNICAL_ANALYSIS,
                                    onClick = { viewModel.navigate(AppRoute.TECHNICAL_ANALYSIS) },
                                    icon = { Icon(Icons.Default.Analytics, null) },
                                    label = { Text("Analysis") }
                                )
                                NavigationBarItem(
                                    selected = route == AppRoute.SESSION_CLOCK,
                                    onClick = { viewModel.navigate(AppRoute.SESSION_CLOCK) },
                                    icon = { Icon(Icons.Default.Schedule, null) },
                                    label = { Text("Sessions") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (route) {
                                AppRoute.DASHBOARD -> DashboardScreen(
                                    settings = settings,
                                    radarState = radarState,
                                    analysis = analysis,
                                    sessionClock = clock,
                                    onRefresh = { viewModel.refreshAnalysis() },
                                    onSelectTimeframe = { tf ->
                                        val pair = SupportedMarkets.defaultPairs.first { it.symbol == settings.selectedSymbol }
                                        viewModel.selectMarket(pair, tf)
                                    },
                                    onNavigate = viewModel::navigate
                                )
                                AppRoute.WATCHLIST -> WatchlistScreen(
                                    watchlist = watchlist,
                                    selectedSymbol = settings.selectedSymbol,
                                    selectedTimeframe = settings.selectedTimeframe,
                                    onSelectPair = { pair ->
                                        viewModel.selectMarket(pair, settings.selectedTimeframe)
                                        viewModel.navigate(AppRoute.DASHBOARD)
                                    },
                                    onToggleWatchlist = viewModel::toggleWatchlist
                                )
                                AppRoute.CHART -> ChartScreen(
                                    symbol = settings.selectedSymbol,
                                    timeframe = settings.selectedTimeframe,
                                    candles = candles,
                                    analysis = analysis
                                )
                                AppRoute.TECHNICAL_ANALYSIS -> TechnicalAnalysisScreen(
                                    analysis = analysis,
                                    language = settings.language
                                )
                                AppRoute.MULTI_TIMEFRAME -> MultiTimeframeScreen(
                                    analysis = analysis,
                                    language = settings.language
                                )
                                AppRoute.FLOATING_SETTINGS -> FloatingBotSettingsScreen(
                                    settings = settings,
                                    onToggleService = { enabled -> viewModel.setFloatingEnabled(this@MainActivity, enabled) },
                                    onUpdateControls = viewModel::updateFloatingControls
                                )
                                AppRoute.HISTORY -> AnalysisHistoryScreen(
                                    history = history,
                                    onClear = viewModel::clearHistory
                                )
                                AppRoute.SESSION_CLOCK -> MarketSessionClockScreen(
                                    clock = clock,
                                    language = settings.language
                                )
                                AppRoute.DATA_PROVIDER -> DataProviderSettingsScreen(
                                    settings = settings,
                                    hasApiKey = hasApiKey,
                                    onSelectProvider = viewModel::setProvider,
                                    onSaveApiKey = viewModel::saveApiKey,
                                    onClearApiKey = viewModel::clearApiKey
                                )
                                AppRoute.SECURITY -> SecuritySettingsScreen(
                                    settings = settings,
                                    hasApiKey = hasApiKey,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSetStrictTls = viewModel::setStrictTls
                                )
                                AppRoute.NOTIFICATIONS -> NotificationSettingsScreen(
                                    settings = settings,
                                    onUpdate = viewModel::updateNotificationPrefs
                                )
                                AppRoute.PRIVACY_POLICY -> PrivacyPolicyScreen()
                                AppRoute.ABOUT -> AboutScreen()
                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(FloatingRadarOverlayService.EXTRA_OPEN_ANALYSIS, false) == true) {
            viewModel.navigate(AppRoute.TECHNICAL_ANALYSIS)
        }
    }
}
