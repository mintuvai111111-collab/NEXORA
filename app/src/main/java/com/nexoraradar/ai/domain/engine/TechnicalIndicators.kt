package com.nexoraradar.ai.domain.engine

import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.CandlestickPattern
import com.nexoraradar.ai.domain.model.MomentumIndicators
import com.nexoraradar.ai.domain.model.PriceStructure
import com.nexoraradar.ai.domain.model.StructureType
import com.nexoraradar.ai.domain.model.TrendIndicators
import com.nexoraradar.ai.domain.model.VolatilityIndicators
import com.nexoraradar.ai.domain.model.VolatilityState
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

object TechnicalIndicators {

    fun sma(values: List<Double>, period: Int): Double {
        if (period <= 0 || values.size < period) return Double.NaN
        return values.takeLast(period).average()
    }

    fun emaSeries(values: List<Double>, period: Int): List<Double> {
        if (period <= 0 || values.size < period) return emptyList()
        val k = 2.0 / (period + 1.0)
        val initialSma = values.subList(0, period).average()
        val result = ArrayList<Double>(values.size - period + 1)
        var prev = initialSma
        result.add(prev)
        for (i in period until values.size) {
            prev = (values[i] - prev) * k + prev
            result.add(prev)
        }
        return result
    }

    fun ema(values: List<Double>, period: Int): Double {
        val series = emaSeries(values, period)
        return if (series.isEmpty()) Double.NaN else series.last()
    }

