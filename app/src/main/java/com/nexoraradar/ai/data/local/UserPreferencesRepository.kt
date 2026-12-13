package com.nexoraradar.ai.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nexoraradar.ai.domain.model.AppLanguage
import com.nexoraradar.ai.domain.model.Timeframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nexoraDataStore by preferencesDataStore(name = "nexora_preferences")

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val selectedSymbol: String = "EUR/USD",
    val selectedTimeframe: Timeframe = Timeframe.M15,
    val floatingEnabled: Boolean = false,
    val floatingLocked: Boolean = false,
    val floatingMinimized: Boolean = false,
    val floatingHidden: Boolean = false,
    val floatingOpacityPct: Int = 92,
    val autoAnalyzeEnabled: Boolean = true,
    val providerId: String = "demo_educational",
    val notificationsEnabled: Boolean = true,
    val notifyOnHighVolatility: Boolean = true,
    val notifyOnSignalChange: Boolean = true,
    val strictTlsPinning: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE = stringPreferencesKey("language")
        val SYMBOL = stringPreferencesKey("selected_symbol")
        val TIMEFRAME = stringPreferencesKey("selected_timeframe")
        val FLOATING_ENABLED = booleanPreferencesKey("floating_enabled")
        val FLOATING_LOCKED = booleanPreferencesKey("floating_locked")
        val FLOATING_MINIMIZED = booleanPreferencesKey("floating_minimized")
        val FLOATING_HIDDEN = booleanPreferencesKey("floating_hidden")
        val FLOATING_OPACITY = intPreferencesKey("floating_opacity_pct")
        val AUTO_ANALYZE = booleanPreferencesKey("auto_analyze")
        val PROVIDER_ID = stringPreferencesKey("provider_id")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_VOLATILITY = booleanPreferencesKey("notify_volatility")
        val NOTIFY_SIGNAL = booleanPreferencesKey("notify_signal")
        val STRICT_TLS = booleanPreferencesKey("strict_tls")
    }

    val settingsFlow: Flow<UserSettings> = context.nexoraDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING] ?: false,
            language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH,
            selectedSymbol = prefs[Keys.SYMBOL] ?: "EUR/USD",
            selectedTimeframe = Timeframe.entries.firstOrNull { it.code == prefs[Keys.TIMEFRAME] } ?: Timeframe.M15,
            floatingEnabled = prefs[Keys.FLOATING_ENABLED] ?: false,
            floatingLocked = prefs[Keys.FLOATING_LOCKED] ?: false,
            floatingMinimized = prefs[Keys.FLOATING_MINIMIZED] ?: false,
            floatingHidden = prefs[Keys.FLOATING_HIDDEN] ?: false,
            floatingOpacityPct = prefs[Keys.FLOATING_OPACITY] ?: 92,
            autoAnalyzeEnabled = prefs[Keys.AUTO_ANALYZE] ?: true,
            providerId = prefs[Keys.PROVIDER_ID] ?: "demo_educational",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            notifyOnHighVolatility = prefs[Keys.NOTIFY_VOLATILITY] ?: true,
            notifyOnSignalChange = prefs[Keys.NOTIFY_SIGNAL] ?: true,
            strictTlsPinning = prefs[Keys.STRICT_TLS] ?: true
        )
    }

    suspend fun completeOnboarding() {
        context.nexoraDataStore.edit { it[Keys.ONBOARDING] = true }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.nexoraDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedMarket(symbol: String, timeframe: Timeframe) {
        context.nexoraDataStore.edit {
            it[Keys.SYMBOL] = symbol
            it[Keys.TIMEFRAME] = timeframe.code
        }
    }

    suspend fun updateFloatingState(
        enabled: Boolean? = null,
        locked: Boolean? = null,
        minimized: Boolean? = null,
        hidden: Boolean? = null,
        opacityPct: Int? = null
    ) {
        context.nexoraDataStore.edit { prefs ->
            enabled?.let { prefs[Keys.FLOATING_ENABLED] = it }
            locked?.let { prefs[Keys.FLOATING_LOCKED] = it }
            minimized?.let { prefs[Keys.FLOATING_MINIMIZED] = it }
            hidden?.let { prefs[Keys.FLOATING_HIDDEN] = it }
            opacityPct?.let { prefs[Keys.FLOATING_OPACITY] = it.coerceIn(55, 100) }
        }
    }

    suspend fun setProvider(providerId: String) {
        context.nexoraDataStore.edit { it[Keys.PROVIDER_ID] = providerId }
    }

    suspend fun updateNotificationSettings(enabled: Boolean, highVol: Boolean, signalChange: Boolean) {
        context.nexoraDataStore.edit {
            it[Keys.NOTIFICATIONS] = enabled
            it[Keys.NOTIFY_VOLATILITY] = highVol
            it[Keys.NOTIFY_SIGNAL] = signalChange
        }
    }

    suspend fun setAutoAnalyze(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.AUTO_ANALYZE] = enabled }
    }

    suspend fun setStrictTls(enabled: Boolean) {
        context.nexoraDataStore.edit { it[Keys.STRICT_TLS] = enabled }
    }
}
