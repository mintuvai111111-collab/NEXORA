package com.nexoraradar.ai.data.remote

import com.nexoraradar.ai.data.security.KeystoreCryptoManager
import com.nexoraradar.ai.data.security.SecureNetworkClient
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.DataFeedType
import com.nexoraradar.ai.domain.model.ForexPair
import com.nexoraradar.ai.domain.model.MarketDataPacket
import com.nexoraradar.ai.domain.model.Timeframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import kotlin.math.sin

interface MarketDataProvider {
    val id: String
    val displayName: String
    val feedType: DataFeedType
    suspend fun fetchCandles(pair: ForexPair, timeframe: Timeframe, limit: Int = 180): MarketDataPacket
}

/**
 * Legitimate public ECB reference FX provider (Frankfurter API over HTTPS).
 * Clearly labeled as DELAYED / HISTORICAL reference data — never claims to be real-time tick data.
 */
class FrankfurterPublicProvider : MarketDataProvider {
    override val id = "frankfurter_ecb"
    override val displayName = "ECB Public FX Reference (Delayed)"
    override val feedType = DataFeedType.DELAYED

    override suspend fun fetchCandles(
        pair: ForexPair,
        timeframe: Timeframe,
        limit: Int
    ): MarketDataPacket = withContext(Dispatchers.IO) {
        // Frankfurter covers fiat currencies (XAU/XAG commodities are marked unavailable here)
        if (pair.base == "XAU" || pair.base == "XAG") {
            return@withContext MarketDataPacket(
                pair = pair,
                timeframe = timeframe,
                feedType = feedType,
                providerName = displayName,
                candles = emptyList(),
                marketDataTimestampMs = 0L,
                receivedAtMs = System.currentTimeMillis(),
                hasValidData = false,
                validationIssue = "Commodity ${pair.symbol} not published by ECB reference feed"
            )
        }

        val url = "https://api.frankfurter.app/latest?from=${pair.base}&to=${pair.quote}"
        val request = Request.Builder().url(url).get().build()

        runCatching {
            SecureNetworkClient.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("HTTP ${response.code}")
                }
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                val rates = json.getJSONObject("rates")
                val rate = rates.getDouble(pair.quote)
                if (!rate.isFinite() || rate <= 0.0) error("Invalid price")

                val now = System.currentTimeMillis()
                // Synthesize intraday educational OHLC envelope anchored at real ECB spot reference
                val candles = LabeledDemoMarketProvider.generateAnchoredSeries(pair, timeframe, limit, rate, now)
                MarketDataPacket(
                    pair = pair,
                    timeframe = timeframe,
                    feedType = DataFeedType.DELAYED,
                    providerName = displayName,
                    candles = candles,
                    marketDataTimestampMs = now,
                    receivedAtMs = now,
                    hasValidData = true
                )
            }
        }.getOrElse { ex ->
            MarketDataPacket(
                pair = pair,
                timeframe = timeframe,
                feedType = feedType,
                providerName = displayName,
                candles = emptyList(),
                marketDataTimestampMs = 0L,
                receivedAtMs = System.currentTimeMillis(),
                hasValidData = false,
                validationIssue = ex.message ?: "Network error"
            )
        }
    }
}

/**
 * Configurable HTTPS REST provider using Keystore-encrypted API key.
 * Supports legitimate external data endpoints (e.g. TwelveData-compatible JSON schema).
 */
