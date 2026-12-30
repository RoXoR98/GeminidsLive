package com.geminids.live.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.geminids.live.astronomy.ForecastSlot
import com.geminids.live.ui.theme.AppType
import com.geminids.live.ui.theme.AppType.tabular
import com.geminids.live.ui.theme.LocalPalette
import com.geminids.live.ui.theme.Space
import kotlin.math.max

@Composable
fun HourlyRateChart(
    slots: List<ForecastSlot>,
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalPalette.current
    val maxVal = max(1, slots.maxOfOrNull { it.idealZhr.toInt() } ?: 150)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Space.xs)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
        ) {
            val count = slots.size.coerceAtLeast(1)
            val gap = 8.dp.toPx()
            val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(4f)
            val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

            slots.forEachIndexed { idx, slot ->
                val frac = (slot.idealZhr / maxVal.toDouble()).toFloat().coerceIn(0.06f, 1f)
                val barHeight = size.height * frac
                val x = idx * (barWidth + gap)
                val y = size.height - barHeight
                val isSelected = idx == selectedIndex
                drawRoundRect(
                    color = if (isSelected) palette.accent else palette.border,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = radius
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            listOf(0, 3, 6, 9, 11).forEach { i ->
                slots.getOrNull(i)?.let { slot ->
                    Text(
                        text = slot.label,
                        style = AppType.caption.tabular(),
                        color = if (i == selectedIndex) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}
