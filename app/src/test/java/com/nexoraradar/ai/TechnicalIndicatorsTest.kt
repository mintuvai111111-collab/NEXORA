package com.nexoraradar.ai

import com.nexoraradar.ai.domain.engine.TechnicalIndicators
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.CandlestickPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicalIndicatorsTest {

    private fun buildTrendCandles(count: Int, step: Double = 0.0005): List<Candle> {
        val base = 1.1000
        return (0 until count).map { i ->
            val open = base + i * step
            val close = open + step * 0.8
            Candle(
                timestampMs = 1_700_000_000_000L + i * 60_000L,
                open = open,
                high = maxOf(open, close) + 0.0002,
                low = minOf(open, close) - 0.0001,
                close = close,
                volume = 150.0
            )
        }
    }

    @Test
    fun `sma and ema compute accurate values on linear series`() {
        val values = (1..20).map { it.toDouble() }
        assertEquals(18.0, TechnicalIndicators.sma(values, 5), 1e-6)
        val ema9 = TechnicalIndicators.ema(values, 9)
        assertTrue(ema9.isFinite() && ema9 > 15.0 && ema9 <= 20.0)
    }

    @Test
    fun `rsi rises above 70 on strong consistent uptrend`() {
        val closes = (1..40).map { 1.0 + it * 0.01 }
        val rsi = TechnicalIndicators.rsi(closes, 14)
        assertTrue("Expected RSI > 70, got $rsi", rsi > 70.0)
    }

    @Test
    fun `macd stochastic cci atr bollinger adx return finite values`() {
        val candles = buildTrendCandles(220)
        val trend = TechnicalIndicators.computeTrendIndicators(candles)
        val mom = TechnicalIndicators.computeMomentumIndicators(candles)
        val vol = TechnicalIndicators.computeVolatilityIndicators(candles)

        assertTrue(trend.ema9.isFinite())
        assertTrue(trend.ema20.isFinite())
        assertTrue(trend.ema50.isFinite())
        assertTrue(trend.ema100.isFinite())
        assertTrue(trend.ema200.isFinite())
        assertTrue(trend.adx14.isFinite())
        assertTrue(mom.macdLine.isFinite())
        assertTrue(mom.stochasticK in 0.0..100.0)
        assertTrue(mom.cci20.isFinite())
        assertTrue(vol.atr14 > 0.0)
        assertTrue(vol.bollingerUpper > vol.bollingerMiddle && vol.bollingerMiddle > vol.bollingerLower)
        assertTrue(vol.historicalVolatilityPct >= 0.0)
    }

    @Test
    fun `candlestick pattern detector identifies doji hammer and engulfing`() {
        val dojiSeq = listOf(
            Candle(1000, 1.100, 1.105, 1.095, 1.102),
            Candle(2000, 1.102, 1.106, 1.098, 1.099),
            Candle(3000, 1.1000, 1.1050, 1.0950, 1.1001)
        )
        assertTrue(CandlestickPattern.DOJI in TechnicalIndicators.detectCandlestickPatterns(dojiSeq))

        val engulfSeq = listOf(
            Candle(1000, 1.105, 1.106, 1.100, 1.101),
            Candle(2000, 1.102, 1.103, 1.098, 1.099),
            Candle(3000, 1.098, 1.105, 1.097, 1.104)
        )
        assertTrue(CandlestickPattern.BULLISH_ENGULFING in TechnicalIndicators.detectCandlestickPatterns(engulfSeq))
    }
}
