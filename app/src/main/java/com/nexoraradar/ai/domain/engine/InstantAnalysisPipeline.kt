package com.nexoraradar.ai.domain.engine

import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.MarketDataPacket
import com.nexoraradar.ai.domain.model.Timeframe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import java.util.concurrent.ConcurrentHashMap

/**
 * Automatic Kotlin Flow pipeline:
 * - Triggers immediately when new market data arrives
 * - Cancels obsolete calculations via mapLatest
 * - Prevents duplicate calculations via fingerprint deduplication
 * - Runs strictly off the main UI thread (Dispatchers.Default)
 */
class InstantAnalysisPipeline(
    private val engine: MultiLayerAnalysisEngine = MultiLayerAnalysisEngine(),
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) {
    private val resultCache = ConcurrentHashMap<String, CachedAnalysis>()

    private data class CachedAnalysis(
        val fingerprint: Long,
        val result: AnalysisResult
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeAnalysis(
        marketStream: Flow<Pair<MarketDataPacket, Map<Timeframe, List<Candle>>>>
    ): Flow<AnalysisResult> {
        return marketStream
            .distinctUntilChanged { old, new ->
                computeFingerprint(old.first) == computeFingerprint(new.first) &&
                    old.second.size == new.second.size
            }
            .mapLatest { (packet, mtfMap) ->
                val key = "${packet.pair.symbol}_${packet.timeframe.code}"
                val fingerprint = computeFingerprint(packet)
                val cached = resultCache[key]
                if (cached != null && cached.fingerprint == fingerprint) {
                    cached.result
                } else {
                    val result = engine.analyze(packet, mtfMap)
                    resultCache[key] = CachedAnalysis(fingerprint, result)
                    result
                }
            }
            .flowOn(computeDispatcher)
    }

    private fun computeFingerprint(packet: MarketDataPacket): Long {
        val lastCandle = packet.candles.lastOrNull()
        var hash = packet.pair.symbol.hashCode().toLong()
        hash = 31L * hash + packet.timeframe.ordinal
        hash = 31L * hash + packet.marketDataTimestampMs
        hash = 31L * hash + packet.candles.size
        hash = 31L * hash + (lastCandle?.close?.toBits() ?: 0L)
        return hash
    }
}
