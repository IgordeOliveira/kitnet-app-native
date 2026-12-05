package com.igoroliveiradev.consumo.ui.entry

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.igoroliveiradev.consumo.domain.format.formatConsumption
import com.igoroliveiradev.consumo.domain.format.unitLabel
import com.igoroliveiradev.consumo.domain.format.utilityLabel
import com.igoroliveiradev.consumo.domain.model.Entry
import com.igoroliveiradev.consumo.domain.model.EntryFormValues
import com.igoroliveiradev.consumo.domain.model.UtilityType
import com.igoroliveiradev.consumo.ui.components.RatioBar
import com.igoroliveiradev.consumo.ui.components.SplitPreviewCard
import com.igoroliveiradev.consumo.ui.theme.ConsumoTheme
import com.igoroliveiradev.consumo.ui.theme.utilityAccent

/** Tags para testes de UI. */
object EntryFormTags {
    const val BACK = "entryForm.back"
    const val TOTAL_CONSUMPTION = "entryForm.totalConsumption"
    const val TOTAL_AMOUNT = "entryForm.totalAmount"
    const val FIXED_FEE = "entryForm.fixedFee"
    const val PREVIOUS_READING = "entryForm.previousReading"
    const val CURRENT_READING = "entryForm.currentReading"
    const val ERROR = "entryForm.error"
    const val PREVIEW = "entryForm.preview"
    const val SAVE = "entryForm.save"
    const val DELETE = "entryForm.delete"
}

/** Título do cabeçalho do cartão: "Lançando Energia" (Início) ou "Editando Energia" (Editar mês). */
enum class EntryFormMode { LAUNCH, EDIT }

/**
 * Formulário de lançamento dentro do cartão com cabeçalho do tipo (porta de `EntryForm.tsx` +
 * `LaunchFormCard.tsx`). Usado pela Início (novo lançamento) e pelo Editar mês (editar ou criar).
 *
 * O ViewModel fica preso a esta composição: sai da tela, o estado é descartado, e um novo
 * [type]/[month]/[year]/[initialEntry] abre um formulário novo. Para reabrir do zero o mesmo
 * formulário (ex.: depois de salvar), envolva a chamada em `key(...)`.
 *
 * @param initialEntry lançamento a editar; nulo para um lançamento novo de [type] em [month]/[year].
 * @param month 0..11.
 * @param onDeleted chamado depois de excluir; quando nulo, o botão "Excluir lançamento" não aparece.
 * @param onBack toque no cabeçalho (chevron). O botão voltar do sistema fica a cargo da tela.
 * @param factory troca os repositórios (testes); por padrão usa o `AppContainer`.
 */
@Composable
fun EntryForm(
    initialEntry: Entry?,
    type: UtilityType,
    month: Int,
    year: Int,
    onSaved: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleted: (() -> Unit)? = null,
    mode: EntryFormMode = if (initialEntry != null) EntryFormMode.EDIT else EntryFormMode.LAUNCH,
    factory: ViewModelProvider.Factory = EntryFormViewModel.factory(type, month, year, initialEntry),
) {
    key(type, month, year, initialEntry?.id) {
        val owner = rememberViewModelStoreOwner()
        val viewModel: EntryFormViewModel = viewModel(viewModelStoreOwner = owner, factory = factory)
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        val currentOnSaved by rememberUpdatedState(onSaved)
        val currentOnDeleted by rememberUpdatedState(onDeleted)
        LaunchedEffect(viewModel) {
            viewModel.events.collect { event ->
                when (event) {
                    EntryFormEvent.Saved -> currentOnSaved()
                    EntryFormEvent.Deleted -> currentOnDeleted?.invoke()
                }
            }
        }

        EntryFormCard(type = type, mode = mode, onBack = onBack, modifier = modifier) {
            EntryFormContent(
                state = state,
                onTotalConsumptionChange = viewModel::onTotalConsumptionChange,
                onTotalAmountChange = viewModel::onTotalAmountChange,
                onFixedFeeChange = viewModel::onFixedFeeChange,
                onPreviousReadingChange = viewModel::onPreviousReadingChange,
                onCurrentReadingChange = viewModel::onCurrentReadingChange,
                onSave = viewModel::save,
                onDelete = if (onDeleted != null && state.isEditing) viewModel::delete else null,
            )
        }
    }
}

