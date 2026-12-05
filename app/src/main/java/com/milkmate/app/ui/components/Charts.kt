package com.milkmate.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.milkmate.app.domain.model.ChartBar
import com.milkmate.app.ui.theme.AccentCyan
import com.milkmate.app.ui.theme.AccentIndigo
import com.milkmate.app.ui.theme.Spacing
import com.milkmate.app.util.Formatters

/**
 * Vertical bar chart drawn entirely with Canvas so it stays crisp and cheap on
 * low-RAM devices (no heavy charting library). Bars animate in on first frame.
 */
@Composable
fun BarChart(
    bars: List<ChartBar>,
    modifier: Modifier = Modifier,
    barColorTop: Color = AccentIndigo,
    barColorBottom: Color = AccentCyan,
    highlightLast: Boolean = true,
    valueFormatter: (Double) -> String = { Formatters.compactMoney(it) }
) {
    if (bars.isEmpty()) return
    val maxValue = (bars.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650),
        label = "barProgress"
    )

    Column(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val count = bars.size
            val gap = size.width * 0.04f / (count.coerceAtLeast(1))
            val slot = size.width / count
            val barWidth = (slot - gap * 2).coerceAtLeast(6f)
            val chartHeight = size.height
            val gridColor = Color(0xFF2A3547)

            // Horizontal guide lines.
            for (i in 1..3) {
                val y = chartHeight * i / 4f
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 12f))
                )
            }

            bars.forEachIndexed { index, bar ->
                val ratio = (bar.value / maxValue).toFloat().coerceIn(0f, 1f) * progress
                val h = (chartHeight * 0.86f) * ratio
                val left = index * slot + gap
                val top = chartHeight - h
                val isLast = highlightLast && index == count - 1
                val base = if (isLast) barColorTop else barColorTop.copy(alpha = 0.55f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(base, barColorBottom.copy(alpha = if (isLast) 1f else 0.5f)),
                        startY = top,
                        endY = chartHeight
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, h.coerceAtLeast(2f)),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        Spacer(Modifier.height(Spacing.xs))
        Row(modifier = Modifier.fillMaxWidth()) {
            bars.forEach { bar ->
                Text(
                    text = bar.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** Compact horizontal progress meter used on the payment reminder card. */
@Composable
fun ProgressMeter(
    fraction: Float,
    modifier: Modifier = Modifier,
    track: Color = Color(0xFF2A3547),
    fill: Brush = Brush.horizontalGradient(listOf(AccentIndigo, AccentCyan))
) {
    val animated by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = tween(650),
        label = "meter"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = track,
            size = size,
            cornerRadius = CornerRadius(radius, radius)
        )
        val w = size.width * animated
        if (w > 0f) {
            drawRoundRect(
                brush = fill,
                size = Size(w, size.height),
                cornerRadius = CornerRadius(radius, radius)
            )
        }
    }
}

/** Thin sparkline-style line used to decorate stat cards. */
@Composable
fun Sparkline(
    values: List<Double>,
    modifier: Modifier = Modifier,
    color: Color = AccentCyan
) {
    if (values.size < 2) return
    val max = values.max()
    val min = values.min()
    val range = (max - min).coerceAtLeast(1.0)
    Canvas(modifier = modifier) {
        val step = size.width / (values.size - 1)
        val points = values.mapIndexed { i, v ->
            Offset(i * step, (size.height * (1 - (v - min) / range)).toFloat())
        }
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(path, color = color, style = Stroke(width = 3f))
    }
}

/** A single labelled row of horizontal bars, used by analytics reports. */
@Composable
fun HorizontalBar(
    label: String,
    value: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color = AccentIndigo
) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xs)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Text(value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(Spacing.xxs))
        ProgressMeter(fraction = fraction, fill = Brush.horizontalGradient(listOf(color, color.copy(alpha = 0.5f))))
    }
}
