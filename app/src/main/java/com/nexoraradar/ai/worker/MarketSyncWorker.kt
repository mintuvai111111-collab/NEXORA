package com.nexoraradar.ai.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nexoraradar.ai.NexoraApplication
import com.nexoraradar.ai.domain.model.SupportedMarkets
import kotlinx.coroutines.flow.first

/**
 * Battery-aware background validation worker using WorkManager constraints.
 */
class MarketSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? NexoraApplication ?: return Result.failure()
        val settings = app.container.preferencesRepository.settingsFlow.first()
        if (!settings.autoAnalyzeEnabled) return Result.success()

        val pair = SupportedMarkets.defaultPairs.firstOrNull { it.symbol == settings.selectedSymbol }
            ?: SupportedMarkets.defaultPairs.first()

        val packet = app.container.repository.refreshMarketAndAnalyze(
            pair = pair,
            timeframe = settings.selectedTimeframe,
            providerId = settings.providerId
        )
        return if (packet.hasValidData) Result.success() else Result.retry()
    }
}
