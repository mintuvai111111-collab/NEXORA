package com.nexoraradar.ai

import com.nexoraradar.ai.data.remote.LabeledDemoMarketProvider
import com.nexoraradar.ai.domain.engine.MultiLayerAnalysisEngine
import com.nexoraradar.ai.domain.model.Classification
import com.nexoraradar.ai.domain.model.DataFeedType
import com.nexoraradar.ai.domain.model.MarketDataPacket
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.domain.model.SupportedMarkets
import com.nexoraradar.ai.domain.model.Timeframe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiLayerAnalysisEngineTest {

    private val engine = MultiLayerAnalysisEngine()
    private val eurUsd = SupportedMarkets.defaultPairs.first()

    @Test
    fun `missing market data always classifies as WAIT`() {
        val now = 1_700_000_000_000L
        val emptyPacket = MarketDataPacket(
            pair = eurUsd,
            timeframe = Timeframe.M15,
            feedType = DataFeedType.DEMO,
            providerName = "Test",
            candles = emptyList(),
            marketDataTimestampMs = now,
            receivedAtMs = now,
            hasValidData = false,
            validationIssue = "Empty feed"
        )
        val result = engine.analyze(emptyPacket, nowMs = now)
        assertEquals(Classification.WAIT, result.classification)
        assertEquals(RadarState.DATA_UNAVAILABLE, result.radarState)
    }

    @Test
    fun `stale timestamp forces WAIT safety classification`() {
        val now = 1_700_000_000_000L
        val staleTime = now - 30 * 60_000L
        val candles = LabeledDemoMarketProvider.generateAnchoredSeries(eurUsd, Timeframe.M15, 100, 1.085, staleTime)
        val stalePacket = MarketDataPacket(
            pair = eurUsd,
            timeframe = Timeframe.M15,
            feedType = DataFeedType.DELAYED,
            providerName = "Test",
            candles = candles,
            marketDataTimestampMs = staleTime,
            receivedAtMs = now,
            hasValidData = true
        )
        val result = engine.analyze(stalePacket, nowMs = now)
        assertEquals(Classification.WAIT, result.classification)
        assertEquals(RadarState.WAIT, result.radarState)
    }

    @Test
    fun `valid data runs all 9 layers and produces educational explanations`() {
        val now = 1_700_000_000_000L
        val candles = LabeledDemoMarketProvider.generateAnchoredSeries(eurUsd, Timeframe.M15, 180, 1.085, now)
        val packet = MarketDataPacket(
            pair = eurUsd,
            timeframe = Timeframe.M15,
            feedType = DataFeedType.DEMO,
            providerName = "Demo",
            candles = candles,
            marketDataTimestampMs = candles.last().timestampMs,
            receivedAtMs = now,
            hasValidData = true
        )
        val result = engine.analyze(packet, nowMs = now)
        assertEquals(9, result.layers.size)
        assertTrue(result.explanationEn.isNotBlank())
        assertTrue(result.explanationBn.isNotBlank())
    }
}
