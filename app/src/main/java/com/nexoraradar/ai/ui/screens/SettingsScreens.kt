package com.nexoraradar.ai.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexoraradar.ai.data.local.UserSettings
import com.nexoraradar.ai.domain.model.AppLanguage
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.NavySurface
import com.nexoraradar.ai.ui.theme.ObsidianBg

@Composable
fun FloatingBotSettingsScreen(
    settings: UserSettings,
    onToggleService: (Boolean) -> Unit,
    onUpdateControls: (Boolean?, Boolean?, Boolean?, Int?) -> Unit
) {
    val context = LocalContext.current
    val hasOverlayPermission = Settings.canDrawOverlays(context)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Floating AI Assistant (180dp × 230dp)", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Overlay Permission: ${if (hasOverlayPermission) "GRANTED" else "REQUIRED"}",
            color = if (hasOverlayPermission) Color(0xFF10B981) else Color(0xFFF59E0B),
            fontSize = 12.sp
        )
        if (!hasOverlayPermission) {
            Button(
                onClick = {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                    context.startActivity(intent)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyanGlow, contentColor = ObsidianBg)
            ) {
                Text("Grant Overlay Permission", fontWeight = FontWeight.Bold)
            }
        }
        SettingSwitchRow("Enable Floating AI Bot", settings.floatingEnabled) { onToggleService(it) }
        SettingSwitchRow("Lock Floating Position", settings.floatingLocked) { onUpdateControls(it, null, null, null) }
        SettingSwitchRow("Minimize to 70dp Radar Bubble", settings.floatingMinimized) { onUpdateControls(null, it, null, null) }
        SettingSwitchRow("Hide Floating Panel", settings.floatingHidden) { onUpdateControls(null, null, it, null) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NavySurface)
                .padding(14.dp)
        ) {
            Text("Panel Opacity: ${settings.floatingOpacityPct}%", color = Color.White, fontSize = 13.sp)
            Slider(
                value = settings.floatingOpacityPct.toFloat(),
                onValueChange = { onUpdateControls(null, null, null, it.toInt()) },
                valueRange = 55f..100f
            )
        }
    }
}

@Composable
fun DataProviderSettingsScreen(
    settings: UserSettings,
    hasApiKey: Boolean,
    onSelectProvider: (String) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onClearApiKey: () -> Unit
) {
    var keyInput by remember { mutableStateOf("") }
    val providers = listOf(
        Triple("demo_educational", "Educational Demo Feed (DEMO)", "Offline-safe simulated OHLCV candles, clearly labeled DEMO."),
        Triple("frankfurter_ecb", "ECB Public Reference (DELAYED)", "Legitimate HTTPS public spot FX rate via api.frankfurter.app."),
        Triple("custom_https_api", "Configurable HTTPS Provider (LIVE)", "Uses Android Keystore encrypted API key over TLS 1.2/1.3.")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Market Data Providers", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        providers.forEach { (id, title, desc) ->
            val selected = settings.providerId == id
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NavySurface)
                    .border(1.dp, if (selected) CyanGlow else Color(0xFF1E293B), RoundedCornerShape(12.dp))
                    .clickable { onSelectProvider(id) }
                    .padding(14.dp)
            ) {
                Text(title, color = if (selected) CyanGlow else Color.White, fontWeight = FontWeight.Bold)
                Text(desc, color = Color(0xFF94A3B8), fontSize = 12.sp)
            }
        }

        OutlinedTextField(
            value = keyInput,
            onValueChange = { keyInput = it },
            label = { Text("HTTPS Provider API Key (Stored in Android Keystore)") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onSaveApiKey(keyInput); keyInput = "" }) {
                Text("Encrypt & Save Key")
            }
            if (hasApiKey) {
                Button(onClick = onClearApiKey, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7F1D1D))) {
                    Text("Clear Key")
                }
            }
        }
    }
}

@Composable
fun SecuritySettingsScreen(
    settings: UserSettings,
    hasApiKey: Boolean,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetStrictTls: (Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Security & Language Settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Android Keystore AES-256-GCM: ${if (hasApiKey) "Key Stored Encrypted" else "No Key Stored"}", color = CyanGlow, fontSize = 12.sp)
        SettingSwitchRow("Enforce Strict TLS 1.2 / 1.3 & HTTPS-Only", settings.strictTlsPinning, onSetStrictTls)

        Text("Application Language / ভাষা", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppLanguage.entries.forEach { lang ->
                val selected = settings.language == lang
                Button(
                    onClick = { onSetLanguage(lang) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (selected) CyanGlow else NavySurface,
                        contentColor = if (selected) ObsidianBg else Color.White
                    )
                ) {
                    Text(lang.displayName)
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    settings: UserSettings,
    onUpdate: (Boolean, Boolean, Boolean) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Notification Settings", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        SettingSwitchRow("Enable Educational Alerts", settings.notificationsEnabled) {
            onUpdate(it, settings.notifyOnHighVolatility, settings.notifyOnSignalChange)
        }
        SettingSwitchRow("High Volatility Warning", settings.notifyOnHighVolatility) {
            onUpdate(settings.notificationsEnabled, it, settings.notifyOnSignalChange)
        }
        SettingSwitchRow("Classification Change Alert", settings.notifyOnSignalChange) {
            onUpdate(settings.notificationsEnabled, settings.notifyOnHighVolatility, it)
        }
    }
}

@Composable
fun PrivacyPolicyScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Privacy Policy", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "NEXORA RADAR AI PRO processes all technical calculations locally on your device. " +
                "The app never captures screen content from other applications, never accesses private brokerage accounts, " +
                "never logs sensitive API credentials, and stores optional API keys exclusively using Android Keystore AES-256-GCM encryption. " +
                "Overlay and notification permissions remain strictly under user control.",
            color = Color(0xFFCBD5E1),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("NEXORA RADAR AI PRO · Version 1.0", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Advanced Market Intelligence", color = CyanGlow, fontSize = 13.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            "Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Coroutines/Flow, and Android Keystore. " +
                "All technical indicators and classifications are strictly educational and never promise guaranteed profits.",
            color = Color(0xFFCBD5E1),
            fontSize = 13.sp,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NavySurface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
