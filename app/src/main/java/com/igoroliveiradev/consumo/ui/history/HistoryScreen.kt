package com.igoroliveiradev.consumo.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.igoroliveiradev.consumo.domain.history.MonthOverview
import com.igoroliveiradev.consumo.domain.history.MonthStatus
import com.igoroliveiradev.consumo.domain.history.UtilityAmounts
import com.igoroliveiradev.consumo.domain.history.monthKey
import com.igoroliveiradev.consumo.ui.components.CurrentMonthBanner
import com.igoroliveiradev.consumo.ui.components.MonthActionsDialog
import com.igoroliveiradev.consumo.ui.components.MonthCard
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme

/** Porta de `kitnetapp/app/(tabs)/history.tsx`. */

object HistoryTags {
    const val LIST = "history-list"
}

const val HISTORY_TITLE = "Controle de consumo"
const val HISTORY_LOADING_MORE = "Carregando mais meses..."
const val HISTORY_ALL_LOADED = "Todos os meses carregados."
const val HISTORY_EMPTY = "Nenhum lancamento ainda. Toque em Lancar para comecar."

/**
 * Histórico completo. Toque num mês → [onOpenMonth]; "Compartilhar" no diálogo do toque longo
 * → [onShareMonth]. A navegação (grupo 8) e o PDF (grupo 9) são ligados por quem chama.
 */
@Composable
fun HistoryScreen(
    onOpenMonth: (month: Int, year: Int) -> Unit,
    onShareMonth: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(
        state = state,
        onLoadMore = viewModel::loadMore,
        onOpenMonth = onOpenMonth,
        onShareMonth = onShareMonth,
        modifier = modifier,
    )
}

@Composable
fun HistoryContent(
    state: HistoryUiState,
    onLoadMore: () -> Unit,
    onOpenMonth: (month: Int, year: Int) -> Unit,
    onShareMonth: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    // (mês, ano) do diálogo de ações aberto pelo toque longo.
    var actionsFor by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }

    // Equivalente ao onEndReached: carrega mais quando o rodapé (último item) fica visível.
    val reachedEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            last >= info.totalItemsCount - 1
        }
    }
    LaunchedEffect(reachedEnd, state.hasMore, state.visiblePast.size) {
        if (reachedEnd && state.hasMore) onLoadMore()
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(
                WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            )
            .testTag(HistoryTags.LIST),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + navBottom),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "title") {
            Text(
                HISTORY_TITLE,
                modifier = Modifier.padding(bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
        }
        item(key = "current") {
            CurrentMonthBanner(
                overview = state.current,
                onClick = onOpenMonth,
                onLongClick = { m, y -> actionsFor = m to y },
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        if (state.pastCount > 0) {
            item(key = "past-label") {
                Text(
                    "MESES ANTERIORES (${state.pastCount})",
                    modifier = Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        items(state.visiblePast, key = { monthKey(it.month, it.year) }) { overview ->
            MonthCard(
                overview = overview,
                onClick = onOpenMonth,
                onLongClick = { m, y -> actionsFor = m to y },
            )
        }
        if (state.isEmpty && !state.isLoading) {
            item(key = "empty") {
                Text(
                    HISTORY_EMPTY,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        item(key = "footer") {
            if (state.pastCount > 0) HistoryFooter(state.hasMore)
        }
    }

    actionsFor?.let { (month, year) ->
        val overview = (listOf(state.current) + state.visiblePast)
            .firstOrNull { it.month == month && it.year == year }
        MonthActionsDialog(
            month = month,
            year = year,
            canShare = overview?.canShare == true,
            onEdit = { onOpenMonth(month, year) },
            onShare = { onShareMonth(month, year) },
            onDismiss = { actionsFor = null },
        )
    }
}

@Composable
private fun HistoryFooter(hasMore: Boolean) {
    val colors = MaterialTheme.colorScheme
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        if (hasMore) {
            CircularProgressIndicator(Modifier.size(20.dp), color = colors.primary, strokeWidth = 2.dp)
            Text(HISTORY_LOADING_MORE, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        } else {
            Text(HISTORY_ALL_LOADED, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

// --- Previews ---

private fun previewMonth(month: Int, status: MonthStatus = MonthStatus.COMPLETE) = MonthOverview(
    month = month,
    year = 2026,
    status = status,
    hasEnergy = true,
    hasWater = status == MonthStatus.COMPLETE,
    energy = UtilityAmounts(73.0, 127.0),
    water = if (status == MonthStatus.COMPLETE) UtilityAmounts(40.0, 60.0) else null,
    total = if (status == MonthStatus.COMPLETE) UtilityAmounts(113.0, 187.0) else UtilityAmounts(73.0, 127.0),
    canShare = status == MonthStatus.COMPLETE,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun HistoryContentPreview() {
    ConsumoTheme {
        HistoryContent(
            state = HistoryUiState(
                current = previewMonth(11, MonthStatus.MISSING_WATER),
                pastCount = 6,
                visiblePast = listOf(previewMonth(10), previewMonth(9, MonthStatus.MISSING_WATER)),
                hasMore = true,
                isEmpty = false,
                isLoading = false,
            ),
            onLoadMore = {},
            onOpenMonth = { _, _ -> },
            onShareMonth = { _, _ -> },
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 500)
@Composable
private fun HistoryEmptyPreview() {
    ConsumoTheme {
        HistoryContent(
            state = HistoryUiState(
                current = previewMonth(11).copy(
                    status = MonthStatus.EMPTY,
                    hasEnergy = false,
                    hasWater = false,
                    energy = null,
                    water = null,
                    total = null,
                    canShare = false,
                ),
                isLoading = false,
            ),
            onLoadMore = {},
            onOpenMonth = { _, _ -> },
            onShareMonth = { _, _ -> },
        )
    }
}