/** Cartão com borda da cor do tipo e cabeçalho clicável (chevron, ícone, "Lançando/Editando Tipo"). */
@Composable
fun EntryFormCard(
    type: UtilityType,
    mode: EntryFormMode,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val accent = utilityAccent(type)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, accent),
    ) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onBack)
                    .testTag(EntryFormTags.BACK)
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Voltar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Icon(
                    if (type == UtilityType.ENERGY) Icons.Filled.Bolt else Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    "${if (mode == EntryFormMode.EDIT) "Editando" else "Lançando"} ${utilityLabel(type)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

/** Conteúdo do formulário, sem estado próprio. */
@Composable
fun EntryFormContent(
    state: EntryFormUiState,
    onTotalConsumptionChange: (String) -> Unit,
    onTotalAmountChange: (String) -> Unit,
    onFixedFeeChange: (String) -> Unit,
    onPreviousReadingChange: (String) -> Unit,
    onCurrentReadingChange: (String) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
) {
    val values = state.values
    Column(
        modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        FormSection("Conta da Casa") {
            DecimalField(
                label = "Consumo total (${unitLabel(values.type)})",
                value = values.totalConsumption,
                onValueChange = onTotalConsumptionChange,
                tag = EntryFormTags.TOTAL_CONSUMPTION,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MoneyField(
                    label = "Valor total",
                    value = values.totalAmount,
                    onValueChange = onTotalAmountChange,
                    tag = EntryFormTags.TOTAL_AMOUNT,
                    modifier = Modifier.weight(1f),
                )
                MoneyField(
                    label = "Taxa de Serviço",
                    value = values.fixedFee,
                    onValueChange = onFixedFeeChange,
                    tag = EntryFormTags.FIXED_FEE,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        FormSection("Kitnet") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DecimalField(
                    label = "Leitura anterior",
                    value = values.kitnetPreviousReading,
                    onValueChange = onPreviousReadingChange,
                    tag = EntryFormTags.PREVIOUS_READING,
                    modifier = Modifier.weight(1f),
                )
                DecimalField(
                    label = "Leitura atual",
                    value = values.kitnetCurrentReading,
                    onValueChange = onCurrentReadingChange,
                    tag = EntryFormTags.CURRENT_READING,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        state.errors.forEach { error ->
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .testTag(EntryFormTags.ERROR),
            )
        }

        state.split?.let { split ->
            Column(
                Modifier.testTag(EntryFormTags.PREVIEW),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val muted = MaterialTheme.colorScheme.onSurfaceVariant
                    Text(
                        "Kitnet: ${formatConsumption(split.kitnetConsumption, values.type)} " +
                            "(${values.kitnetCurrentReading.ifEmpty { "?" }} − " +
                            "${values.kitnetPreviousReading.ifEmpty { "?" }})",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                    Text(
                        "Casa: ${formatConsumption(split.houseConsumption, values.type)} " +
                            "(${values.totalConsumption.ifEmpty { "?" }} − " +
                            "${formatReading(split.kitnetConsumption)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
                RatioBar(ratio = split.ratio)
                SplitPreviewCard(kitnetAmount = split.kitnetAmount, mainHouseAmount = split.mainHouseAmount)
            }
        }

        Button(
            onClick = onSave,
            enabled = !state.submitting,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(EntryFormTags.SAVE),
        ) {
            if (state.submitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                "Salvar",
                modifier = Modifier.padding(start = 8.dp),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        if (onDelete != null) {
            TextButton(
                onClick = onDelete,
                enabled = !state.submitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(EntryFormTags.DELETE),
            ) {
                Text("Excluir lançamento", color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.8.sp),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        content()
    }
}

@Composable
private fun DecimalField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.testTag(tag),
    )
}

/**
 * Campo com máscara BRL. O texto vem já mascarado do estado; o cursor fica sempre no fim,
 * como numa calculadora, porque a máscara reescreve o texto a cada dígito.
 */
@Composable
private fun MoneyField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (field.text != value) {
        field = TextFieldValue(value, TextRange(value.length))
    }
    OutlinedTextField(
        value = field,
        onValueChange = {
            field = it.copy(selection = TextRange(it.text.length))
            onValueChange(it.text)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(8.dp),
        modifier = modifier.testTag(tag),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 900)
@Composable
private fun EntryFormPreview() {
    val values = EntryFormValues(
        type = UtilityType.ENERGY,
        month = 2,
        year = 2026,
        totalConsumption = "120",
        kitnetPreviousReading = "0",
        kitnetCurrentReading = "42",
        totalAmount = "R$ 200,00",
        fixedFee = "R$ 20,00",
    )
    ConsumoTheme {
        EntryFormCard(UtilityType.ENERGY, EntryFormMode.EDIT, onBack = {}, modifier = Modifier.padding(16.dp)) {
            EntryFormContent(
                state = EntryFormUiState(values = values, isEditing = true, split = previewSplit(values)),
                onTotalConsumptionChange = {},
                onTotalAmountChange = {},
                onFixedFeeChange = {},
                onPreviousReadingChange = {},
                onCurrentReadingChange = {},
                onSave = {},
                onDelete = {},
            )
        }
    }
}
