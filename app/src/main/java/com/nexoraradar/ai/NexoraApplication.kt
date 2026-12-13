package com.nexoraradar.ai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nexoraradar.ai.data.local.NexoraDatabase
import com.nexoraradar.ai.data.local.UserPreferencesRepository
import com.nexoraradar.ai.data.repository.MarketAnalysisRepository
import com.nexoraradar.ai.data.security.KeystoreCryptoManager
import com.nexoraradar.ai.worker.MarketSyncWorker
import java.util.concurrent.TimeUnit

class AppContainer(application: Application) {
    val database = NexoraDatabase.getInstance(application)
    val cryptoManager = KeystoreCryptoManager(application)
    val preferencesRepository = UserPreferencesRepository(application)
    val repository = MarketAnalysisRepository(
        watchlistDao = database.watchlistDao(),
        historyDao = database.historyDao(),
        candleDao = database.cachedCandleDao(),
        preferencesRepository = preferencesRepository,
        cryptoManager = cryptoManager
    )
}

class NexoraApplication : Application() {

    lateinit var container: AppContainer
        private set

    companion object {
        const val CHANNEL_OVERLAY_SERVICE = "nexora_overlay_channel"
        const val CHANNEL_MARKET_ALERTS = "nexora_alerts_channel"
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createNotificationChannels()
        scheduleBackgroundSync()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val overlayChannel = NotificationChannel(
                CHANNEL_OVERLAY_SERVICE,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val alertsChannel = NotificationChannel(
                CHANNEL_MARKET_ALERTS,
                "Educational Signal Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(overlayChannel)
            manager.createNotificationChannel(alertsChannel)
        }
    }

    private fun scheduleBackgroundSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<MarketSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "nexora_periodic_market_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
