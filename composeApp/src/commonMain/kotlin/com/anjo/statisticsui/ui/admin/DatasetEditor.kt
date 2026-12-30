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
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.common.joinWords
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_PADDING
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_back

private val MEASURE_TYPES = listOf("number", "boolean", "text")
private val LIST_WIDTH = 260.dp

@Composable
fun DatasetsScreen(state: DatasetsState = rememberDatasetsState()) {
    LaunchedEffect(Unit) { state.reload() }

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        ScreenHeader(strings.datasets)
        ErrorText(state.error)
        AdminListDetail(
            items = state.datasets,
            selectedId = state.selectedId,
            onSelect = state::select,
            onNew = state::startNew,
            newText = strings.newDataset,
            backText = strings.allDatasets,
            onBack = state::close,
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
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING), verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
            Field(strings.id, dataset.id, enabled = isNew, error = errors["id"], onBlur = { form.shown.leave("id") }) {
                form.dataset = dataset.copy(id = it)
            }
            Field(strings.label, dataset.label.orEmpty()) { form.dataset = dataset.copy(label = it.ifBlank { null }) }
        }

        ListEditor(
            strings.measures,
            strings.addMeasure,
            dataset.measures,
            { form.dataset = dataset.copy(measures = it) },
            { Measure("") },
            { listOfNotNull(it.name, it.label, it.unit).joinWords() },
        ) { measure, set ->
            Field(strings.name, measure.name, Modifier.weight(1f)) { set(measure.copy(name = it)) }
            Picker(strings.type, measure.type, MEASURE_TYPES, text = ::optionName) { set(measure.copy(type = it)) }
            Field(strings.unit, measure.unit.orEmpty(), Modifier.weight(1f)) { set(measure.copy(unit = it.ifBlank { null })) }
            Field(strings.label, measure.label.orEmpty(), Modifier.weight(1f)) { set(measure.copy(label = it.ifBlank { null })) }
        }

        ListEditor(
            strings.dimensions,
            strings.addDimension,
            dataset.dimensions,
            { form.dataset = dataset.copy(dimensions = it) },
            { Dimension("") },
            { listOfNotNull(it.name, it.label).joinWords() },
        ) { dimension, set ->
            Field(strings.name, dimension.name, Modifier.weight(1f)) { set(dimension.copy(name = it)) }
            Field(strings.label, dimension.label.orEmpty(), Modifier.weight(1f)) { set(dimension.copy(label = it.ifBlank { null })) }
        }

        ListEditor(strings.calculatedMeasures, strings.addCalculatedMeasure, form.calculated, {
            form.calculated = it
        }, { "" to "" }, { (name, expression) -> if (name.isBlank()) expression else "$name = $expression" }) { (name, expression), set ->
            Field(strings.name, name, Modifier.weight(1f)) { set(it to expression) }
            Field(strings.expression, expression, Modifier.weight(3f), help = strings.expressionHelp) { set(name to it) }
        }

        ErrorText(errors["names"])
        Field(
            strings.retention,
            form.retention,
            Modifier.padding(top = SMALL_MEDIUM_PADDING),
            keyboardType = KeyboardType.Number,
            help = strings.retentionHelp,
            error = errors["retention"],
            onBlur = { form.shown.leave("retention") },
        ) {
            form.retention = it
        }

        Row(Modifier.padding(top = SMALL_MEDIUM_PADDING), horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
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

@Composable
fun AdminListDetail(
    items: List<DefinitionSummary>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    newText: String,
    backText: String,
    onBack: () -> Unit,
    status: @Composable (String) -> Unit = {},
    detail: (@Composable () -> Unit)?,
) {
    val compact = isCompact()
    val guard = LocalLeaveGuard.current
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(MEDIUM_PADDING)) {
        if (!compact || detail == null) {
            AdminList(
                items,
                selectedId,
                { id -> guard.leave { onSelect(id) } },
                { guard.leave(onNew) },
                newText,
                status,
                if (compact) Modifier.fillMaxWidth() else Modifier.width(LIST_WIDTH),
            )
        }
        if (detail != null) {
            Column {
                if (compact) {
                    TextButton(onClick = { guard.leave(onBack) }) {
                        Icon(MaterialSymbols.Rounded.Arrow_back, contentDescription = null)
                        Text(backText)
                    }
                }
                detail()
            }
        }
    }
}

@Composable
private fun AdminList(
    items: List<DefinitionSummary>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    newText: String,
    status: @Composable (String) -> Unit,
    modifier: Modifier,
) {
    Column(modifier.fillMaxHeight().verticalScroll(rememberScrollState())) {
        Button(onClick = onNew) {
            Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
            Text(newText)
        }
        Spacer(Modifier.padding(top = SMALL_PADDING))
        items.forEach { item ->
            NavigationDrawerItem(
                label = {
                    Column {
                        Text(item.label?.ifBlank { null } ?: item.id, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        status(item.id)
                    }
                },
                selected = item.id == selectedId,
                onClick = { onSelect(item.id) },
            )
        }
    }
}
