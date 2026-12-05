package com.igoroliveiradev.consumo.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.igoroliveiradev.consumo.domain.format.MONTH_NAMES
import com.igoroliveiradev.consumo.domain.format.PT_BR
import com.igoroliveiradev.consumo.domain.format.formatCurrency
import com.igoroliveiradev.consumo.domain.format.formatMonthYear
import com.igoroliveiradev.consumo.domain.format.utilityLabel
import com.igoroliveiradev.consumo.domain.history.MonthOverview
import com.igoroliveiradev.consumo.domain.history.MonthStatus
import com.igoroliveiradev.consumo.domain.history.UtilityAmounts
import com.igoroliveiradev.consumo.domain.history.emptyMonthOverview
import com.igoroliveiradev.consumo.domain.history.monthKey
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import com.igoroliveiradev.consumo.ui.theme.utilityAccent
import com.igoroliveiradev.consumo.ui.theme.utilitySurface

/** Porta de `kitnetapp/src/components/MonthGroup.tsx` (`MonthGroup` e `CurrentMonthBanner`). */

object MonthCardTags {
    /** Tag do cartão de um mês: `month-AAAA-MM` (mês 0..11). */
    fun card(month: Int, year: Int): String = "month-${monthKey(month, year)}"
}

/**
 * Cartão de um mês do histórico. Toque → [onClick]; toque longo → [onLongClick]
 * (o chamador abre o `MonthActionsDialog`). [highlighted] = mês selecionado na tela inicial.
 */
@Composable
fun MonthCard(
    overview: MonthOverview,
    onClick: (month: Int, year: Int) -> Unit,
    onLongClick: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    MonthCardLayout(
        overview = overview,
        current = false,
        highlighted = highlighted,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) colors.primary else colors.outlineVariant,
                shape = shape,
            ),
        containerColor = colors.surface,
        contentPadding = 12,
        shape = shape,
    )
}

/** Banner do mês corrente (sempre exibido, mesmo sem lançamentos). */
@Composable
fun CurrentMonthBanner(
    overview: MonthOverview,
    onClick: (month: Int, year: Int) -> Unit,
    onLongClick: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    MonthCardLayout(
        overview = overview,
        current = true,
        highlighted = false,
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentPadding = 14,
        shape = RoundedCornerShape(8.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MonthCardLayout(
    overview: MonthOverview,
    current: Boolean,
    highlighted: Boolean,
    onClick: (Int, Int) -> Unit,
    onLongClick: (Int, Int) -> Unit,
    modifier: Modifier,
    containerColor: Color,
    contentPadding: Int,
    shape: RoundedCornerShape,
) {
    val haptics = LocalHapticFeedback.current
    val label = formatMonthYear(overview.month, overview.year)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .combinedClickable(
                onClickLabel = "Abrir $label",
                onLongClickLabel = "Ações de $label",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick(overview.month, overview.year)
                },
                onClick = { onClick(overview.month, overview.year) },
            )
            .testTag(MonthCardTags.card(overview.month, overview.year))
            .padding(contentPadding.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            MonthHeading(
                month = overview.month,
                year = overview.year,
                current = current,
                highlighted = highlighted,
                modifier = Modifier.weight(1f),
            )
            StatusPill(overview.status, onBanner = current)
        }
        SummaryRow(overview.total)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            UtilityLine(UtilityType.ENERGY, overview.hasEnergy, overview.energy)
            UtilityLine(UtilityType.WATER, overview.hasWater, overview.water)
        }
    }
}

