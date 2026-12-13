package com.nexoraradar.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF050914)
val NavySurface = Color(0xFF0B1224)
val NavyGlass = Color(0xCC0D162E)
val CyanGlow = Color(0xFF00F0FF)
val ElectricBlue = Color(0xFF0066FF)
val PurpleGlow = Color(0xFF7C3AED)

val SignalBullish = Color(0xFF10B981)
val SignalBearish = Color(0xFFF43F5E)
val SignalSideways = Color(0xFF38BDF8)
val SignalWait = Color(0xFFF59E0B)

private val NexoraColorScheme = darkColorScheme(
    primary = CyanGlow,
    secondary = ElectricBlue,
    tertiary = PurpleGlow,
    background = ObsidianBg,
    surface = NavySurface,
    onPrimary = Color(0xFF020617),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFE2E8F0)
)

@Composable
fun NexoraRadarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NexoraColorScheme,
        content = content
    )
}
