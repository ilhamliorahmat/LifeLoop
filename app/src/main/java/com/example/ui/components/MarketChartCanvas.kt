package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.model.OhlcCandle
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldPrimary
import kotlin.math.abs
import kotlin.math.max

@Composable
fun MarketSparkline(
    candles: List<OhlcCandle>,
    isPositive: Boolean,
    modifier: Modifier = Modifier
) {
    val lineColor = if (isPositive) EmeraldPrimary else CrimsonAlert
    val desc = if (isPositive) "Price trend up" else "Price trend down"
    Canvas(
        modifier = modifier.semantics { contentDescription = desc }
    ) {
        if (candles.isEmpty()) return@Canvas
        val closes = candles.map { it.close }
        if (closes.size == 1) {
            drawLine(
                color = lineColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = 2.dp.toPx()
            )
            return@Canvas
        }
        val minV = closes.minOrNull() ?: 0.0
        val maxV = closes.maxOrNull() ?: 1.0
        val range = (maxV - minV).takeIf { it > 0.0001 } ?: 1.0
        val stepX = size.width / (closes.size - 1).coerceAtLeast(1)

        val linePath = Path()
        closes.forEachIndexed { idx, value ->
            val x = idx * stepX
            val norm = ((value - minV) / range).toFloat()
            val y = size.height - (norm * size.height * 0.84f + size.height * 0.08f)
            if (idx == 0) linePath.moveTo(x, y) else linePath.lineTo(x, y)
        }
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun MarketDetailedChart(
    candles: List<OhlcCandle>,
    candlestickMode: Boolean,
    isPositive: Boolean,
    gridColor: Color,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(148.dp)
) {
    val accent = if (isPositive) EmeraldPrimary else CrimsonAlert
    Canvas(
        modifier = modifier.semantics {
            contentDescription = if (candlestickMode) "OHLC candlestick chart" else "Price line chart"
        }
    ) {
        if (candles.isEmpty()) return@Canvas
        // Subtle horizontal guide lines
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(
                color = gridColor.copy(alpha = 0.35f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx()
            )
        }

        val minV = candles.minOf { minOf(it.low, it.close, it.open) }
        val maxV = candles.maxOf { maxOf(it.high, it.close, it.open) }
        val range = (maxV - minV).takeIf { it > 0.0001 } ?: 1.0

        fun yFor(v: Double): Float {
            val norm = ((v - minV) / range).toFloat().coerceIn(0f, 1f)
            return size.height - (norm * size.height * 0.84f + size.height * 0.08f)
        }

        if (!candlestickMode) {
            val stepX = size.width / (candles.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()
            candles.forEachIndexed { idx, c ->
                val x = idx * stepX
                val y = yFor(c.close)
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, size.height)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo((candles.size - 1) * stepX, size.height)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent)
                )
            )
            drawPath(
                path = linePath,
                color = accent,
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
        } else {
            val slotW = size.width / candles.size.coerceAtLeast(1)
            val bodyW = (slotW * 0.56f).coerceIn(2.dp.toPx(), 12.dp.toPx())
            candles.forEachIndexed { idx, c ->
                val centerX = idx * slotW + slotW / 2f
                val bull = c.close >= c.open
                val col = if (bull) EmeraldPrimary else CrimsonAlert
                drawLine(
                    color = col,
                    start = Offset(centerX, yFor(c.high)),
                    end = Offset(centerX, yFor(c.low)),
                    strokeWidth = 1.4.dp.toPx()
                )
                val topY = yFor(max(c.open, c.close))
                val botY = yFor(minOf(c.open, c.close))
                val height = max(abs(botY - topY), 2.dp.toPx())
                drawRect(
                    color = col,
                    topLeft = Offset(centerX - bodyW / 2f, topY),
                    size = Size(bodyW, height)
                )
            }
        }
    }
}
