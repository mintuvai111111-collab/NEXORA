package com.nexoraradar.ai.ui.viewmodel

import android.app.Application
import android.content.Context
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexoraradar.ai.NexoraApplication
import com.nexoraradar.ai.data.local.AnalysisHistoryEntity
import com.nexoraradar.ai.data.local.UserSettings
import com.nexoraradar.ai.data.local.WatchlistEntity
import com.nexoraradar.ai.domain.engine.ForexSessionClock
import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.AppLanguage
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.ForexPair
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.domain.model.SessionClockState
import com.nexoraradar.ai.domain.model.SupportedMarkets
import com.nexoraradar.ai.domain.model.Timeframe
import com.nexoraradar.ai.service.FloatingRadarOverlayService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppRoute {
    SPLASH,
    ONBOARDING,
    DASHBOARD,
    WATCHLIST,
    CHART,
    TECHNICAL_ANALYSIS,
    MULTI_TIMEFRAME,
    FLOATING_SETTINGS,
    HISTORY,
    SESSION_CLOCK,
    DATA_PROVIDER,
    SECURITY,
    NOTIFICATIONS,
    PRIVACY_POLICY,
    ABOUT
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NexoraApplication
    private val repo = app.container.repository
    private val prefs = app.container.preferencesRepository
    private val crypto = app.container.cryptoManager

    val settings: StateFlow<UserSettings> = prefs.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserSettings()
    )

    val watchlist: StateFlow<List<WatchlistEntity>> = repo.observeWatchlist().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val history: StateFlow<List<AnalysisHistoryEntity>> = repo.observeHistory().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _currentRoute = MutableStateFlow(AppRoute.SPLASH)
    val currentRoute: StateFlow<AppRoute> = _currentRoute.asStateFlow()

    private val _radarState = MutableStateFlow(RadarState.IDLE)
    val radarState: StateFlow<RadarState> = _radarState.asStateFlow()

    private val _analysisResult = MutableStateFlow<AnalysisResult?>(null)
    val analysisResult: StateFlow<AnalysisResult?> = _analysisResult.asStateFlow()

    private val _candles = MutableStateFlow<List<Candle>>(emptyList())
    val candles: StateFlow<List<Candle>> = _candles.asStateFlow()

    private val _sessionClock = MutableStateFlow(ForexSessionClock.evaluate())
    val sessionClock: StateFlow<SessionClockState> = _sessionClock.asStateFlow()

    private val _hasApiKey = MutableStateFlow(crypto.hasApiKey())
    val hasApiKey: StateFlow<Boolean> = _hasApiKey.asStateFlow()

    init {
        viewModelScope.launch {
            repo.ensureDefaultWatchlist()
            val initialSettings = prefs.settingsFlow.first()
            delay(1100)
            _currentRoute.value = if (initialSettings.onboardingCompleted) AppRoute.DASHBOARD else AppRoute.ONBOARDING
            refreshAnalysis()
        }

        viewModelScope.launch {
            repo.analysisFlow.collectLatest { result ->
                _analysisResult.value = result
                _radarState.value = result.radarState
                repo.recordResult(result)
            }
        }

        viewModelScope.launch {
            while (true) {
                val lastTs = _analysisResult.value?.marketDataTimestampMs ?: System.currentTimeMillis()
                _sessionClock.value = ForexSessionClock.evaluate(lastMarketDataTimestampMs = lastTs)
                delay(1000)
            }
        }
    }

    fun navigate(route: AppRoute) {
        _currentRoute.value = route
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefs.completeOnboarding()
            _currentRoute.value = AppRoute.DASHBOARD
        }
    }

    fun selectMarket(pair: ForexPair, timeframe: Timeframe) {
        viewModelScope.launch {
            prefs.setSelectedMarket(pair.symbol, timeframe)
            refreshAnalysis(pair, timeframe)
        }
    }

    fun refreshAnalysis(
        pairOverride: ForexPair? = null,
        tfOverride: Timeframe? = null
    ) {
        viewModelScope.launch {
            val s = settings.value
            val pair = pairOverride ?: SupportedMarkets.defaultPairs.firstOrNull { it.symbol == s.selectedSymbol }
                ?: SupportedMarkets.defaultPairs.first()
            val tf = tfOverride ?: s.selectedTimeframe

            _radarState.value = RadarState.ANALYZING
            val packet = repo.refreshMarketAndAnalyze(pair, tf, s.providerId)
            _candles.value = packet.candles
            if (!packet.hasValidData && packet.candles.isEmpty()) {
                _radarState.value = RadarState.DATA_UNAVAILABLE
            }
        }
    }

    fun toggleWatchlist(symbol: String) {
        viewModelScope.launch {
            val saved = watchlist.value.any { it.symbol == symbol }
            repo.toggleWatchlist(symbol, saved)
        }
    }

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { prefs.setLanguage(lang) }
    }

    fun setProvider(providerId: String) {
        viewModelScope.launch {
            prefs.setProvider(providerId)
            refreshAnalysis()
        }
    }

    fun saveApiKey(rawKey: String) {
        crypto.saveApiKey(rawKey)
        _hasApiKey.value = crypto.hasApiKey()
    }

    fun clearApiKey() {
        crypto.clearApiKey()
        _hasApiKey.value = false
    }

    fun setFloatingEnabled(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !Settings.canDrawOverlays(context)) return@launch
            prefs.updateFloatingState(enabled = enabled, hidden = false, minimized = false)
            if (enabled) {
                FloatingRadarOverlayService.start(context)
            } else {
                FloatingRadarOverlayService.stop(context)
            }
        }
    }

    fun updateFloatingControls(locked: Boolean? = null, minimized: Boolean? = null, hidden: Boolean? = null, opacity: Int? = null) {
        viewModelScope.launch {
            prefs.updateFloatingState(locked = locked, minimized = minimized, hidden = hidden, opacityPct = opacity)
        }
    }

    fun updateNotificationPrefs(enabled: Boolean, highVol: Boolean, signalChange: Boolean) {
        viewModelScope.launch { prefs.updateNotificationSettings(enabled, highVol, signalChange) }
    }

    fun setStrictTls(enabled: Boolean) {
        viewModelScope.launch { prefs.setStrictTls(enabled) }
    }

    fun clearHistory() {
        viewModelScope.launch { repo.clearHistory() }
    }
}
