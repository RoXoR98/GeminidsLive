package com.geminids.live.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geminids.live.ui.theme.LocalPalette
import com.geminids.live.ui.theme.Radii

/**
 * Liquid Glass container strictly for floating chrome:
 * translucent tint, edge-refraction hairline rim, top specular highlight,
 * concentric corner radii, ZERO drop shadows.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = Radii.outer,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(palette.glassRimTop, palette.glassRimBottom)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.glassFill, shape)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
            .drawBehind {
                // Subtle top specular highlight inset from the rounded corners
                val inset = cornerRadius.toPx() * 0.65f
                drawLine(
                    color = palette.specular,
                    start = Offset(inset, 1f),
                    end = Offset((size.width - inset).coerceAtLeast(inset), 1f),
                    strokeWidth = 1.dp.toPx()
                )
            },
        content = content
    )
}
