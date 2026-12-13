package com.nexoraradar.ai.data.repository

import com.nexoraradar.ai.data.local.AnalysisHistoryDao
import com.nexoraradar.ai.data.local.AnalysisHistoryEntity
import com.nexoraradar.ai.data.local.CachedCandleDao
import com.nexoraradar.ai.data.local.CachedCandleEntity
import com.nexoraradar.ai.data.local.UserPreferencesRepository
import com.nexoraradar.ai.data.local.WatchlistDao
import com.nexoraradar.ai.data.local.WatchlistEntity
import com.nexoraradar.ai.data.remote.ConfigurableRestMarketProvider
import com.nexoraradar.ai.data.remote.FrankfurterPublicProvider
import com.nexoraradar.ai.data.remote.LabeledDemoMarketProvider
import com.nexoraradar.ai.data.remote.MarketDataProvider
import com.nexoraradar.ai.data.security.KeystoreCryptoManager
import com.nexoraradar.ai.domain.engine.InstantAnalysisPipeline
import com.nexoraradar.ai.domain.engine.TimeframeResampler
import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.ForexPair
import com.nexoraradar.ai.domain.model.MarketDataPacket
import com.nexoraradar.ai.domain.model.SupportedMarkets
import com.nexoraradar.ai.domain.model.Timeframe
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

class MarketAnalysisRepository(
    private val watchlistDao: WatchlistDao,
    private val historyDao: AnalysisHistoryDao,
    private val candleDao: CachedCandleDao,
    private val preferencesRepository: UserPreferencesRepository,
    cryptoManager: KeystoreCryptoManager
) {
    private val providers: Map<String, MarketDataProvider> = listOf(
        LabeledDemoMarketProvider(),
        FrankfurterPublicProvider(),
        ConfigurableRestMarketProvider(cryptoManager)
    ).associateBy { it.id }

    private val pipeline = InstantAnalysisPipeline()
    private val latestMarketStream = MutableStateFlow<Pair<MarketDataPacket, Map<Timeframe, List<Candle>>>?>(null)
    private val _latestResult = MutableStateFlow<AnalysisResult?>(null)
    val latestResult: Flow<AnalysisResult?> = _latestResult.asStateFlow()

    val analysisFlow: Flow<AnalysisResult> = pipeline.observeAnalysis(latestMarketStream.filterNotNull())

    fun observeWatchlist() = watchlistDao.observeWatchlist()
    fun observeHistory() = historyDao.observeHistory()

    suspend fun ensureDefaultWatchlist() {
        val current = watchlistDao.observeWatchlist().first()
        if (current.isEmpty()) {
            listOf("EUR/USD", "GBP/USD", "USD/JPY", "XAU/USD", "EUR/JPY").forEachIndexed { idx, sym ->
                watchlistDao.insert(WatchlistEntity(sym, System.currentTimeMillis(), idx))
            }
        }
    }

    suspend fun toggleWatchlist(symbol: String, isCurrentlySaved: Boolean) {
        if (isCurrentlySaved) {
            watchlistDao.delete(symbol)
        } else {
            watchlistDao.insert(WatchlistEntity(symbol, System.currentTimeMillis(), 99))
        }
    }

    suspend fun refreshMarketAndAnalyze(pair: ForexPair, timeframe: Timeframe, providerId: String): MarketDataPacket {
        val provider = providers[providerId] ?: providers.getValue("demo_educational")
        val packet = provider.fetchCandles(pair, timeframe, 220)

        val effectiveCandles = if (packet.hasValidData) {
            candleDao.upsertAll(
                packet.candles.takeLast(120).map {
                    CachedCandleEntity(pair.symbol, timeframe.code, it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
                }
            )
            packet.candles
        } else {
            candleDao.getCandles(pair.symbol, timeframe.code).map {
                Candle(it.timestampMs, it.open, it.high, it.low, it.close, it.volume)
            }
        }

        val mtfMap = Timeframe.entries.associateWith { tf ->
            if (tf == timeframe) effectiveCandles
            else if (tf.minutes > timeframe.minutes) TimeframeResampler.resample(effectiveCandles, tf)
            else effectiveCandles
        }

        val finalPacket = if (packet.hasValidData) packet else packet.copy(candles = effectiveCandles)
        latestMarketStream.value = finalPacket to mtfMap
        return finalPacket
    }

    suspend fun recordResult(result: AnalysisResult) {
        _latestResult.value = result
        historyDao.insert(
            AnalysisHistoryEntity(
                symbol = result.symbol,
                timeframeCode = result.timeframe.code,
                classification = result.classification.name,
                feedType = result.feedType.name,
                latestPrice = result.latestPrice,
                rsi14 = result.momentum?.rsi14 ?: 0.0,
                adx14 = result.trend?.adx14 ?: 0.0,
                explanationEn = result.explanationEn,
                explanationBn = result.explanationBn,
                marketDataTimestampMs = result.marketDataTimestampMs,
                completedTimestampMs = result.analysisCompletedTimestampMs
            )
        )
    }

    suspend fun clearHistory() = historyDao.clearAll()

    fun getSupportedPairs(): List<ForexPair> = SupportedMarkets.defaultPairs
}
