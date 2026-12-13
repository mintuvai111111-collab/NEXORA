package com.nexoraradar.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexoraradar.ai.data.local.AnalysisHistoryEntity
import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.AppLanguage
import com.nexoraradar.ai.domain.model.SessionClockState
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.NavySurface
import com.nexoraradar.ai.ui.theme.ObsidianBg
import com.nexoraradar.ai.ui.theme.SignalBearish
import com.nexoraradar.ai.ui.theme.SignalBullish
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TechnicalAnalysisScreen(analysis: AnalysisResult?, language: AppLanguage) {
    val isBn = language == AppLanguage.BENGALI
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = if (isBn) "টেকনিক্যাল বিশ্লেষণ (৯ স্তর)" else "Technical Analysis (Layers 1–9)",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (analysis == null) {
            item { Text("No analysis available yet.", color = Color(0xFF94A3B8)) }
        } else {
            item {
                val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NavySurface)
                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("${analysis.symbol} · ${analysis.timeframe.code} · ${analysis.classification}", color = CyanGlow, fontWeight = FontWeight.Bold)
                    Text(
                        "Market Data: ${fmt.format(Date(analysis.marketDataTimestampMs))} · Completed: ${fmt.format(Date(analysis.analysisCompletedTimestampMs))}",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )
                    analysis.trend?.let { t ->
                        Text("EMA 9/20/50: ${"%.4f".format(t.ema9)} / ${"%.4f".format(t.ema20)} / ${"%.4f".format(t.ema50)}", color = Color.White, fontSize = 12.sp)
                        Text("EMA 100/200/SMA: ${"%.4f".format(t.ema100)} / ${"%.4f".format(t.ema200)} / ${"%.4f".format(t.sma20)} · ADX ${"%.1f".format(t.adx14)}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    analysis.momentum?.let { m ->
                        Text("RSI ${"%.1f".format(m.rsi14)} · Stoch ${"%.1f".format(m.stochasticK)}/${"%.1f".format(m.stochasticD)} · CCI ${"%.1f".format(m.cci20)} · Mom ${"%.2f".format(m.momentum10)}%", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    analysis.volatility?.let { v ->
                        Text("ATR ${"%.5f".format(v.atr14)} · HV ${"%.1f".format(v.historicalVolatilityPct)}% · State: ${v.state}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    }
                    Text(if (isBn) analysis.explanationBn else analysis.explanationEn, color = Color.White, fontSize = 12.sp)
                }
            }

            items(analysis.layers) { layer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavySurface)
                        .border(1.dp, if (layer.passed) SignalBullish.copy(alpha = 0.35f) else SignalBearish.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "L${layer.layerNumber}: ${if (isBn) layer.nameBn else layer.nameEn}",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(if (isBn) layer.noteBn else layer.noteEn, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Text(if (layer.passed) "PASS" else "WARN", color = if (layer.passed) SignalBullish else SignalBearish, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun MultiTimeframeScreen(analysis: AnalysisResult?, language: AppLanguage) {
    val isBn = language == AppLanguage.BENGALI
    val mtf = analysis?.multiTimeframe
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (isBn) "মাল্টি-টাইমফ্রেম বিশ্লেষণ (১২টি ফ্রেম)" else "Multi-Timeframe Comparison (12 Frames)",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            if (mtf != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Short: ${mtf.shortTermTrend} · Med: ${mtf.mediumTermTrend} · Long: ${mtf.longTermTrend} · Agreement: ${mtf.consistencyPct}%",
                    color = if (mtf.hasConflict) Color(0xFFF59E0B) else CyanGlow,
                    fontSize = 12.sp
                )
            }
        }
        if (mtf != null) {
            items(mtf.breakdown) { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavySurface)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isBn) item.timeframe.labelBn else item.timeframe.labelEn, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text("RSI ${"%.1f".format(item.rsi14)} · ADX ${"%.1f".format(item.trendStrengthAdx)}", color = Color(0xFF94A3B8), fontSize = 12.sp)
                    Text(item.classification.name, color = CyanGlow, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun AnalysisHistoryScreen(history: List<AnalysisHistoryEntity>, onClear: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Analysis History", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Button(onClick = onClear, colors = ButtonDefaults.buttonColors(containerColor = NavySurface)) {
                Text("Clear", color = Color(0xFFF87171))
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(history, key = { it.id }) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavySurface)
                        .padding(12.dp)
                ) {
                    Text("${item.symbol} (${item.timeframeCode}) -> ${item.classification} [${item.feedType}]", color = CyanGlow, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(item.explanationEn, color = Color(0xFFCBD5E1), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun MarketSessionClockScreen(clock: SessionClockState, language: AppLanguage) {
    val isBn = language == AppLanguage.BENGALI
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(if (isBn) "ফরেক্স মার্কেট সেশন ঘড়ি" else "Forex Market Session Clock", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("UTC: ${clock.utcTimeFormatted} · Local: ${clock.deviceTimeFormatted} · Freshness: ${clock.dataFreshnessSeconds}s", color = CyanGlow, fontSize = 12.sp)
            if (clock.isWeekendClosed) {
                Text(if (isBn) "সাপ্তাহিক ছুটি: ফরেক্স মার্কেট বন্ধ" else "Weekend Closure Active (Fri 22:00 UTC – Sun 22:00 UTC)", color = Color(0xFFF59E0B), fontSize = 12.sp)
            }
        }
        items(clock.sessions) { s ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavySurface)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(if (isBn) s.id.labelBn else s.id.labelEn, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Local ${s.localTimeFormatted} · DST: ${if (s.isDstActive) "Active" else "Std"}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                }
                Text(
                    if (s.isOpen) "OPEN" else "CLOSED",
                    color = if (s.isOpen) SignalBullish else Color(0xFF64748B),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
