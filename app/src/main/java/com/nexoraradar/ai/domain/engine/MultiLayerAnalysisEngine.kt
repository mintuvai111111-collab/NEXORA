package com.nexoraradar.ai.domain.engine

import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.CandlestickPattern
import com.nexoraradar.ai.domain.model.Classification
import com.nexoraradar.ai.domain.model.LayerDiagnostic
import com.nexoraradar.ai.domain.model.MarketDataPacket
import com.nexoraradar.ai.domain.model.MultiTimeframeComparison
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.domain.model.Timeframe
import com.nexoraradar.ai.domain.model.TimeframeSummary
import com.nexoraradar.ai.domain.model.VolatilityState
import kotlin.math.abs

class MultiLayerAnalysisEngine {

    companion object {
        const val MIN_CANDLES_FOR_ANALYSIS = 50
        const val MAX_STALE_AGE_MS = 10 * 60_000L
        const val MAX_FUTURE_SKEW_MS = 60_000L
    }

    fun analyze(
        packet: MarketDataPacket,
        multiTimeframeCandles: Map<Timeframe, List<Candle>> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): AnalysisResult {
        val layers = mutableListOf<LayerDiagnostic>()

        // Layer 1: Validate Market Data
        val validCandles = packet.candles.filter { it.isValid() }.sortedBy { it.timestampMs }
        val hasEnoughData = packet.hasValidData && validCandles.size >= MIN_CANDLES_FOR_ANALYSIS
        layers.add(
            LayerDiagnostic(
                layerNumber = 1,
                nameEn = "Market Data Validation",
                nameBn = "মার্কেট ডেটা যাচাই",
                passed = hasEnoughData,
                noteEn = if (hasEnoughData) "${validCandles.size} valid OHLCV candles verified"
                else packet.validationIssue ?: "Insufficient valid candles (${validCandles.size}/$MIN_CANDLES_FOR_ANALYSIS)",
                noteBn = if (hasEnoughData) "${validCandles.size}টি বৈধ ক্যান্ডেল যাচাই হয়েছে"
                else "পর্যাপ্ত বৈধ ক্যান্ডেল ডেটা নেই (${validCandles.size}/$MIN_CANDLES_FOR_ANALYSIS)"
            )
        )

        // Layer 2: Validate Timestamps
        val latestCandleTs = validCandles.lastOrNull()?.timestampMs ?: 0L
        val effectiveMaxAgeMs = maxOf(MAX_STALE_AGE_MS, packet.timeframe.minutes * 60_000L + 5 * 60_000L)
        val ageMs = nowMs - packet.marketDataTimestampMs
        val isMonotonic = validCandles.zipWithNext().all { (a, b) -> b.timestampMs > a.timestampMs }
        val timestampsValid = latestCandleTs > 0L &&
            ageMs <= effectiveMaxAgeMs &&
            packet.marketDataTimestampMs <= nowMs + MAX_FUTURE_SKEW_MS &&
            isMonotonic
        layers.add(
            LayerDiagnostic(
                layerNumber = 2,
                nameEn = "Timestamp Integrity",
                nameBn = "টাইমস্ট্যাম্প যাচাই",
                passed = timestampsValid,
                noteEn = if (timestampsValid) "Fresh monotonic timestamps (${ageMs / 1000}s old)"
                else "Stale, non-monotonic, or future-skewed timestamp",
                noteBn = if (timestampsValid) "সঠিক ও সাম্প্রতিক টাইমস্ট্যাম্প (${ageMs / 1000} সেকেন্ড)"
                else "পুরনো বা অসামঞ্জস্যপূর্ণ টাইমস্ট্যাম্প পাওয়া গেছে"
            )
        )

        if (!hasEnoughData || !timestampsValid) {
            return AnalysisResult(
                symbol = packet.pair.symbol,
                timeframe = packet.timeframe,
                feedType = packet.feedType,
                radarState = if (!packet.hasValidData) RadarState.DATA_UNAVAILABLE else RadarState.WAIT,
                classification = Classification.WAIT,
                latestPrice = validCandles.lastOrNull()?.close ?: 0.0,
                trend = null,
                momentum = null,
                volatility = null,
                priceStructure = null,
                detectedPatterns = emptyList(),
                multiTimeframe = null,
                layers = layers,
                explanationEn = "Critical market data or timestamp checks failed. Educational classification set to WAIT.",
                explanationBn = "গুরুত্বপূর্ণ মার্কেট ডেটা বা টাইমস্ট্যাম্প অনুপস্থিত। তাই এখন WAIT অবস্থান দেখানো হচ্ছে।",
                marketDataTimestampMs = packet.marketDataTimestampMs,
                analysisCompletedTimestampMs = nowMs,
                hasConflict = true
            )
        }

        // Layer 3: Calculate Indicators
        val trend = TechnicalIndicators.computeTrendIndicators(validCandles)
        val momentum = TechnicalIndicators.computeMomentumIndicators(validCandles)
        val volatility = TechnicalIndicators.computeVolatilityIndicators(validCandles)
        val indicatorsFinite = trend.ema9.isFinite() && trend.ema50.isFinite() &&
            momentum.rsi14.isFinite() && volatility.atr14.isFinite()
        layers.add(
            LayerDiagnostic(
                layerNumber = 3,
                nameEn = "Indicator Computation",
                nameBn = "ইন্ডিকেটর গণনা",
                passed = indicatorsFinite,
                noteEn = "EMA 9-200, SMA, ADX ${"%.1f".format(trend.adx14)}, RSI ${"%.1f".format(momentum.rsi14)}, MACD, ATR",
                noteBn = "EMA 9-200, ADX ${"%.1f".format(trend.adx14)}, RSI ${"%.1f".format(momentum.rsi14)} গণনা সম্পন্ন"
            )
        )

        // Layer 4: Detect Trends
        val price = validCandles.last().close
        val bullTrendScore = listOf(
            price > trend.ema20,
            trend.ema9 > trend.ema20,
            trend.ema20 > trend.ema50,
            trend.ema50 > trend.ema100,
            !trend.ema200.isFinite() || price > trend.ema200,
            trend.plusDi > trend.minusDi
        ).count { it }
        val bearTrendScore = listOf(
            price < trend.ema20,
            trend.ema9 < trend.ema20,
            trend.ema20 < trend.ema50,
            trend.ema50 < trend.ema100,
            !trend.ema200.isFinite() || price < trend.ema200,
            trend.minusDi > trend.plusDi
        ).count { it }
        val trendBias = when {
            trend.adx14.isFinite() && trend.adx14 < 18.0 -> Classification.SIDEWAYS
            bullTrendScore >= 4 -> Classification.BULLISH
            bearTrendScore >= 4 -> Classification.BEARISH
            else -> Classification.SIDEWAYS
        }
        layers.add(
            LayerDiagnostic(
                layerNumber = 4,
                nameEn = "Trend Detection",
                nameBn = "ট্রেন্ড শনাক্তকরণ",
                passed = true,
                noteEn = "Trend bias: $trendBias (Bull $bullTrendScore/6, Bear $bearTrendScore/6, ADX ${"%.1f".format(trend.adx14)})",
                noteBn = "ট্রেন্ড অবস্থা: $trendBias (ADX ${"%.1f".format(trend.adx14)})"
            )
        )

        // Layer 5: Analyze Candlestick Structures
        val structure = TechnicalIndicators.analyzePriceStructure(validCandles)
        val patterns = TechnicalIndicators.detectCandlestickPatterns(validCandles)
        layers.add(
            LayerDiagnostic(
                layerNumber = 5,
                nameEn = "Candlestick & Structure",
                nameBn = "ক্যান্ডেল ও প্রাইস স্ট্রাকচার",
                passed = true,
                noteEn = "Structure: ${structure.structureType.name}, Patterns: ${patterns.size}",
                noteBn = "স্ট্রাকচার: ${structure.structureType.name}, প্যাটার্ন: ${patterns.size}টি"
            )
        )

        // Layer 6: Compare Multiple Timeframes (never assume they agree)
        val mtfComparison = buildMultiTimeframeComparison(
            primaryTf = packet.timeframe,
            primaryCandles = validCandles,
            providedMap = multiTimeframeCandles
        )
        layers.add(
            LayerDiagnostic(
                layerNumber = 6,
                nameEn = "Multi-Timeframe Comparison",
                nameBn = "মাল্টি-টাইমফ্রেম তুলনা",
                passed = !mtfComparison.hasConflict,
                noteEn = "Short: ${mtfComparison.shortTermTrend}, Med: ${mtfComparison.mediumTermTrend}, Long: ${mtfComparison.longTermTrend} (${mtfComparison.consistencyPct}% agreement)",
                noteBn = "স্বল্প: ${mtfComparison.shortTermTrend}, মধ্য: ${mtfComparison.mediumTermTrend}, দীর্ঘ: ${mtfComparison.longTermTrend} (${mtfComparison.consistencyPct}% মিল)"
            )
        )

        // Layer 7: Evaluate Volatility
        val volAcceptable = volatility.state != VolatilityState.EXTREME
        layers.add(
            LayerDiagnostic(
                layerNumber = 7,
                nameEn = "Volatility Evaluation",
                nameBn = "ভোলাটিলিটি মূল্যায়ন",
                passed = volAcceptable,
                noteEn = "Volatility: ${volatility.state} (HV ${"%.1f".format(volatility.historicalVolatilityPct)}%, BBW ${"%.2f".format(volatility.bollingerBandwidth)}%)",
                noteBn = "অস্থিরতা: ${volatility.state} (HV ${"%.1f".format(volatility.historicalVolatilityPct)}%)"
            )
        )

        // Layer 8: Detect Conflicting Indicators
        val momBull = momentum.rsi14 > 54.0 && momentum.macdHistogram > 0.0
        val momBear = momentum.rsi14 < 46.0 && momentum.macdHistogram < 0.0
        val momBias = when {
            momBull -> Classification.BULLISH
            momBear -> Classification.BEARISH
            else -> Classification.SIDEWAYS
        }
        val indicatorConflict = (trendBias == Classification.BULLISH && momBias == Classification.BEARISH) ||
            (trendBias == Classification.BEARISH && momBias == Classification.BULLISH) ||
            mtfComparison.hasConflict ||
            volatility.state == VolatilityState.EXTREME

        layers.add(
            LayerDiagnostic(
                layerNumber = 8,
                nameEn = "Conflict Detection",
                nameBn = "বিপরীত সংকেত যাচাই",
                passed = !indicatorConflict,
                noteEn = if (indicatorConflict) "Conflicting trend/momentum or multi-timeframe divergence detected"
                else "Indicators aligned without major contradiction",
                noteBn = if (indicatorConflict) "ট্রেন্ড ও মোমেন্টাম বা টাইমফ্রেমে ভিন্নতা রয়েছে"
                else "ইন্ডিকেটরগুলোর মধ্যে বড় কোনো অসামঞ্জস্য নেই"
            )
        )

        // Layer 9: Validate Final Result
        val finalClassification = when {
            !indicatorsFinite -> Classification.WAIT
            volatility.state == VolatilityState.EXTREME -> Classification.WAIT
            trendBias == Classification.BULLISH && momBias != Classification.BEARISH && !mtfComparison.hasConflict -> Classification.BULLISH
            trendBias == Classification.BEARISH && momBias != Classification.BULLISH && !mtfComparison.hasConflict -> Classification.BEARISH
            trendBias == Classification.SIDEWAYS && abs(momentum.rsi14 - 50.0) < 12.0 -> Classification.SIDEWAYS
            indicatorConflict -> Classification.WAIT
            else -> trendBias
        }

        val finalRadarState = if (finalClassification == Classification.WAIT) RadarState.WAIT else RadarState.SCAN_COMPLETE
        layers.add(
            LayerDiagnostic(
                layerNumber = 9,
                nameEn = "Final Result Validation",
                nameBn = "চূড়ান্ত ফলাফল যাচাই",
                passed = finalClassification != Classification.WAIT,
                noteEn = "Educational output: $finalClassification (Not financial advice)",
                noteBn = "শিক্ষামূলক ফলাফল: $finalClassification (বিনিয়োগ পরামর্শ নয়)"
            )
        )

        val patternNamesEn = if (patterns.isEmpty()) "none" else patterns.joinToString { it.labelEn }
        val patternNamesBn = if (patterns.isEmpty()) "কোনোটি নয়" else patterns.joinToString { it.labelBn }

        val expEn = when (finalClassification) {
            Classification.BULLISH ->
                "EMA alignment and positive momentum (RSI ${"%.1f".format(momentum.rsi14)}) indicate upward structure. Patterns: $patternNamesEn. Educational insight only."
            Classification.BEARISH ->
                "Downward EMA slope and negative MACD histogram (RSI ${"%.1f".format(momentum.rsi14)}) indicate bearish pressure. Patterns: $patternNamesEn. Educational insight only."
            Classification.SIDEWAYS ->
                "Low directional strength (ADX ${"%.1f".format(trend.adx14)}) suggests range-bound consolidation near S/R levels. Educational insight only."
            Classification.WAIT ->
                "Conflicting timeframe signals or extreme volatility detected (${mtfComparison.consistencyPct}% timeframe agreement). Waiting for clearer confirmation."
        }

        val expBn = when (finalClassification) {
            Classification.BULLISH ->
                "EMA সারি এবং RSI (${"%.1f".format(momentum.rsi14)}) ঊর্ধ্বমুখী প্রবণতা নির্দেশ করছে। প্যাটার্ন: $patternNamesBn। এটি কেবল শিক্ষামূলক বিশ্লেষণ।"
            Classification.BEARISH ->
                "নিম্নমুখী EMA ও MACD হিস্টোগ্রাম এবং RSI (${"%.1f".format(momentum.rsi14)}) চাপ নির্দেশ করছে। প্যাটার্ন: $patternNamesBn। এটি কেবল শিক্ষামূলক বিশ্লেষণ।"
            Classification.SIDEWAYS ->
                "দিকনির্দেশনা দুর্বল (ADX ${"%.1f".format(trend.adx14)}), বাজার একটি নির্দিষ্ট রেঞ্জের মধ্যে ঘুরছে। এটি কেবল শিক্ষামূলক বিশ্লেষণ।"
            Classification.WAIT ->
                "বিভিন্ন টাইমফ্রেমে বিপরীত সংকেত বা অতিরিক্ত অস্থিরতা রয়েছে (মিল ${mtfComparison.consistencyPct}%)। স্পষ্ট অবস্থার জন্য অপেক্ষা করা ভালো।"
        }

        return AnalysisResult(
            symbol = packet.pair.symbol,
            timeframe = packet.timeframe,
            feedType = packet.feedType,
            radarState = finalRadarState,
            classification = finalClassification,
            latestPrice = price,
            trend = trend,
            momentum = momentum,
            volatility = volatility,
            priceStructure = structure,
            detectedPatterns = patterns,
            multiTimeframe = mtfComparison,
            layers = layers,
            explanationEn = expEn,
            explanationBn = expBn,
            marketDataTimestampMs = packet.marketDataTimestampMs,
            analysisCompletedTimestampMs = System.currentTimeMillis(),
            hasConflict = indicatorConflict
        )
    }