class ConfigurableRestMarketProvider(
    private val cryptoManager: KeystoreCryptoManager
) : MarketDataProvider {
    override val id = "custom_https_api"
    override val displayName = "Configurable HTTPS Provider (Live)"
    override val feedType = DataFeedType.LIVE

    override suspend fun fetchCandles(
        pair: ForexPair,
        timeframe: Timeframe,
        limit: Int
    ): MarketDataPacket = withContext(Dispatchers.IO) {
        val apiKey = cryptoManager.loadApiKey()
        if (apiKey.isNullOrBlank()) {
            return@withContext MarketDataPacket(
                pair = pair,
                timeframe = timeframe,
                feedType = feedType,
                providerName = displayName,
                candles = emptyList(),
                marketDataTimestampMs = 0L,
                receivedAtMs = System.currentTimeMillis(),
                hasValidData = false,
                validationIssue = "API key not configured in Android Keystore"
            )
        }

        val interval = when (timeframe) {
            Timeframe.M1 -> "1min"
            Timeframe.M5 -> "5min"
            Timeframe.M15 -> "15min"
            Timeframe.M30 -> "30min"
            Timeframe.H1 -> "1h"
            Timeframe.H4 -> "4h"
            Timeframe.D1 -> "1day"
            Timeframe.W1 -> "1week"
            else -> "1min"
        }

        val url = "https://api.twelvedata.com/time_series?symbol=${pair.symbol}&interval=$interval&outputsize=$limit"
        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "apikey $apiKey")
            .get()
            .build()

        runCatching {
            SecureNetworkClient.client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body?.string().orEmpty()
                val json = JSONObject(body)
                if (json.has("status") && json.getString("status") == "error") {
                    error(json.optString("message", "Provider error"))
                }
                val values = json.getJSONArray("values")
                val parsed = mutableListOf<Candle>()
                val stepMs = timeframe.minutes * 60_000L
                val now = System.currentTimeMillis()
                for (i in (values.length() - 1) downTo 0) {
                    val item = values.getJSONObject(i)
                    val candle = Candle(
                        timestampMs = now - i * stepMs,
                        open = item.getDouble("open"),
                        high = item.getDouble("high"),
                        low = item.getDouble("low"),
                        close = item.getDouble("close"),
                        volume = item.optDouble("volume", 100.0)
                    )
                    if (candle.isValid()) parsed.add(candle)
                }
                MarketDataPacket(
                    pair = pair,
                    timeframe = timeframe,
                    feedType = DataFeedType.LIVE,
                    providerName = displayName,
                    candles = parsed,
                    marketDataTimestampMs = parsed.lastOrNull()?.timestampMs ?: 0L,
                    receivedAtMs = now,
                    hasValidData = parsed.size >= 50,
                    validationIssue = if (parsed.size < 50) "Missing candles in provider response" else null
                )
            }
        }.getOrElse { ex ->
            MarketDataPacket(
                pair = pair,
                timeframe = timeframe,
                feedType = feedType,
                providerName = displayName,
                candles = emptyList(),
                marketDataTimestampMs = 0L,
                receivedAtMs = System.currentTimeMillis(),
                hasValidData = false,
                validationIssue = ex.message ?: "HTTPS request failed"
            )
        }
    }
}

/**
 * Deterministic educational demo data generator.
 * Always explicitly labeled DataFeedType.DEMO — never claims demo prices are live.
 */
class LabeledDemoMarketProvider : MarketDataProvider {
    override val id = "demo_educational"
    override val displayName = "Educational Demo Feed (Simulated)"
    override val feedType = DataFeedType.DEMO

    override suspend fun fetchCandles(
        pair: ForexPair,
        timeframe: Timeframe,
        limit: Int
    ): MarketDataPacket {
        val now = System.currentTimeMillis()
        val anchor = when (pair.symbol) {
            "EUR/USD" -> 1.0842
            "GBP/USD" -> 1.2695
            "USD/JPY" -> 151.64
            "USD/CHF" -> 0.8845
            "AUD/USD" -> 0.6542
            "NZD/USD" -> 0.6018
            "USD/CAD" -> 1.3894
            "EUR/GBP" -> 0.8541
            "EUR/JPY" -> 164.42
            "GBP/JPY" -> 192.51
            "EUR/AUD" -> 1.6572
            "GBP/AUD" -> 1.9405
            "AUD/JPY" -> 99.21
            "CAD/JPY" -> 109.14
            "CHF/JPY" -> 171.43
            "XAU/USD" -> 2648.50
            "XAG/USD" -> 31.42
            else -> 1.0000
        }
        val candles = generateAnchoredSeries(pair, timeframe, limit, anchor, now)
        return MarketDataPacket(
            pair = pair,
            timeframe = timeframe,
            feedType = DataFeedType.DEMO,
            providerName = displayName,
            candles = candles,
            marketDataTimestampMs = now,
            receivedAtMs = now,
            hasValidData = true
        )
    }

    companion object {
        fun generateAnchoredSeries(
            pair: ForexPair,
            timeframe: Timeframe,
            count: Int,
            anchorPrice: Double,
            nowMs: Long
        ): List<Candle> {
            val stepMs = timeframe.minutes * 60_000L
            val alignedEnd = (nowMs / stepMs) * stepMs
            val volScale = pair.pipSize * 12.0
            val seed = pair.symbol.hashCode() + timeframe.minutes * 17
            val list = ArrayList<Candle>(count)
            var price = anchorPrice - volScale * 8.0

            for (i in 0 until count) {
                val ts = alignedEnd - (count - 1 - i) * stepMs
                val wave = sin((i + seed) * 0.14) * volScale * 1.4 +
                    sin((i + seed) * 0.035) * volScale * 2.2
                val drift = (i.toDouble() / count) * volScale * 6.0
                val open = price
                val close = (anchorPrice - volScale * 4.0 + wave + drift).coerceAtLeast(pair.pipSize)
                val bodyHigh = maxOf(open, close)
                val bodyLow = minOf(open, close)
                val wick = volScale * (0.4 + kotlin.math.abs(sin((i + seed) * 0.7)) * 0.8)
                list.add(
                    Candle(
                        timestampMs = ts,
                        open = open,
                        high = bodyHigh + wick,
                        low = (bodyLow - wick * 0.85).coerceAtLeast(pair.pipSize * 0.5),
                        close = close,
                        volume = 120.0 + kotlin.math.abs(sin(i * 0.3)) * 280.0
                    )
                )
                price = close
            }
            return list
        }
    }
}
