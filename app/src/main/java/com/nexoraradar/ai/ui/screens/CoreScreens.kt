package com.nexoraradar.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexoraradar.ai.data.local.UserSettings
import com.nexoraradar.ai.data.local.WatchlistEntity
import com.nexoraradar.ai.domain.model.AnalysisResult
import com.nexoraradar.ai.domain.model.AppLanguage
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.Classification
import com.nexoraradar.ai.domain.model.ForexPair
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.domain.model.SessionClockState
import com.nexoraradar.ai.domain.model.SupportedMarkets
import com.nexoraradar.ai.domain.model.Timeframe
import com.nexoraradar.ai.ui.components.CandlestickChart
import com.nexoraradar.ai.ui.components.CircularAiRadar
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.NavySurface
import com.nexoraradar.ai.ui.theme.ObsidianBg
import com.nexoraradar.ai.ui.theme.PurpleGlow
import com.nexoraradar.ai.ui.theme.SignalBearish
import com.nexoraradar.ai.ui.theme.SignalBullish
import com.nexoraradar.ai.ui.theme.SignalSideways
import com.nexoraradar.ai.ui.theme.SignalWait
import com.nexoraradar.ai.ui.viewmodel.AppRoute

@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBg, Color(0xFF0A142D)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularAiRadar(state = RadarState.ANALYZING, modifier = Modifier.size(96.dp))
            Spacer(modifier = Modifier.height(20.dp))
            Text("NEXORA RADAR AI PRO", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))
            Text("Advanced Market Intelligence · v1.0", color = CyanGlow, fontSize = 12.sp)
        }
    }
}