    private fun classifySingleTimeframe(candles: List<Candle>, tf: Timeframe): TimeframeSummary {
        if (candles.size < 26) {
            return TimeframeSummary(tf, Classification.WAIT, 0.0, 50.0, VolatilityState.NORMAL, 0)
        }
        val t = TechnicalIndicators.computeTrendIndicators(candles)
        val m = TechnicalIndicators.computeMomentumIndicators(candles)
        val v = TechnicalIndicators.computeVolatilityIndicators(candles)
        val close = candles.last().close

        var score = 0
        if (close > t.ema20) score++ else score--
        if (t.ema9 > t.ema20) score++ else score--
        if (t.ema20 > t.ema50) score++ else score--
        if (m.rsi14 > 53.0) score++ else if (m.rsi14 < 47.0) score--

        val cls = when {
            t.adx14.isFinite() && t.adx14 < 17.0 -> Classification.SIDEWAYS
            score >= 2 -> Classification.BULLISH
            score <= -2 -> Classification.BEARISH
            else -> Classification.SIDEWAYS
        }
        return TimeframeSummary(
            timeframe = tf,
            classification = cls,
            trendStrengthAdx = if (t.adx14.isFinite()) t.adx14 else 0.0,
            rsi14 = if (m.rsi14.isFinite()) m.rsi14 else 50.0,
            volatilityState = v.state,
            emaAlignmentScore = score
        )
    }

