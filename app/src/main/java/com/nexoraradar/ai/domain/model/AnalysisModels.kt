package com.nexoraradar.ai.domain.model

enum class RadarState {
    IDLE,
    ANALYZING,
    SCAN_COMPLETE,
    WAIT,
    DATA_UNAVAILABLE
}

enum class Classification {
    BULLISH,
    BEARISH,
    SIDEWAYS,
    WAIT
}

enum class VolatilityState {
    LOW,
    NORMAL,
    HIGH,
    EXTREME
}

enum class StructureType {
    HIGHER_HIGH_HIGHER_LOW,
    LOWER_HIGH_LOWER_LOW,
    CONSOLIDATION,
    BREAKOUT_UP,
    BREAKOUT_DOWN,
    PULLBACK
}

enum class CandlestickPattern(val labelEn: String, val labelBn: String, val bias: Classification) {
    DOJI("Doji", "ডজি", Classification.SIDEWAYS),
    HAMMER("Hammer", "হ্যামার", Classification.BULLISH),
    SHOOTING_STAR("Shooting Star", "শুটিং স্টার", Classification.BEARISH),
    BULLISH_ENGULFING("Bullish Engulfing", "বুলিশ এনগালফিং", Classification.BULLISH),
    BEARISH_ENGULFING("Bearish Engulfing", "বেয়ারিশ এনগালফিং", Classification.BEARISH),
    MORNING_STAR("Morning Star", "মর্নিং স্টার", Classification.BULLISH),
    EVENING_STAR("Evening Star", "ইভনিং স্টার", Classification.BEARISH),
    PIN_BAR("Pin Bar", "পিন বার", Classification.WAIT),
    INSIDE_BAR("Inside Bar", "ইনসাইড বার", Classification.SIDEWAYS)
}

data class TrendIndicators(
    val ema9: Double,
    val ema20: Double,
    val ema50: Double,
    val ema100: Double,
    val ema200: Double,
    val sma20: Double,
    val adx14: Double,
    val plusDi: Double,
    val minusDi: Double
)

data class MomentumIndicators(
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val stochasticK: Double,
    val stochasticD: Double,
    val cci20: Double,
    val momentum10: Double
)

data class VolatilityIndicators(
    val atr14: Double,
    val bollingerUpper: Double,
    val bollingerMiddle: Double,
    val bollingerLower: Double,
    val bollingerBandwidth: Double,
    val historicalVolatilityPct: Double,
    val state: VolatilityState
)

data class PriceStructure(
    val support: Double,
    val resistance: Double,
    val swingHigh: Double,
    val swingLow: Double,
    val higherHigh: Boolean,
    val higherLow: Boolean,
    val lowerHigh: Boolean,
    val lowerLow: Boolean,
    val breakoutDetected: Boolean,
    val pullbackDetected: Boolean,
    val structureType: StructureType
)

data class TimeframeSummary(
    val timeframe: Timeframe,
    val classification: Classification,
    val trendStrengthAdx: Double,
    val rsi14: Double,
    val volatilityState: VolatilityState,
    val emaAlignmentScore: Int
)

data class MultiTimeframeComparison(
    val shortTermTrend: Classification,
    val mediumTermTrend: Classification,
    val longTermTrend: Classification,
    val momentumConsensus: Classification,
    val volatilitySummary: VolatilityState,
    val consistencyPct: Int,
    val hasConflict: Boolean,
    val breakdown: List<TimeframeSummary>
)

data class LayerDiagnostic(
    val layerNumber: Int,
    val nameEn: String,
    val nameBn: String,
    val passed: Boolean,
    val noteEn: String,
    val noteBn: String
)

data class AnalysisResult(
    val symbol: String,
    val timeframe: Timeframe,
    val feedType: DataFeedType,
    val radarState: RadarState,
    val classification: Classification,
    val latestPrice: Double,
    val trend: TrendIndicators?,
    val momentum: MomentumIndicators?,
    val volatility: VolatilityIndicators?,
    val priceStructure: PriceStructure?,
    val detectedPatterns: List<CandlestickPattern>,
    val multiTimeframe: MultiTimeframeComparison?,
    val layers: List<LayerDiagnostic>,
    val explanationEn: String,
    val explanationBn: String,
    val marketDataTimestampMs: Long,
    val analysisCompletedTimestampMs: Long,
    val hasConflict: Boolean
)