    fun rsi(closes: List<Double>, period: Int = 14): Double {
        if (closes.size <= period) return Double.NaN
        var gainSum = 0.0
        var lossSum = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff >= 0) gainSum += diff else lossSum += -diff
        }
        var avgGain = gainSum / period
        var avgLoss = lossSum / period
        for (i in (period + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) -diff else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
        }
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }

    fun macd(
        closes: List<Double>,
        fastPeriod: Int = 12,
        slowPeriod: Int = 26,
        signalPeriod: Int = 9
    ): Triple<Double, Double, Double> {
        if (closes.size < slowPeriod + signalPeriod) {
            return Triple(Double.NaN, Double.NaN, Double.NaN)
        }
        val fastSeries = emaSeries(closes, fastPeriod)
        val slowSeries = emaSeries(closes, slowPeriod)
        val offset = slowPeriod - fastPeriod
        val macdLineSeries = slowSeries.indices.map { idx ->
            fastSeries[idx + offset] - slowSeries[idx]
        }
        val signalSeries = emaSeries(macdLineSeries, signalPeriod)
        if (signalSeries.isEmpty()) return Triple(Double.NaN, Double.NaN, Double.NaN)
        val macdLine = macdLineSeries.last()
        val signal = signalSeries.last()
        val histogram = macdLine - signal
        return Triple(macdLine, signal, histogram)
    }

    fun stochastic(
        candles: List<Candle>,
        kPeriod: Int = 14,
        dPeriod: Int = 3
    ): Pair<Double, Double> {
        if (candles.size < kPeriod + dPeriod - 1) return Pair(Double.NaN, Double.NaN)
        val kValues = mutableListOf<Double>()
        for (endIdx in (kPeriod - 1) until candles.size) {
            val window = candles.subList(endIdx - kPeriod + 1, endIdx + 1)
            val highestHigh = window.maxOf { it.high }
            val lowestLow = window.minOf { it.low }
            val range = highestHigh - lowestLow
            val k = if (range == 0.0) 50.0 else ((candles[endIdx].close - lowestLow) / range) * 100.0
            kValues.add(k)
        }
        val currentK = kValues.last()
        val currentD = kValues.takeLast(dPeriod).average()
        return Pair(currentK, currentD)
    }

    fun cci(candles: List<Candle>, period: Int = 20): Double {
        if (candles.size < period) return Double.NaN
        val window = candles.takeLast(period)
        val typicalPrices = window.map { (it.high + it.low + it.close) / 3.0 }
        val smaTp = typicalPrices.average()
        val meanDeviation = typicalPrices.map { abs(it - smaTp) }.average()
        if (meanDeviation == 0.0) return 0.0
        return (typicalPrices.last() - smaTp) / (0.015 * meanDeviation)
    }

    fun momentum(closes: List<Double>, period: Int = 10): Double {
        if (closes.size <= period) return Double.NaN
        val past = closes[closes.size - 1 - period]
        if (past == 0.0) return Double.NaN
        return ((closes.last() - past) / past) * 100.0
    }

    fun atr(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size <= period) return Double.NaN
        val trueRanges = ArrayList<Double>(candles.size - 1)
        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prevClose = candles[i - 1].close
            val tr = maxOf(
                cur.high - cur.low,
                abs(cur.high - prevClose),
                abs(cur.low - prevClose)
            )
            trueRanges.add(tr)
        }
        var atrVal = trueRanges.subList(0, period).average()
        for (i in period until trueRanges.size) {
            atrVal = ((atrVal * (period - 1)) + trueRanges[i]) / period
        }
        return atrVal
    }

    fun adx(candles: List<Candle>, period: Int = 14): Triple<Double, Double, Double> {
        if (candles.size < period * 2 + 1) return Triple(Double.NaN, Double.NaN, Double.NaN)
        val trList = mutableListOf<Double>()
        val plusDmList = mutableListOf<Double>()
        val minusDmList = mutableListOf<Double>()

        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prev = candles[i - 1]
            val upMove = cur.high - prev.high
            val downMove = prev.low - cur.low

            plusDmList.add(if (upMove > downMove && upMove > 0.0) upMove else 0.0)
            minusDmList.add(if (downMove > upMove && downMove > 0.0) downMove else 0.0)
            trList.add(
                maxOf(
                    cur.high - cur.low,
                    abs(cur.high - prev.close),
                    abs(cur.low - prev.close)
                )
            )
        }

        var smoothedTr = trList.subList(0, period).sum()
        var smoothedPlusDm = plusDmList.subList(0, period).sum()
        var smoothedMinusDm = minusDmList.subList(0, period).sum()

        val dxValues = mutableListOf<Double>()
        var lastPlusDi = 0.0
        var lastMinusDi = 0.0

        for (i in period until trList.size) {
            smoothedTr = smoothedTr - (smoothedTr / period) + trList[i]
            smoothedPlusDm = smoothedPlusDm - (smoothedPlusDm / period) + plusDmList[i]
            smoothedMinusDm = smoothedMinusDm - (smoothedMinusDm / period) + minusDmList[i]

            if (smoothedTr == 0.0) continue
            lastPlusDi = 100.0 * (smoothedPlusDm / smoothedTr)
            lastMinusDi = 100.0 * (smoothedMinusDm / smoothedTr)
            val diSum = lastPlusDi + lastMinusDi
            val dx = if (diSum == 0.0) 0.0 else 100.0 * abs(lastPlusDi - lastMinusDi) / diSum
            dxValues.add(dx)
        }

        if (dxValues.size < period) return Triple(Double.NaN, lastPlusDi, lastMinusDi)
        var adxVal = dxValues.subList(0, period).average()
        for (i in period until dxValues.size) {
            adxVal = ((adxVal * (period - 1)) + dxValues[i]) / period
        }
        return Triple(adxVal, lastPlusDi, lastMinusDi)
    }

    fun bollingerBands(
        closes: List<Double>,
        period: Int = 20,
        stdMultiplier: Double = 2.0
    ): Triple<Double, Double, Double> {
        if (closes.size < period) return Triple(Double.NaN, Double.NaN, Double.NaN)
        val window = closes.takeLast(period)
        val mean = window.average()
        val variance = window.map { (it - mean) * (it - mean) }.average()
        val stdDev = sqrt(variance)
        return Triple(mean + stdMultiplier * stdDev, mean, mean - stdMultiplier * stdDev)
    }

    fun historicalVolatilityPct(closes: List<Double>, period: Int = 20): Double {
        if (closes.size <= period) return Double.NaN
        val recent = closes.takeLast(period + 1)
        val logReturns = mutableListOf<Double>()
        for (i in 1 until recent.size) {
            if (recent[i - 1] <= 0.0 || recent[i] <= 0.0) return Double.NaN
            logReturns.add(ln(recent[i] / recent[i - 1]))
        }
        val mean = logReturns.average()
        val variance = logReturns.map { (it - mean) * (it - mean) }.sum() / max(1, logReturns.size - 1)
        return sqrt(variance) * sqrt(252.0) * 100.0
    }

    fun computeTrendIndicators(candles: List<Candle>): TrendIndicators {
        val closes = candles.map { it.close }
        val (adxVal, plusDi, minusDi) = adx(candles, 14)
        return TrendIndicators(
            ema9 = ema(closes, 9),
            ema20 = ema(closes, 20),
            ema50 = ema(closes, 50),
            ema100 = ema(closes, 100),
            ema200 = ema(closes, 200),
            sma20 = sma(closes, 20),
            adx14 = adxVal,
            plusDi = plusDi,
            minusDi = minusDi
        )
    }

    fun computeMomentumIndicators(candles: List<Candle>): MomentumIndicators {
        val closes = candles.map { it.close }
        val (macdLine, macdSignal, macdHist) = macd(closes)
        val (stochK, stochD) = stochastic(candles)
        return MomentumIndicators(
            rsi14 = rsi(closes, 14),
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            stochasticK = stochK,
            stochasticD = stochD,
            cci20 = cci(candles, 20),
            momentum10 = momentum(closes, 10)
        )
    }

    fun computeVolatilityIndicators(candles: List<Candle>): VolatilityIndicators {
        val closes = candles.map { it.close }
        val atr14 = atr(candles, 14)
        val (upper, mid, lower) = bollingerBands(closes, 20, 2.0)
        val hv = historicalVolatilityPct(closes, 20)
        val bandwidth = if (mid.isFinite() && mid > 0.0) ((upper - lower) / mid) * 100.0 else Double.NaN
        val state = when {
            !hv.isFinite() -> VolatilityState.NORMAL
            hv < 6.0 -> VolatilityState.LOW
            hv < 14.0 -> VolatilityState.NORMAL
            hv < 24.0 -> VolatilityState.HIGH
            else -> VolatilityState.EXTREME
        }
        return VolatilityIndicators(
            atr14 = atr14,
            bollingerUpper = upper,
            bollingerMiddle = mid,
            bollingerLower = lower,
            bollingerBandwidth = bandwidth,
            historicalVolatilityPct = hv,
            state = state
        )
    }

    fun analyzePriceStructure(candles: List<Candle>): PriceStructure {
        val lookback = candles.takeLast(min(40, candles.size))
        val swingHighs = mutableListOf<Double>()
        val swingLows = mutableListOf<Double>()

        for (i in 2 until lookback.size - 2) {
            val c = lookback[i]
            if (c.high >= lookback[i - 1].high && c.high >= lookback[i - 2].high &&
                c.high >= lookback[i + 1].high && c.high >= lookback[i + 2].high
            ) {
                swingHighs.add(c.high)
            }
            if (c.low <= lookback[i - 1].low && c.low <= lookback[i - 2].low &&
                c.low <= lookback[i + 1].low && c.low <= lookback[i + 2].low
            ) {
                swingLows.add(c.low)
            }
        }

        val resistance = lookback.dropLast(1).maxOfOrNull { it.high } ?: lookback.last().high
        val support = lookback.dropLast(1).minOfOrNull { it.low } ?: lookback.last().low
        val latestSwingHigh = swingHighs.lastOrNull() ?: resistance
        val latestSwingLow = swingLows.lastOrNull() ?: support

        val hh = swingHighs.size >= 2 && swingHighs.last() > swingHighs[swingHighs.size - 2]
        val lh = swingHighs.size >= 2 && swingHighs.last() < swingHighs[swingHighs.size - 2]
        val hl = swingLows.size >= 2 && swingLows.last() > swingLows[swingLows.size - 2]
        val ll = swingLows.size >= 2 && swingLows.last() < swingLows[swingLows.size - 2]

        val lastClose = lookback.last().close
        val prevResistance = lookback.dropLast(3).takeLast(15).maxOfOrNull { it.high } ?: resistance
        val prevSupport = lookback.dropLast(3).takeLast(15).minOfOrNull { it.low } ?: support
        val breakoutUp = lastClose > prevResistance
        val breakoutDown = lastClose < prevSupport
        val breakoutDetected = breakoutUp || breakoutDown

        val ema20 = ema(candles.map { it.close }, 20)
        val pullbackDetected = !breakoutDetected && ema20.isFinite() &&
            abs(lastClose - ema20) / max(1e-9, lastClose) < 0.0015

        val structureType = when {
            breakoutUp -> StructureType.BREAKOUT_UP
            breakoutDown -> StructureType.BREAKOUT_DOWN
            pullbackDetected -> StructureType.PULLBACK
            hh && hl -> StructureType.HIGHER_HIGH_HIGHER_LOW
            lh && ll -> StructureType.LOWER_HIGH_LOWER_LOW
            else -> StructureType.CONSOLIDATION
        }

        return PriceStructure(
            support = support,
            resistance = resistance,
            swingHigh = latestSwingHigh,
            swingLow = latestSwingLow,
            higherHigh = hh,
            higherLow = hl,
            lowerHigh = lh,
            lowerLow = ll,
            breakoutDetected = breakoutDetected,
            pullbackDetected = pullbackDetected,
            structureType = structureType
        )
    }

    fun detectCandlestickPatterns(candles: List<Candle>): List<CandlestickPattern> {
        if (candles.size < 3) return emptyList()
        val detected = mutableListOf<CandlestickPattern>()
        val c1 = candles[candles.size - 3]
        val c2 = candles[candles.size - 2]
        val c3 = candles.last()

        val body3 = abs(c3.close - c3.open)
        val range3 = max(1e-9, c3.high - c3.low)
        val upperWick3 = c3.high - max(c3.open, c3.close)
        val lowerWick3 = min(c3.open, c3.close) - c3.low

        // 1. Doji
        if (body3 <= range3 * 0.12) {
            detected.add(CandlestickPattern.DOJI)
        }
        // 2. Hammer
        if (lowerWick3 >= body3 * 2.0 && upperWick3 <= body3 * 0.5 && body3 > 0.0) {
            detected.add(CandlestickPattern.HAMMER)
        }
        // 3. Shooting Star
        if (upperWick3 >= body3 * 2.0 && lowerWick3 <= body3 * 0.5 && body3 > 0.0) {
            detected.add(CandlestickPattern.SHOOTING_STAR)
        }
        // 4. Pin Bar (long rejection tail >= 60% of candle range)
        if ((lowerWick3 >= range3 * 0.6 || upperWick3 >= range3 * 0.6) && body3 <= range3 * 0.3) {
            detected.add(CandlestickPattern.PIN_BAR)
        }
        // 5. Inside Bar
        if (c3.high < c2.high && c3.low > c2.low) {
            detected.add(CandlestickPattern.INSIDE_BAR)
        }
        // 6. Bullish Engulfing
        if (c2.close < c2.open && c3.close > c3.open && c3.open <= c2.close && c3.close >= c2.open) {
            detected.add(CandlestickPattern.BULLISH_ENGULFING)
        }
        // 7. Bearish Engulfing
        if (c2.close > c2.open && c3.close < c3.open && c3.open >= c2.close && c3.close <= c2.open) {
            detected.add(CandlestickPattern.BEARISH_ENGULFING)
        }
        // 8. Morning Star
        val body1 = abs(c1.close - c1.open)
        val body2 = abs(c2.close - c2.open)
        if (c1.close < c1.open && body2 <= body1 * 0.4 && c3.close > c3.open &&
            c3.close > (c1.open + c1.close) / 2.0
        ) {
            detected.add(CandlestickPattern.MORNING_STAR)
        }
        // 9. Evening Star
        if (c1.close > c1.open && body2 <= body1 * 0.4 && c3.close < c3.open &&
            c3.close < (c1.open + c1.close) / 2.0
        ) {
            detected.add(CandlestickPattern.EVENING_STAR)
        }

        return detected.distinct()
    }
}