    private fun buildMultiTimeframeComparison(
        primaryTf: Timeframe,
        primaryCandles: List<Candle>,
        providedMap: Map<Timeframe, List<Candle>>
    ): MultiTimeframeComparison {
        val summaries = Timeframe.entries.map { tf ->
            val candles = providedMap[tf] ?: if (tf == primaryTf) primaryCandles else emptyList()
            classifySingleTimeframe(candles, tf)
        }

        val validSummaries = summaries.filter { it.classification != Classification.WAIT }
        val shortGroup = summaries.filter { it.timeframe.minutes <= 5 && it.classification != Classification.WAIT }
        val medGroup = summaries.filter { it.timeframe.minutes in 10..60 && it.classification != Classification.WAIT }
        val longGroup = summaries.filter { it.timeframe.minutes >= 120 && it.classification != Classification.WAIT }

        fun majority(items: List<TimeframeSummary>): Classification {
            if (items.isEmpty()) return Classification.WAIT
            val bulls = items.count { it.classification == Classification.BULLISH }
            val bears = items.count { it.classification == Classification.BEARISH }
            val side = items.count { it.classification == Classification.SIDEWAYS }
            return when {
                bulls > bears && bulls > side -> Classification.BULLISH
                bears > bulls && bears > side -> Classification.BEARISH
                side >= bulls && side >= bears -> Classification.SIDEWAYS
                else -> Classification.WAIT
            }
        }

        val shortTrend = majority(shortGroup)
        val medTrend = majority(medGroup)
        val longTrend = majority(longGroup)
        val momConsensus = majority(validSummaries)

        val dominantCount = validSummaries
            .groupingBy { it.classification }
            .eachCount()
            .values
            .maxOrNull() ?: 0
        val consistencyPct = if (validSummaries.isEmpty()) 0 else (dominantCount * 100) / validSummaries.size

        val hasConflict = (shortTrend == Classification.BULLISH && longTrend == Classification.BEARISH) ||
            (shortTrend == Classification.BEARISH && longTrend == Classification.BULLISH) ||
            consistencyPct < 55

        val highestVol = validSummaries.maxByOrNull { it.volatilityState.ordinal }?.volatilityState ?: VolatilityState.NORMAL

        return MultiTimeframeComparison(
            shortTermTrend = shortTrend,
            mediumTermTrend = medTrend,
            longTermTrend = longTrend,
            momentumConsensus = momConsensus,
            volatilitySummary = highestVol,
            consistencyPct = consistencyPct,
            hasConflict = hasConflict,
            breakdown = summaries
        )
    }
}