@Composable
private fun MonthHeading(
    month: Int,
    year: Int,
    current: Boolean,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val titleColor = when {
        highlighted -> colors.primary
        current -> colors.onSecondaryContainer
        else -> colors.onSurface
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                MONTH_NAMES[month].uppercase(PT_BR),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = titleColor,
            )
            Badge(
                text = year.toString(),
                background = if (current) colors.surface else colors.surfaceVariant,
                foreground = colors.onSurfaceVariant,
            )
            if (current) {
                Badge(
                    text = "MES ATUAL",
                    background = colors.primaryContainer,
                    foreground = colors.onPrimaryContainer,
                )
            }
        }
        Text(
            if (current) "Resumo financeiro" else "Valores do periodo",
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun Badge(text: String, background: Color, foreground: Color) {
    Text(
        text,
        modifier = Modifier
            .background(background, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = foreground,
    )
}

@Composable
private fun StatusPill(status: MonthStatus, onBanner: Boolean) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        onBanner -> colors.surface
        status.complete -> colors.primaryContainer
        else -> colors.surfaceVariant
    }
    val textColor = when {
        !status.complete -> colors.onSurfaceVariant
        onBanner -> colors.primary
        else -> colors.onPrimaryContainer
    }
    Row(
        Modifier
            .heightIn(min = 26.dp)
            .background(background, CircleShape)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            if (status.complete) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
            contentDescription = null,
            modifier = Modifier.size(13.dp),
            tint = if (status.complete) colors.primary else colors.onSurfaceVariant,
        )
        Text(
            status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}

@Composable
private fun SummaryRow(total: UtilityAmounts?) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .background(Color.White.copy(alpha = 0.72f), RoundedCornerShape(8.dp)),
    ) {
        SummaryAmount("Kitnet", total?.kitnet, Modifier.weight(1f))
        SummaryAmount("Casa", total?.house, Modifier.weight(1f))
    }
}

@Composable
private fun SummaryAmount(label: String, value: Double?, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Text(
            value?.let(::formatCurrency) ?: "-",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (value == null) colors.onSurfaceVariant else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UtilityLine(type: UtilityType, launched: Boolean, amounts: UtilityAmounts?) {
    val colors = MaterialTheme.colorScheme
    val accent = utilityAccent(type)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .background(utilitySurface(type), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .background(colors.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (type == UtilityType.ENERGY) Icons.Rounded.Bolt else Icons.Rounded.WaterDrop,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = accent,
                )
            }
            Column {
                Text(
                    utilityLabel(type),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                )
                Text(
                    if (launched) "Lancado" else "Sem registro",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AmountMini("Kitnet", amounts?.kitnet)
            AmountMini("Casa", amounts?.house)
        }
    }
}

@Composable
private fun AmountMini(label: String, value: Double?) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.widthIn(min = 74.dp), horizontalAlignment = Alignment.End) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        Text(
            value?.let(::formatCurrency) ?: "-",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (value == null) colors.onSurfaceVariant else colors.onSurface,
            maxLines = 1,
        )
    }
}

// --- Previews ---

private val previewComplete = MonthOverview(
    month = 2,
    year = 2026,
    status = MonthStatus.COMPLETE,
    hasEnergy = true,
    hasWater = true,
    energy = UtilityAmounts(73.0, 127.0),
    water = UtilityAmounts(40.0, 60.0),
    total = UtilityAmounts(113.0, 187.0),
    canShare = true,
)

private val previewIncomplete = previewComplete.copy(
    month = 1,
    status = MonthStatus.MISSING_WATER,
    hasWater = false,
    water = null,
    total = UtilityAmounts(73.0, 127.0),
    canShare = false,
)

@Preview(name = "Mês completo", showBackground = true, backgroundColor = 0xFFF6F9FC, widthDp = 360)
@Composable
private fun MonthCardCompletePreview() {
    ConsumoTheme {
        MonthCard(previewComplete, onClick = { _, _ -> }, onLongClick = { _, _ -> }, Modifier.padding(16.dp))
    }
}

@Preview(name = "Mês incompleto", showBackground = true, backgroundColor = 0xFFF6F9FC, widthDp = 360)
@Composable
private fun MonthCardIncompletePreview() {
    ConsumoTheme {
        MonthCard(previewIncomplete, onClick = { _, _ -> }, onLongClick = { _, _ -> }, Modifier.padding(16.dp))
    }
}

@Preview(name = "Mês selecionado", showBackground = true, backgroundColor = 0xFFF6F9FC, widthDp = 360)
@Composable
private fun MonthCardHighlightedPreview() {
    ConsumoTheme {
        MonthCard(
            previewComplete,
            onClick = { _, _ -> },
            onLongClick = { _, _ -> },
            Modifier.padding(16.dp),
            highlighted = true,
        )
    }
}

@Preview(name = "Banner do mês atual", showBackground = true, backgroundColor = 0xFFF6F9FC, widthDp = 360)
@Composable
private fun CurrentMonthBannerPreview() {
    ConsumoTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CurrentMonthBanner(previewComplete.copy(month = 11), onClick = { _, _ -> }, onLongClick = { _, _ -> })
            CurrentMonthBanner(emptyMonthOverview(11, 2026), onClick = { _, _ -> }, onLongClick = { _, _ -> })
        }
    }
}
