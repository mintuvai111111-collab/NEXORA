package com.nexoraradar.ai.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nexoraradar.ai.domain.engine.TechnicalIndicators
import com.nexoraradar.ai.domain.model.Candle
import com.nexoraradar.ai.domain.model.PriceStructure
import com.nexoraradar.ai.ui.theme.CyanGlow
import com.nexoraradar.ai.ui.theme.PurpleGlow
import com.nexoraradar.ai.ui.theme.SignalBearish
import com.nexoraradar.ai.ui.theme.SignalBullish
import kotlin.math.max

@Composable
fun CandlestickChart(
    candles: List<Candle>,
    structure: PriceStructure?,
    showEma20: Boolean = true,
    showEma50: Boolean = true,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(240.dp)
) {
    val visible = candles.takeLast(55)
    if (visible.isEmpty()) return

    val closes = candles.map { it.close }
    val ema20Series = TechnicalIndicators.emaSeries(closes, 20)
    val ema50Series = TechnicalIndicators.emaSeries(closes, 50)

    Canvas(modifier = modifier) {
        val minPrice = visible.minOf { it.low }
        val maxPrice = visible.maxOf { it.high }
        val range = max(1e-6, maxPrice - minPrice)

        fun yFor(price: Double): Float {
            return (size.height - ((price - minPrice) / range) * size.height * 0.88f - size.height * 0.06f).toFloat()
        }

        // Subtle horizontal grid lines
        repeat(4) { step ->
            val y = size.height * (0.15f + step * 0.22f)
            drawLine(
                color = Color(0x1E94A3B8),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f
            )
        }

        // Support & Resistance levels
        structure?.let { st ->
            if (st.resistance in minPrice..maxPrice) {
                drawLine(
                    color = SignalBearish.copy(alpha = 0.55f),
                    start = Offset(0f, yFor(st.resistance)),
                    end = Offset(size.width, yFor(st.resistance)),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }
            if (st.support in minPrice..maxPrice) {
                drawLine(
                    color = SignalBullish.copy(alpha = 0.55f),
                    start = Offset(0f, yFor(st.support)),
                    end = Offset(size.width, yFor(st.support)),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                )
            }
        }

        val slotW = size.width / visible.size
        val candleW = max(3f, slotW * 0.62f)

        visible.forEachIndexed { idx, c ->
            val cx = idx * slotW + slotW / 2f
            val isBull = c.close >= c.open
            val color = if (isBull) SignalBullish else SignalBearish

            drawLine(
                color = color,
                start = Offset(cx, yFor(c.high)),
                end = Offset(cx, yFor(c.low)),
                strokeWidth = 1.6f
            )

            val top = yFor(maxOf(c.open, c.close))
            val bottom = yFor(minOf(c.open, c.close))
            drawRect(
                color = color,
                topLeft = Offset(cx - candleW / 2f, top),
                size = Size(candleW, max(2f, bottom - top))
            )
        }

        // EMA 20 overlay
        if (showEma20 && ema20Series.size >= visible.size) {
            val tail20 = ema20Series.takeLast(visible.size)
            val path = Path()
            tail20.forEachIndexed { i, v ->
                val x = i * slotW + slotW / 2f
                val y = yFor(v)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = CyanGlow, style = Stroke(width = 2.2f))
        }

        // EMA 50 overlay
        if (showEma50 && ema50Series.size >= visible.size) {
            val tail50 = ema50Series.takeLast(visible.size)
            val path = Path()
            tail50.forEachIndexed { i, v ->
                val x = i * slotW + slotW / 2f
                val y = yFor(v)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color = PurpleGlow, style = Stroke(width = 2.2f))
        }
    }
}
