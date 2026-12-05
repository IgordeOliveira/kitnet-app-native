package com.igoroliveiradev.consumo.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igoroliveiradev.consumo.domain.history.monthKey
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.components.CurrentMonthBanner
import com.igoroliveiradev.consumo.ui.components.MonthActionsDialog
import com.igoroliveiradev.consumo.ui.components.MonthCard
import com.igoroliveiradev.consumo.ui.components.MonthPicker
import com.igoroliveiradev.consumo.ui.entry.EntryForm
import com.igoroliveiradev.consumo.ui.entry.EntryFormMode
import com.igoroliveiradev.consumo.ui.entry.EntryFormViewModel
import com.igoroliveiradev.consumo.ui.theme.UtilityColors
import kotlinx.coroutines.launch

/** Porta de `app/(tabs)/index.tsx` + `CollapsibleLaunchHeader.tsx` + `useCollapsibleHeader.ts`. */

object HomeTags {
    const val LIST = "home.list"
    const val HEADER = "home.header"
    const val COMPACT_BAR = "home.compactBar"
    const val MONTH_DONE = "home.monthDone"
    const val HISTORY_LINK = "home.historyLink"
    const val SELECTED_HINT = "home.selectedHint"
    const val EMPTY = "home.empty"
}

const val HOME_TITLE = "Controle de consumo"
const val HOME_COMPACT_TITLE = "Histórico"

/** Altura da barra compacta (sem a status bar), `COLLAPSED_BAR_HEIGHT` do original. */
private val COLLAPSED_BAR_HEIGHT = 60.dp
private val HEADER_SHAPE = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)

/**
 * Tela inicial: header com o seletor de mês e os cartões Energia/Água (ou o formulário inline)
 * e, abaixo, a lista "HISTÓRICO".
 *
 * @param onOpenMonth toque num mês, ou "Editar" no diálogo do toque longo (mês 0..11).
 * @param onShareMonth "Compartilhar" no diálogo do toque longo.
 * @param entryFormFactory ViewModel do formulário inline (os testes trocam os repositórios).
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenMonth: (month: Int, year: Int) -> Unit,
    onOpenHistory: () -> Unit,
    onShareMonth: (month: Int, year: Int) -> Unit,
    modifier: Modifier = Modifier,
    entryFormFactory: (type: UtilityType, month: Int, year: Int) -> ViewModelProvider.Factory =
        { type, month, year -> EntryFormViewModel.factory(type, month, year) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onMonthChange = viewModel::onMonthChange,
        onSelectType = viewModel::onSelectType,
        onBackFromForm = viewModel::onBackFromForm,
        onSaved = viewModel::onSaved,
        onOpenMonth = onOpenMonth,
        onOpenHistory = onOpenHistory,
        onShareMonth = onShareMonth,
        entryFormFactory = entryFormFactory,
        modifier = modifier,
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onMonthChange: (month: Int, year: Int) -> Unit,
    onSelectType: (UtilityType) -> Unit,
    onBackFromForm: () -> Unit,
    onSaved: () -> Unit,
    onOpenMonth: (month: Int, year: Int) -> Unit,
    onOpenHistory: () -> Unit,
    onShareMonth: (month: Int, year: Int) -> Unit,
    entryFormFactory: (type: UtilityType, month: Int, year: Int) -> ViewModelProvider.Factory,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var actionsFor by rememberSaveable { mutableStateOf<Pair<Int, Int>?>(null) }

    BackHandler(enabled = state.isFormOpen, onBack = onBackFromForm)

    // Formulário aberto: volta ao topo e trava o header expandido (lockCollapse do original).
    LaunchedEffect(state.selectedType) {
        if (state.selectedType != null) listState.animateScrollToItem(0)
    }

    val collapse = rememberCollapseProgress(listState, locked = state.isFormOpen)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val history = state.history

    Box(
        modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .testTag(HomeTags.LIST),
            contentPadding = PaddingValues(bottom = 40.dp + navBottom),
        ) {
            item(key = "header") {
                LaunchHeader(
                    state = state,
                    progress = collapse.progress,
                    onHeightChanged = { collapse.headerHeightPx = it },
                    onMonthChange = onMonthChange,
                    onSelectType = onSelectType,
                    onBackFromForm = onBackFromForm,
                    onSaved = onSaved,
                    entryFormFactory = entryFormFactory,
                )
            }

            item(key = "history-label") {
                Text(
                    "HISTÓRICO",
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.onSurfaceVariant,
                )
            }
            item(key = "current") {
                CurrentMonthBanner(
                    overview = history.current,
                    onClick = onOpenMonth,
                    onLongClick = { m, y -> actionsFor = m to y },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                )
            }
            history.selected?.let { selected ->
                item(key = "selected-hint") {
                    Text(
                        "Mês do lançamento (${state.selectedPeriodLabel})",
                        modifier = Modifier
                            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 6.dp)
                            .testTag(HomeTags.SELECTED_HINT),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                    )
                }
                item(key = "selected-${monthKey(selected.month, selected.year)}") {
                    MonthCard(
                        overview = selected,
                        onClick = onOpenMonth,
                        onLongClick = { m, y -> actionsFor = m to y },
                        highlighted = true,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                    )
                }
            }
            items(history.recent, key = { monthKey(it.month, it.year) }) { overview ->
                MonthCard(
                    overview = overview,
                    onClick = onOpenMonth,
                    onLongClick = { m, y -> actionsFor = m to y },
                    modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp),
                )
            }
            if (history.hiddenCount > 0) {
                item(key = "history-link") {
                    FullHistoryLink(history.hiddenCount, onOpenHistory)
                }
            }
            history.empty?.let { empty ->
                item(key = "empty") {
                    Text(
                        empty.message,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(top = 4.dp)
                            .testTag(HomeTags.EMPTY),
                        style = if (empty == HomeEmptyState.NO_ENTRIES) {
                            MaterialTheme.typography.bodyMedium
                        } else {
                            MaterialTheme.typography.bodySmall
                        },
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        CompactBar(
            progress = collapse.progress,
            onClick = { scope.launch { listState.animateScrollToItem(0) } },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    actionsFor?.let { (month, year) ->
        val overview = listOfNotNull(history.current, history.selected)
            .plus(history.recent)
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

/**
 * Progresso do colapso (0 = expandido, 1 = compacto), equivalente ao `useCollapsibleHeader`.
 *
 * O header é o primeiro item da lista e sobe com a rolagem; o progresso é a fração já rolada
 * entre a altura expandida e a barra compacta. Com o formulário aberto ([locked]) fica em 0.
 */