@Composable
fun OnboardingScreen(language: AppLanguage, onComplete: () -> Unit) {
    val isBn = language == AppLanguage.BENGALI
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            CircularAiRadar(state = RadarState.SCAN_COMPLETE, modifier = Modifier.size(88.dp))
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = if (isBn) "NEXORA RADAR AI PRO-তে স্বাগতম" else "Welcome to NEXORA RADAR AI PRO",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isBn)
                    "শিক্ষামূলক ফরেক্স টেকনিক্যাল বিশ্লেষণ, ৯-স্তর বিশ্লেষণ ইঞ্জিন, ফ্লোটিং এআই রাডার এবং সেশন ঘড়ি।"
                else
                    "Educational Forex technical analysis powered by a 9-layer deterministic engine, multi-timeframe comparison, and a user-controlled floating assistant.",
                color = Color(0xFF94A3B8),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NavySurface)
                    .border(1.dp, PurpleGlow.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Text(
                    text = if (isBn)
                        "দাবিত্যাগ: এটি কোনো আর্থিক পরামর্শ দেয় না, ১০০% নিশ্চয়তা দাবি করে না এবং স্বয়ংক্রিয় ট্রেড করে না।"
                    else
                        "Educational Notice: No signal guarantees profits or predicts markets with 100% accuracy. No real-money trades are executed.",
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp
                )
            }
        }
        Button(
            onClick = onComplete,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CyanGlow, contentColor = ObsidianBg)
        ) {
            Text(if (isBn) "শুরু করুন" else "Enter Workspace", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DashboardScreen(
    settings: UserSettings,
    radarState: RadarState,
    analysis: AnalysisResult?,
    sessionClock: SessionClockState,
    onRefresh: () -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onNavigate: (AppRoute) -> Unit
) {
    val isBn = settings.language == AppLanguage.BENGALI
    val cls = analysis?.classification ?: Classification.WAIT
    val clsColor = when (cls) {
        Classification.BULLISH -> SignalBullish
        Classification.BEARISH -> SignalBearish
        Classification.SIDEWAYS -> SignalSideways
        Classification.WAIT -> SignalWait
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("NEXORA RADAR AI PRO", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${settings.selectedSymbol} · ${settings.selectedTimeframe.code} · ${analysis?.feedType?.name ?: "DEMO"}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = CyanGlow)
                }
            }
        }

        // Primary Radar Card
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(NavySurface)
                    .border(1.dp, CyanGlow.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularAiRadar(state = radarState, modifier = Modifier.size(70.dp))
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(cls.name, color = clsColor, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        text = if (isBn) (analysis?.explanationBn ?: "বিশ্লেষণ হচ্ছে...") else (analysis?.explanationEn ?: "Waiting for market data..."),
                        color = Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        maxLines = 3
                    )
                }
            }
        }

        // Timeframe Switcher
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Timeframe.entries.forEach { tf ->
                    val selected = tf == settings.selectedTimeframe
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) CyanGlow.copy(alpha = 0.2f) else NavySurface)
                            .border(1.dp, if (selected) CyanGlow else Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .clickable { onSelectTimeframe(tf) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(tf.code, color = if (selected) CyanGlow else Color(0xFF94A3B8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Quick Navigation Grid to all 15 Screens
        item {
            val destinations = listOf(
                (if (isBn) "মার্কেট ওয়াচলিস্ট" else "Forex Watchlist") to AppRoute.WATCHLIST,
                (if (isBn) "ক্যান্ডেল চার্ট" else "Chart Screen") to AppRoute.CHART,
                (if (isBn) "টেকনিক্যাল বিশ্লেষণ" else "Technical Analysis") to AppRoute.TECHNICAL_ANALYSIS,
                (if (isBn) "মাল্টি-টাইমফ্রেম" else "Multi-Timeframe") to AppRoute.MULTI_TIMEFRAME,
                (if (isBn) "ফ্লোটিং এআই সেটিংস" else "Floating AI Assistant") to AppRoute.FLOATING_SETTINGS,
                (if (isBn) "মার্কেট সেশন ঘড়ি" else "Market Session Clock") to AppRoute.SESSION_CLOCK,
                (if (isBn) "বিশ্লেষণ ইতিহাস" else "Analysis History") to AppRoute.HISTORY,
                (if (isBn) "ডেটা প্রোভাইডার" else "Data Providers") to AppRoute.DATA_PROVIDER,
                (if (isBn) "নিরাপত্তা সেটিংস" else "Security Settings") to AppRoute.SECURITY,
                (if (isBn) "নোটিফিকেশন" else "Notifications") to AppRoute.NOTIFICATIONS,
                (if (isBn) "গোপনীয়তা নীতি" else "Privacy Policy") to AppRoute.PRIVACY_POLICY,
                (if (isBn) "অ্যাপ সম্পর্কে" else "About Application") to AppRoute.ABOUT
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "UTC ${sessionClock.utcTimeFormatted} · ${sessionClock.activeOverlapEn ?: (if (sessionClock.isWeekendClosed) "Weekend Closed" else "Active Session")}",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
                )
                destinations.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (label, route) ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NavySurface)
                                    .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                                    .clickable { onNavigate(route) }
                                    .padding(14.dp)
                            ) {
                                Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WatchlistScreen(
    watchlist: List<WatchlistEntity>,
    selectedSymbol: String,
    selectedTimeframe: Timeframe,
    onSelectPair: (ForexPair) -> Unit,
    onToggleWatchlist: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val savedSet = watchlist.map { it.symbol }.toSet()
    val filtered = SupportedMarkets.defaultPairs.filter {
        query.isBlank() || it.symbol.contains(query, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyanGlow) },
            placeholder = { Text("Search Forex, XAU/USD, XAG/USD...") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(filtered, key = { it.symbol }) { pair ->
                val isSelected = pair.symbol == selectedSymbol
                val isSaved = pair.symbol in savedSet
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NavySurface)
                        .border(1.dp, if (isSelected) CyanGlow else Color(0xFF1E293B), RoundedCornerShape(12.dp))
                        .clickable { onSelectPair(pair) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(pair.symbol, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text("${pair.category.name} · ${selectedTimeframe.code}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    IconButton(onClick = { onToggleWatchlist(pair.symbol) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (isSaved) CyanGlow else Color(0xFF64748B)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ChartScreen(
    symbol: String,
    timeframe: Timeframe,
    candles: List<Candle>,
    analysis: AnalysisResult?
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("$symbol · ${timeframe.code} Chart", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(NavySurface)
                .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            CandlestickChart(
                candles = candles,
                structure = analysis?.priceStructure,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )
        }
        analysis?.priceStructure?.let { st ->
            Text(
                "Support: ${"%.4f".format(st.support)} · Resistance: ${"%.4f".format(st.resistance)} · ${st.structureType.name}",
                color = Color(0xFFCBD5E1),
                fontSize = 12.sp
            )
        }
    }
}
