package com.nexoraradar.ai.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.nexoraradar.ai.domain.model.RadarState
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.ElectricBlue
import com.nexoraradar.ai.ui.theme.PurpleGlow
import com.nexoraradar.ai.ui.theme.SignalBullish
import com.nexoraradar.ai.ui.theme.SignalWait
import kotlin.math.cos
import kotlin.math.sin

/**
 * Original 70dp Circular AI Radar:
 * - Multiple concentric rings
 * - Glowing central point
 * - Rotating scanning beam ONLY during ANALYZING (stops cleanly when complete)
 * - Neon cyan/blue gradients + purple outer glow
 * - Orbital particles & distinct state visuals (IDLE, ANALYZING, SCAN_COMPLETE, WAIT, DATA_UNAVAILABLE)
 */
@Composable
fun CircularAiRadar(
    state: RadarState,
    modifier: Modifier = Modifier.size(70.dp)
) {
    val transition = rememberInfiniteTransition(label = "nexora_radar_anim")
    val sweepAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_sweep"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "radar_pulse"
    )

    val primaryColor = when (state) {
        RadarState.IDLE -> ElectricBlue
        RadarState.ANALYZING -> CyanGlow
        RadarState.SCAN_COMPLETE -> SignalBullish
        RadarState.WAIT -> SignalWait
        RadarState.DATA_UNAVAILABLE -> Color(0xFFEF4444)
    }

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle purple outer holographic glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(PurpleGlow.copy(alpha = 0.28f), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Concentric rings
        val ringFractions = listOf(0.92f, 0.72f, 0.50f, 0.28f)
        ringFractions.forEachIndexed { idx, frac ->
            drawCircle(
                color = if (idx == 0) PurpleGlow.copy(alpha = 0.65f) else primaryColor.copy(alpha = 0.45f - idx * 0.06f),
                radius = radius * frac,
                center = center,
                style = Stroke(width = if (idx == 0) 1.8f else 1.2f)
            )
        }

        // Precision crosshairs
        drawLine(
            color = primaryColor.copy(alpha = 0.22f),
            start = Offset(center.x - radius * 0.88f, center.y),
            end = Offset(center.x + radius * 0.88f, center.y),
            strokeWidth = 0.9f
        )
        drawLine(
            color = primaryColor.copy(alpha = 0.22f),
            start = Offset(center.x, center.y - radius * 0.88f),
            end = Offset(center.x, center.y + radius * 0.88f),
            strokeWidth = 0.9f
        )

        // Rotating scanning beam ONLY while analyzing (stops on completion)
        if (state == RadarState.ANALYZING) {
            rotate(degrees = sweepAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to Color.Transparent,
                        0.78f to Color.Transparent,
                        0.96f to CyanGlow.copy(alpha = 0.45f),
                        1.0f to ElectricBlue.copy(alpha = 0.85f),
                        center = center
                    ),
                    startAngle = -60f,
                    sweepAngle = 60f,
                    useCenter = true,
                    topLeft = Offset(center.x - radius * 0.9f, center.y - radius * 0.9f),
                    size = Size(radius * 1.8f, radius * 1.8f)
                )
            }
        } else if (state == RadarState.SCAN_COMPLETE) {
            drawArc(
                color = SignalBullish.copy(alpha = 0.8f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
                size = Size(radius * 1.84f, radius * 1.84f),
                style = Stroke(width = 2.4f, cap = StrokeCap.Round)
            )
        }

        // Small orbital particles
        if (state != RadarState.DATA_UNAVAILABLE) {
            val baseDeg = if (state == RadarState.ANALYZING) sweepAngle else 35f
            listOf(0.55f to 0f, 0.76f to 130f, 0.40f to 245f).forEach { (dist, offsetDeg) ->
                val rad = Math.toRadians((baseDeg + offsetDeg).toDouble())
                val px = center.x + (radius * dist * cos(rad)).toFloat()
                val py = center.y + (radius * dist * sin(rad)).toFloat()
                drawCircle(
                    color = primaryColor.copy(alpha = 0.85f * pulse),
                    radius = 2.2f,
                    center = Offset(px, py)
                )
            }
        }

        // Glowing central point
        val coreAlpha = if (state == RadarState.ANALYZING) pulse else 0.9f
        drawCircle(
            color = primaryColor.copy(alpha = 0.35f * coreAlpha),
            radius = radius * 0.17f,
            center = center
        )
        drawCircle(
            color = if (state == RadarState.DATA_UNAVAILABLE) Color(0xFFEF4444) else Color.White,
            radius = radius * 0.08f,
            center = center
        )
    }
}
