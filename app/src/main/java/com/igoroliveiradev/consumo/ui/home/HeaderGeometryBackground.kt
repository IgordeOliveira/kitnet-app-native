package com.igoroliveiradev.consumo.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import com.igoroliveiradev.consumo.ui.theme.UtilityColors

private const val VIEW_W = 360f
private const val VIEW_H = 240f

/**
 * Formas decorativas do header (porta de `HeaderGeometryBackground.tsx`): o SVG 360×240 é
 * desenhado com `preserveAspectRatio="xMidYMid slice"` (cobre a área, centralizado, cortando o excesso).
 */
@Composable
fun HeaderGeometryBackground(
    modifier: Modifier = Modifier,
    energyTint: Color = UtilityColors.Energy,
    waterTint: Color = UtilityColors.Water,
) {
    Canvas(modifier) {
        val s = maxOf(size.width / VIEW_W, size.height / VIEW_H)
        val dx = (size.width - VIEW_W * s) / 2f
        val dy = (size.height - VIEW_H * s) / 2f
        clipRect {
            translate(dx, dy) {
                scale(s, s, pivot = Offset.Zero) {
                    drawGeometry(energyTint, waterTint)
                }
            }
        }
    }
}

private fun DrawScope.drawGeometry(energy: Color, water: Color) {
    drawRect(
        brush = Brush.linearGradient(
            0f to energy.copy(alpha = 0.2f),
            0.55f to Color.White.copy(alpha = 0f),
            1f to water.copy(alpha = 0.16f),
            start = Offset.Zero,
            end = Offset(VIEW_W, VIEW_H),
        ),
        size = androidx.compose.ui.geometry.Size(VIEW_W, VIEW_H),
    )

    circle(energy, 0.16f, 180f, -28f, 64f)
    circle(energy, 0.2f, 318f, 8f, 78f)
    circle(water, 0.18f, 24f, 52f, 58f)
    circle(water, 0.1f, 200f, 228f, 64f)

    // M-16 128 Q 100 72 188 108 T 376 76 L 376 -8 L -16 -8 Z  (o T reflete o controle: 276,144)
    drawPath(
        Path().apply {
            moveTo(-16f, 128f)
            quadraticTo(100f, 72f, 188f, 108f)
            quadraticTo(276f, 144f, 376f, 76f)
            lineTo(376f, -8f)
            lineTo(-16f, -8f)
            close()
        },
        color = energy,
        alpha = 0.12f,
    )
    drawPath(polygon(0f to 168f, 360f to 118f, 360f to 260f, 0f to 260f), color = water, alpha = 0.09f)

    drawPath(polygon(286f to 20f, 304f to 38f, 286f to 56f, 268f to 38f), color = energy, alpha = 0.16f)
    drawPath(polygon(52f to 148f, 66f to 162f, 52f to 176f, 38f to 162f), color = water, alpha = 0.14f)
    drawPath(polygon(232f to 52f, 246f to 66f, 232f to 80f, 218f to 66f), color = water, alpha = 0.1f)

    circle(energy, 0.22f, 148f, 36f, 5f)
    circle(water, 0.2f, 312f, 132f, 4f)
    circle(energy, 0.14f, 88f, 196f, 6f)
}

private fun DrawScope.circle(color: Color, alpha: Float, cx: Float, cy: Float, r: Float) =
    drawCircle(color = color, radius = r, center = Offset(cx, cy), alpha = alpha)

private fun polygon(vararg points: Pair<Float, Float>) = Path().apply {
    points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x, y) else lineTo(x, y) }
    close()
}
