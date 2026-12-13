package com.nexoraradar.ai.domain.model

enum class MarketCategory {
    MAJOR,
    CROSS,
    COMMODITY,
    CUSTOM
}

enum class Timeframe(val code: String, val minutes: Int, val labelEn: String, val labelBn: String) {
    M1("1m", 1, "1 Minute", "১ মিনিট"),
    M2("2m", 2, "2 Minutes", "২ মিনিট"),
    M3("3m", 3, "3 Minutes", "৩ মিনিট"),
    M5("5m", 5, "5 Minutes", "৫ মিনিট"),
    M10("10m", 10, "10 Minutes", "১০ মিনিট"),
    M15("15m", 15, "15 Minutes", "১৫ মিনিট"),
    M30("30m", 30, "30 Minutes", "৩০ মিনিট"),
    H1("1h", 60, "1 Hour", "১ ঘণ্টা"),
    H2("2h", 120, "2 Hours", "২ ঘণ্টা"),
    H4("4h", 240, "4 Hours", "৪ ঘণ্টা"),
    D1("1d", 1440, "1 Day", "১ দিন"),
    W1("1w", 10080, "1 Week", "১ সপ্তাহ")
}

enum class DataFeedType(val labelEn: String, val labelBn: String) {
    LIVE("LIVE", "লাইভ"),
    DELAYED("DELAYED", "বিলম্বিত"),
    HISTORICAL("HISTORICAL", "ঐতিহাসিক"),
    DEMO("DEMO", "ডেমো")
}

enum class AppLanguage(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    BENGALI("bn", "বাংলা (Bengali)")
}

data class ForexPair(
    val symbol: String,
    val base: String,
    val quote: String,
    val category: MarketCategory,
    val pipSize: Double,
    val decimals: Int,
    val preferredSessions: List<String>
)

data class Candle(
    val timestampMs: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double = 0.0
) {
    fun isValid(): Boolean {
        return timestampMs > 0L &&
            open.isFinite() && high.isFinite() && low.isFinite() && close.isFinite() &&
            open > 0.0 && high > 0.0 && low > 0.0 && close > 0.0 &&
            high >= maxOf(open, close) &&
            low <= minOf(open, close) &&
            high >= low &&
            volume.isFinite() && volume >= 0.0
    }
}

data class MarketDataPacket(
    val pair: ForexPair,
    val timeframe: Timeframe,
    val feedType: DataFeedType,
    val providerName: String,
    val candles: List<Candle>,
    val marketDataTimestampMs: Long,
    val receivedAtMs: Long,
    val hasValidData: Boolean,
    val validationIssue: String? = null
)

object SupportedMarkets {
    val defaultPairs: List<ForexPair> = listOf(
        // Major Pairs
        ForexPair("EUR/USD", "EUR", "USD", MarketCategory.MAJOR, 0.0001, 5, listOf("LONDON", "NEW_YORK")),
        ForexPair("GBP/USD", "GBP", "USD", MarketCategory.MAJOR, 0.0001, 5, listOf("LONDON", "NEW_YORK")),
        ForexPair("USD/JPY", "USD", "JPY", MarketCategory.MAJOR, 0.01, 3, listOf("TOKYO", "LONDON", "NEW_YORK")),
        ForexPair("USD/CHF", "USD", "CHF", MarketCategory.MAJOR, 0.0001, 5, listOf("LONDON", "NEW_YORK")),
        ForexPair("AUD/USD", "AUD", "USD", MarketCategory.MAJOR, 0.0001, 5, listOf("SYDNEY", "TOKYO", "NEW_YORK")),
        ForexPair("NZD/USD", "NZD", "USD", MarketCategory.MAJOR, 0.0001, 5, listOf("SYDNEY", "TOKYO", "NEW_YORK")),
        ForexPair("USD/CAD", "USD", "CAD", MarketCategory.MAJOR, 0.0001, 5, listOf("NEW_YORK")),
        // Cross Pairs
        ForexPair("EUR/GBP", "EUR", "GBP", MarketCategory.CROSS, 0.0001, 5, listOf("LONDON")),
        ForexPair("EUR/JPY", "EUR", "JPY", MarketCategory.CROSS, 0.01, 3, listOf("TOKYO", "LONDON")),
        ForexPair("GBP/JPY", "GBP", "JPY", MarketCategory.CROSS, 0.01, 3, listOf("TOKYO", "LONDON")),
        ForexPair("EUR/AUD", "EUR", "AUD", MarketCategory.CROSS, 0.0001, 5, listOf("SYDNEY", "LONDON")),
        ForexPair("GBP/AUD", "GBP", "AUD", MarketCategory.CROSS, 0.0001, 5, listOf("SYDNEY", "LONDON")),
        ForexPair("AUD/JPY", "AUD", "JPY", MarketCategory.CROSS, 0.01, 3, listOf("SYDNEY", "TOKYO")),
        ForexPair("CAD/JPY", "CAD", "JPY", MarketCategory.CROSS, 0.01, 3, listOf("TOKYO", "NEW_YORK")),
        ForexPair("CHF/JPY", "CHF", "JPY", MarketCategory.CROSS, 0.01, 3, listOf("TOKYO", "LONDON")),
        // Precious Metals
        ForexPair("XAU/USD", "XAU", "USD", MarketCategory.COMMODITY, 0.01, 2, listOf("LONDON", "NEW_YORK")),
        ForexPair("XAG/USD", "XAG", "USD", MarketCategory.COMMODITY, 0.001, 3, listOf("LONDON", "NEW_YORK"))
    )
}
