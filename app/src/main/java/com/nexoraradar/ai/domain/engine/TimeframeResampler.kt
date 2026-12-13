package com.nexoraradar.ai.domain.engine

import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.Timeframe

object TimeframeResampler {

    /**
     * Resamples sorted base candles into any target timeframe bucket.
     * Filters invalid candles first and preserves chronological bucket integrity.
     */
    fun resample(baseCandles: List<Candle>, targetTimeframe: Timeframe): List<Candle> {
        val valid = baseCandles.filter { it.isValid() }.sortedBy { it.timestampMs }
        if (valid.isEmpty()) return emptyList()

        val bucketMs = targetTimeframe.minutes * 60_000L
        val grouped = LinkedHashMap<Long, MutableList<Candle>>()

        for (candle in valid) {
            val bucketStart = (candle.timestampMs / bucketMs) * bucketMs
            grouped.getOrPut(bucketStart) { mutableListOf() }.add(candle)
        }

        return grouped.entries.map { (bucketStart, items) ->
            Candle(
                timestampMs = bucketStart,
                open = items.first().open,
                high = items.maxOf { it.high },
                low = items.minOf { it.low },
                close = items.last().close,
                volume = items.sumOf { it.volume }
            )
        }
    }
}
