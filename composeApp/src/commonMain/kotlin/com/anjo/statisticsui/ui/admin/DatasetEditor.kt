package com.anjo.statisticsui.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dataset
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.model.Dimension
import com.anjo.statisticsui.model.Measure
import com.anjo.statisticsui.ui.common.ConfirmButton
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.ListEditor
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.ScreenHeader
import com.anjo.statisticsui.ui.common.SectionCard
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.common.joinWords
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_back
import com.composables.icons.materialsymbols.rounded.Calculate
import com.composables.icons.materialsymbols.rounded.Category
import com.composables.icons.materialsymbols.rounded.Database
import com.composables.icons.materialsymbols.rounded.Straighten

private val MEASURE_TYPES = listOf("number", "boolean", "text")

@Composable
fun DatasetsScreen(state: DatasetsState = rememberDatasetsState()) {
    LaunchedEffect(Unit) { state.reload() }
    val guard = LocalLeaveGuard.current

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        ScreenHeader(strings.datasets) {
            if (!isCompact() || state.selected == null) {
                NewButton(strings.newDataset, emphasized = state.selected == null) { guard.leave(state::startNew) }
            }
        }
        ErrorText(state.error)
        AdminListDetail(
            AdminItems(
                MaterialSymbols.Rounded.Database,
                state.datasets,
                state.loading,
                strings.noDatasets,
                state.selectedId,
                state::select,
            ),
            backText = strings.allDatasets,
            onBack = state::close,
            subtitle = { it.id },
            detail =
                state.selected?.let { dataset ->
                    {
                        DatasetForm(
                            rememberDatasetFormState(dataset, if (state.isNew) state.datasets.map { it.id } else emptyList()),
                            isNew = state.isNew,
                            onSave = state::save,
                            onDelete = { force -> state.delete(dataset.id, force) },
                        )
                    }
                },
        )
    }
}

@Composable
private fun DatasetForm(
    form: DatasetFormState,
    isNew: Boolean,
    onSave: suspend (Dataset, Boolean) -> Unit,
    onDelete: suspend (Boolean) -> Unit,
) {
    val dataset = form.dataset
    val errors = form.errors
    GuardUnsaved(form.changed)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
        SectionCard(strings.details, MaterialSymbols.Rounded.Database) {
            Field(strings.id, dataset.id, enabled = isNew, error = errors["id"], onBlur = { form.shown.leave("id") }) {
                form.dataset = dataset.copy(id = it)
            }
            Field(strings.optional(strings.label), dataset.label.orEmpty()) { form.dataset = dataset.copy(label = it.ifBlank { null }) }
            Field(
                strings.optional(strings.retention),
                form.retention,
                keyboardType = KeyboardType.Number,
                help = strings.retentionHelp,
                error = errors["retention"],
                onBlur = { form.shown.leave("retention") },
            ) {
                form.retention = it
            }
        }

        ListEditor(
            strings.measures,
            strings.addMeasure,
            dataset.measures,
            { form.dataset = dataset.copy(measures = it) },
            { Measure("") },
            { listOfNotNull(it.name, it.label, it.unit).joinWords() },
            icon = MaterialSymbols.Rounded.Straighten,
        ) { measure, set ->
            Field(strings.name, measure.name) { set(measure.copy(name = it)) }
            Picker(strings.type, measure.type, MEASURE_TYPES, text = ::optionName) { set(measure.copy(type = it)) }
            Field(strings.optional(strings.unit), measure.unit.orEmpty()) { set(measure.copy(unit = it.ifBlank { null })) }
            Field(strings.optional(strings.label), measure.label.orEmpty()) { set(measure.copy(label = it.ifBlank { null })) }
        }

        ListEditor(
            strings.dimensions,
            strings.addDimension,
            dataset.dimensions,
            { form.dataset = dataset.copy(dimensions = it) },
            { Dimension("") },
            { listOfNotNull(it.name, it.label).joinWords() },
            icon = MaterialSymbols.Rounded.Category,
        ) { dimension, set ->
            Field(strings.name, dimension.name) { set(dimension.copy(name = it)) }
            Field(strings.optional(strings.label), dimension.label.orEmpty()) { set(dimension.copy(label = it.ifBlank { null })) }
        }

        ListEditor(
            strings.calculatedMeasures,
            strings.addCalculatedMeasure,
            form.calculated,
            { form.calculated = it },
            { "" to "" },
            { (name, expression) -> if (name.isBlank()) expression else "$name = $expression" },
            icon = MaterialSymbols.Rounded.Calculate,
        ) { (name, expression), set ->
            Field(strings.name, name) { set(it to expression) }
            Field(strings.expression, expression, help = strings.expressionHelp) { set(name to it) }
        }

        ErrorText(errors["names"])
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
            Button(onClick = { form.save(onSave) }) { Text(strings.saveDataset) }
            if (!isNew) {
                ConfirmButton(
                    strings.deleteDataset,
                    strings.deleteDatasetHelp,
                    strings.delete,
                ) { form.delete(onDelete) }
            }
            form.retry?.let { (label, run) -> OutlinedButton(onClick = { form.runRetry(run) }) { Text(label) } }
        }
        ErrorText(form.error)
    }
}
