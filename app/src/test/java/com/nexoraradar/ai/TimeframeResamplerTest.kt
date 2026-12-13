package com.nexoraradar.ai

import com.nexoraradar.ai.domain.engine.TimeframeResampler
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.Timeframe
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeframeResamplerTest {

    @Test
    fun `resample 1m candles into 5m buckets preserves OHLCV integrity`() {
        val baseTs = 1_700_000_100_000L - (1_700_000_100_000L % 300_000L)
        val m1 = listOf(
            Candle(baseTs, 1.1000, 1.1010, 1.0995, 1.1005, 10.0),
            Candle(baseTs + 60_000L, 1.1005, 1.1025, 1.1000, 1.1015, 15.0),
            Candle(baseTs + 120_000L, 1.1015, 1.1020, 1.0990, 1.1000, 12.0),
            Candle(baseTs + 180_000L, 1.1000, 1.1012, 1.0998, 1.1010, 18.0),
            Candle(baseTs + 240_000L, 1.1010, 1.1030, 1.1008, 1.1022, 20.0)
        )

        val m5 = TimeframeResampler.resample(m1, Timeframe.M5)
        assertEquals(1, m5.size)
        assertEquals(1.1000, m5[0].open, 1e-6)
        assertEquals(1.1030, m5[0].high, 1e-6)
        assertEquals(1.0990, m5[0].low, 1e-6)
        assertEquals(1.1022, m5[0].close, 1e-6)
        assertEquals(75.0, m5[0].volume, 1e-6)
    }

    @Test
    fun `resampler filters out invalid negative candles`() {
        val baseTs = 1_700_000_100_000L
        val mixed = listOf(
            Candle(baseTs, -1.0, 1.1, 1.0, 1.05),
            Candle(baseTs + 60_000L, 1.10, 1.12, 1.09, 1.11)
        )
        val res = TimeframeResampler.resample(mixed, Timeframe.M1)
        assertEquals(1, res.size)
    }
}
