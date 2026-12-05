package com.igoroliveiradev.consumo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.igoroliveiradev.consumo.domain.format.formatCurrency
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import com.igoroliveiradev.consumo.ui.theme.InterFontFamily

/** Porta de `kitnetapp/src/components/SplitPreviewCard.tsx` (KITNET | CASA). */
@Composable
fun SplitPreviewCard(
    kitnetAmount: Double,
    mainHouseAmount: Double,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val fg = MaterialTheme.colorScheme.onPrimaryContainer
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 88.dp)
            .height(IntrinsicSize.Min)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SplitColumn("KITNET", kitnetAmount, fg, compact, Modifier.weight(1f))
        Box(
            Modifier
                .padding(horizontal = 8.dp)
                .width(1.dp)
                .fillMaxHeight()
                .background(fg.copy(alpha = 0.3f)),
        )
        SplitColumn("CASA", mainHouseAmount, fg, compact, Modifier.weight(1f))
    }
}

@Composable
private fun SplitColumn(
    label: String,
    amount: Double,
    color: Color,
    compact: Boolean,
    modifier: Modifier,
) {
    val maxSize = if (compact) 20 else 26
    Column(
        modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.2.sp),
            fontWeight = FontWeight.Bold,
            color = color,
        )
        BasicText(
            formatCurrency(amount),
            style = TextStyle(
                fontFamily = InterFontFamily,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(
                minFontSize = (maxSize * 0.6f).sp,
                maxFontSize = maxSize.sp,
            ),
        )
    }
}

/** Caso A da spec: 35%, R$ 73,00 / R$ 127,00. */
@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SplitPreviewCardPreview() {
    ConsumoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            RatioBar(ratio = 0.35)
            SplitPreviewCard(kitnetAmount = 73.0, mainHouseAmount = 127.0)
            SplitPreviewCard(kitnetAmount = 73.0, mainHouseAmount = 127.0, compact = true)
        }
    }
}
