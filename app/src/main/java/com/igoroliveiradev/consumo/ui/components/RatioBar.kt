package com.igoroliveiradev.consumo.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import kotlin.math.roundToInt

/** Limita a razão a 0..1; não finito vira 0 (igual ao original). */
internal fun safeRatio(ratio: Double): Float =
    if (ratio.isFinite()) ratio.coerceIn(0.0, 1.0).toFloat() else 0f

internal fun ratioLabel(ratio: Double): String =
    "Kitnet: ${(safeRatio(ratio) * 100).roundToInt()}% do consumo total"

/** Porta de `kitnetapp/src/components/RatioBar.tsx`. */
@Composable
fun RatioBar(ratio: Double, modifier: Modifier = Modifier) {
    val progress = safeRatio(ratio)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            ratioLabel(ratio),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun RatioBarPreview() {
    ConsumoTheme {
        RatioBar(ratio = 0.35, modifier = Modifier.padding(16.dp))
    }
}