private class CollapseState(
    private val listState: LazyListState,
    private val locked: State<Boolean>,
    private val collapsedPx: State<Float>,
) {
    var headerHeightPx by mutableIntStateOf(0)

    val progress: Float by derivedStateOf {
        when {
            locked.value -> 0f
            listState.firstVisibleItemIndex > 0 -> 1f
            else -> {
                val range = headerHeightPx - collapsedPx.value
                if (range <= 0f) 0f else (listState.firstVisibleItemScrollOffset / range).coerceIn(0f, 1f)
            }
        }
    }
}

@Composable
private fun rememberCollapseProgress(listState: LazyListState, locked: Boolean): CollapseState {
    val density = LocalDensity.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val lockedState = rememberUpdatedState(locked)
    val collapsedPx = rememberUpdatedState(with(density) { (COLLAPSED_BAR_HEIGHT + statusTop).toPx() })
    return remember(listState) { CollapseState(listState, lockedState, collapsedPx) }
}

@Composable
private fun LaunchHeader(
    state: HomeUiState,
    progress: Float,
    onHeightChanged: (Int) -> Unit,
    onMonthChange: (Int, Int) -> Unit,
    onSelectType: (UtilityType) -> Unit,
    onBackFromForm: () -> Unit,
    onSaved: () -> Unit,
    entryFormFactory: (UtilityType, Int, Int) -> ViewModelProvider.Factory,
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    Box(
        Modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightChanged(it.height) }
            .shadow(3.dp, HEADER_SHAPE, spotColor = UtilityColors.Energy)
            .clip(HEADER_SHAPE)
            .background(colors.secondaryContainer)
            .testTag(HomeTags.HEADER),
    ) {
        HeaderGeometryBackground(Modifier.matchParentSize())
        Column(
            Modifier
                .statusBarsPadding()
                .graphicsLayer {
                    alpha = (1f - progress * 2f).coerceIn(0f, 1f)
                    translationY = with(density) { -12.dp.toPx() } * progress
                }
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        ) {
            Text(
                HOME_TITLE,
                modifier = Modifier.padding(bottom = 16.dp),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "NOVO LANÇAMENTO",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MonthPicker(
                    month = state.selected.month,
                    year = state.selected.year,
                    onChange = onMonthChange,
                    maxYear = state.today.year,
                    modifier = Modifier.widthIn(max = 220.dp),
                )
            }

            // O formulário tem precedência: ao salvar o segundo tipo o mês fica completo antes de
            // o evento "salvo" chegar, e tirar o formulário da tela antes disso perderia o evento.
            val type = state.selectedType
            when {
                type != null -> key(state.formKey) {
                    EntryForm(
                        initialEntry = null,
                        type = type,
                        month = state.selected.month,
                        year = state.selected.year,
                        onSaved = onSaved,
                        onBack = onBackFromForm,
                        mode = EntryFormMode.LAUNCH,
                        factory = entryFormFactory(type, state.selected.month, state.selected.year),
                    )
                }
                state.monthComplete -> MonthDoneCard(state.selectedPeriodLabel)
                else -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UtilityType.entries.forEach { t ->
                        val done = state.isDone(t)
                        UtilityTypeCard(
                            type = t,
                            onClick = { onSelectType(t) },
                            enabled = !done,
                            badge = if (done) state.doneBadgeLabel else null,
                            elevation = 2.dp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthDoneCard(periodLabel: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(HomeTags.MONTH_DONE),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        shadowElevation = 2.dp,
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Mês já lançado", style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
                Text(
                    "$periodLabel — Energia e Água registrados",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
private fun FullHistoryLink(hiddenCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(HomeTags.HISTORY_LINK),
        shape = RoundedCornerShape(8.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Ver historico completo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = colors.primary,
            )
            Text("+$hiddenCount meses", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }
}

/** Barra "Histórico" que aparece quando o header sai de cena; o toque volta ao topo. */
@Composable
private fun CompactBar(progress: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Só entra na composição quando já é visível, para não roubar toques da lista.
    if (progress <= 0.4f) return
    val colors = MaterialTheme.colorScheme
    val interactive = progress >= 0.45f
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f) }
            .shadow((3f + 5f * progress).dp, HEADER_SHAPE, spotColor = UtilityColors.Energy)
            .clip(HEADER_SHAPE)
            .background(colors.secondaryContainer)
            .clickable(enabled = interactive, role = Role.Button, onClickLabel = "Expandir lançamento", onClick = onClick)
            .testTag(HomeTags.COMPACT_BAR),
    ) {
        HeaderGeometryBackground(Modifier.matchParentSize())
        Box(
            Modifier
                .statusBarsPadding()
                .height(COLLAPSED_BAR_HEIGHT)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                HOME_COMPACT_TITLE,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp,
                color = colors.onSurface,
            )
        }
    }
}
