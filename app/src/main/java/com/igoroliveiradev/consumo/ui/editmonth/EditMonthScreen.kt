package com.igoroliveiradev.consumo.ui.editmonth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.entry.EntryForm
import com.igoroliveiradev.consumo.ui.entry.EntryFormMode
import com.igoroliveiradev.consumo.ui.entry.EntryFormViewModel
import com.igoroliveiradev.consumo.ui.home.UtilityTypeCard

/** Porta de `app/edit-month/[key].tsx`. */

object EditMonthTags {
    const val TOP_BAR_BACK = "editMonth.back"
    const val PERIOD = "editMonth.period"
}

const val EDIT_MONTH_SECTION_LABEL = "EDITAR LANÇAMENTO"
const val EDIT_MONTH_LAUNCHED_BADGE = "Lançado"

/**
 * "Editar mês": top bar com o nome do mês e voltar; cartões Energia/Água (selo "Lançado" se
 * existir) e, ao escolher um, o formulário de edição (com "Excluir lançamento") ou de um
 * lançamento novo daquele mês.
 *
 * @param onBack seta da top bar (o botão voltar do sistema fecha primeiro o formulário aberto).
 * @param entryFormFactory ViewModel do formulário (os testes trocam os repositórios).
 */
@Composable
fun EditMonthScreen(
    viewModel: EditMonthViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    entryFormFactory: (type: UtilityType, month: Int, year: Int, initialEntry: Entry?) -> ViewModelProvider.Factory =
        { type, month, year, entry -> EntryFormViewModel.factory(type, month, year, entry) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    EditMonthContent(
        state = state,
        onBack = onBack,
        onSelectType = viewModel::onSelectType,
        onBackFromForm = viewModel::onBackFromForm,
        onFormFinished = viewModel::onFormFinished,
        entryFormFactory = entryFormFactory,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditMonthContent(
    state: EditMonthUiState,
    onBack: () -> Unit,
    onSelectType: (UtilityType) -> Unit,
    onBackFromForm: () -> Unit,
    onFormFinished: () -> Unit,
    entryFormFactory: (UtilityType, Int, Int, Entry?) -> ViewModelProvider.Factory,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    BackHandler(enabled = state.selectedType != null, onBack = onBackFromForm)

    Scaffold(
        modifier = modifier,
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = { Text(state.title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag(EditMonthTags.TOP_BAR_BACK)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.primary,
                    navigationIconContentColor = colors.primary,
                ),
            )
        },
        // A barra de navegação entra como padding do conteúdo rolável, não do Scaffold.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { innerPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 40.dp + navBottom),
        ) {
            if (!state.isValidPeriod) {
                Text(EDIT_MONTH_INVALID, style = MaterialTheme.typography.bodyLarge)
                return@Column
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    EDIT_MONTH_SECTION_LABEL,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    state.title,
                    modifier = Modifier.testTag(EditMonthTags.PERIOD),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
            }

            val type = state.selectedType
            if (type == null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    UtilityType.entries.forEach { t ->
                        UtilityTypeCard(
                            type = t,
                            onClick = { onSelectType(t) },
                            badge = if (state.entry(t) != null) EDIT_MONTH_LAUNCHED_BADGE else null,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                key(state.formKey) {
                    EntryForm(
                        initialEntry = state.formEntry,
                        type = type,
                        month = state.month,
                        year = state.year,
                        onSaved = onFormFinished,
                        onBack = onBackFromForm,
                        onDeleted = onFormFinished,
                        mode = EntryFormMode.EDIT,
                        factory = entryFormFactory(type, state.month, state.year, state.formEntry),
                    )
                }
            }
        }
    }
}
