package com.anjo.statisticsui.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.CHANNEL_TYPES
import com.anjo.statisticsui.model.Channel
import com.anjo.statisticsui.model.MapRow
import com.anjo.statisticsui.model.PubSubInfo
import com.anjo.statisticsui.model.Rule
import com.anjo.statisticsui.model.Source
import com.anjo.statisticsui.model.ingestAddress
import com.anjo.statisticsui.ui.common.CheckboxField
import com.anjo.statisticsui.ui.common.ConfirmButton
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.ListEditor
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.ScreenHeader
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.dashboard.displayZone
import com.anjo.statisticsui.ui.dashboard.shortTime
import com.anjo.statisticsui.ui.theme.MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.PreviewTheme
import com.anjo.statisticsui.ui.theme.SMALL_PADDING
import com.anjo.statisticsui.ui.theme.success
import com.anjo.statisticsui.ui.theme.warning
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Refresh

@Composable
fun SourcesScreen(state: SourcesState = rememberSourcesState()) {
    LaunchedEffect(Unit) { state.reload() }

    Box(Modifier.fillMaxSize()) {
        SourcesContent(state)
        SnackbarHost(state.snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (state.bundleOpen) BundleDialog(onDismiss = state::closeBundle)
}

@Composable
private fun SourcesContent(state: SourcesState) {
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        ScreenHeader(strings.sources) {
            OutlinedButton(onClick = { state.bundleOpen = true }) { Text(strings.exportImport) }
        }
        ErrorText(state.error)
        AdminListDetail(
            items = state.listed,
            selectedId = state.selectedId,
            onSelect = state::select,
            onNew = state::startNew,
            newText = strings.newSource,
            backText = strings.allSources,
            onBack = state::close,
            status = { id -> state.states[id]?.let { StateChip(it) } },
            detail =
                state.selected?.let { source ->
                    {
                        SourceForm(
                            rememberSourceFormState(source, state.isNew, state.sources.map { it.id }),
                            datasets = state.datasets,
                            pubsub = state.pubsub,
                            onSaved = state::onSaved,
                            onDelete = { state.delete(source.id) },
                        )
                    }
                },
        )
    }
}

@Composable
private fun SourceForm(
    form: SourceFormState,
    datasets: List<String>,
    pubsub: PubSubInfo?,
    onSaved: (Source) -> Unit,
    onDelete: () -> Unit,
) {
    val source = form.source
    val errors = form.errors
    var asJson by remember { mutableStateOf(false) }
    GuardUnsaved(form.changed)
    val fields: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING),
                verticalArrangement = Arrangement.spacedBy(SMALL_PADDING),
            ) {
                Field(
                    strings.id,
                    source.id,
                    enabled = form.isNew,
                    error = errors["id"],
                    onBlur = { form.shown.leave("id") },
                ) { form.edit(source.copy(id = it)) }
                Field(strings.label, source.label.orEmpty()) { form.edit(source.copy(label = it.ifBlank { null })) }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING),
                verticalArrangement = Arrangement.spacedBy(SMALL_PADDING),
            ) {
                Picker(strings.dataset, source.dataset, datasets) { form.edit(source.copy(dataset = it)) }
                Picker(
                    strings.channel,
                    source.channel.type,
                    CHANNEL_TYPES,
                    text = ::optionName,
                ) { form.edit(source.copy(channel = Channel(it))) }
                Field(
                    strings.rateLimit,
                    form.rate,
                    keyboardType = KeyboardType.Decimal,
                    error = errors["rate"],
                    onBlur = { form.shown.leave("rate") },
                ) { form.rate = it }
            }
            ErrorText(errors["dataset"]?.let { "${strings.dataset}: $it" })
            ErrorText(errors["channel"]?.let { "${strings.channel}: $it" })
            Text(
                source.ingestAddress(pubsub),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )

            ListEditor(
                strings.mapping,
                strings.addField,
                form.rows,
                form::editRows,
                { MapRow() },
                ::mappingSummary,
            ) { row, set -> MappingRow(row, set) }

            if (asJson || errors["mapping"] != null) {
                Field(
                    strings.mappingJson,
                    form.mappingJson,
                    Modifier.fillMaxWidth().height(220.dp),
                    singleLine = false,
                    error = errors["mapping"],
                    onBlur = { form.shown.leave("mapping") },
                ) { form.mappingJson = it }
                TextButton(onClick = form::applyJson) { Text(strings.applyJson) }
            } else {
                TextButton(onClick = { asJson = true }) { Text(strings.editAsJson) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
                Button(onClick = { form.save(onSaved) }) { Text(strings.saveSource) }
                if (!form.isNew) OutlinedButton(onClick = onDelete) { Text(strings.deleteSource) }
            }
            ErrorText(form.error)
        }
    }
    val ops: @Composable (Modifier) -> Unit = { modifier ->
        if (!form.isNew) SourceOps(source, mapping = form::mapping, onPause = { paused -> form.setPaused(paused, onSaved) }, modifier)
    }

    if (windowWidth() < TWO_PANES_MIN_WIDTH) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(MEDIUM_PADDING)) {
            fields(Modifier)
            ops(Modifier)
        }
    } else {
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(MEDIUM_PADDING)) {
            fields(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()))
            ops(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()))
        }
    }
}

@Composable
private fun RowScope.MappingRow(
    row: MapRow,
    set: (MapRow) -> Unit,
) {
    Field(strings.target, row.target, Modifier.weight(1f)) { set(row.copy(target = it)) }
    Field(strings.path, row.path, Modifier.weight(1.5f)) { set(row.copy(path = it)) }
    CheckboxField(strings.dimension, row.dim) { set(row.copy(dim = it)) }
    if (!row.dim) {
        CheckboxField(strings.required, row.required) { set(row.copy(required = it)) }
        Field(strings.min, row.min, Modifier.width(NUMBER_WIDTH)) { set(row.copy(min = it)) }
        Field(strings.max, row.max, Modifier.width(NUMBER_WIDTH)) { set(row.copy(max = it)) }
    }
}

@Composable
private fun SourceOps(
    source: Source,
    mapping: () -> List<Rule>,
    onPause: (Boolean) -> Unit,
    modifier: Modifier,
    ops: SourceOpsState = rememberSourceOpsState(source.id),
) {
    LaunchedEffect(source) { ops.refresh() }
    val zone = displayZone()
    val clipboard = LocalClipboardManager.current

    Column(modifier, verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
            Text(
                strings.status,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(strings.paused, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Switch(checked = source.paused, onCheckedChange = onPause)
            IconButton(onClick = ops::refresh) {
                Icon(
                    MaterialSymbols.Rounded.Refresh,
                    contentDescription = strings.refresh,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ops.status?.let { status ->
            StateChip(status.state)
            Text(
                strings.lastRecord(status.lastRecordAt?.shortTime(zone) ?: strings.never),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings.accepted(status.accepted.hour, status.accepted.day),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                strings.rejected(status.rejected.hour, status.rejected.day),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            status.rejections.forEach { rejection ->
                Text(
                    "${rejection.at.shortTime(zone)}  ${rejection.reason}",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
                rejection.excerpt?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Text(strings.token, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        ConfirmButton(strings.newToken, strings.newTokenHelp, strings.createToken, ops::rotateCredential)
        ops.token?.let {
            Text(strings.copyToken, color = MaterialTheme.colorScheme.warning)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer(Modifier.weight(1f)) { Text(it, color = MaterialTheme.colorScheme.onSurface) }
                TextButton(onClick = { clipboard.setText(AnnotatedString(it)) }) { Text(strings.copy) }
            }
        }

        Text(strings.testMapping, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
        Field(
            strings.samplePayload,
            ops.sample,
            Modifier.fillMaxWidth().height(160.dp),
            singleLine = false,
            error = ops.sampleError,
        ) { ops.sample = it }
        OutlinedButton(onClick = { ops.testMapping(mapping) }) { Text(strings.testMapping) }
        ops.test?.let { test ->
            Text(strings.records(test.records.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
            test.records.forEach {
                SelectionContainer {
                    Text(it.toString(), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                }
            }
            test.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        ErrorText(ops.error)
    }
}

@Composable
private fun BundleDialog(
    onDismiss: () -> Unit,
    bundle: BundleState = rememberBundleState(),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.exportImport) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
                Field(
                    strings.bundleJson,
                    bundle.text,
                    Modifier.fillMaxWidth().height(360.dp),
                    singleLine = false,
                    error = bundle.textError,
                ) { bundle.text = it }
                bundle.result?.let { result ->
                    Text(
                        if (result.errors.isEmpty()) {
                            strings.imported(result.created, result.updated)
                        } else {
                            strings.nothingImported(result.errors.size)
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    result.errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
                }
                ErrorText(bundle.error)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
                OutlinedButton(onClick = bundle::export) { Text(strings.exportBundle) }
                Button(onClick = bundle::import) { Text(strings.importBundle) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.close) } },
    )
}

@Composable
private fun StateChip(state: String) {
    val colors = MaterialTheme.colorScheme
    val color =
        when (state) {
            "receiving" -> colors.success
            "silent" -> colors.warning
            "erroring" -> colors.error
            else -> colors.onSurfaceVariant
        }
    Surface(shape = MaterialTheme.shapes.small, color = colors.surfaceContainerHighest) {
        Text(
            optionName(state),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = SMALL_PADDING, vertical = 2.dp),
        )
    }
}

private val NUMBER_WIDTH = 120.dp
private val TWO_PANES_MIN_WIDTH = 1200.dp

private fun mappingSummary(row: MapRow) = if (row.path.isBlank()) row.target else strings.mappedFrom(row.target, row.path)

@Composable
private fun MappingRowsPreview(dark: Boolean) {
    PreviewTheme(dark) {
        Column(Modifier.padding(SMALL_PADDING), verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
            ListEditor(
                strings.mapping,
                strings.addField,
                listOf(
                    MapRow("device", dim = true, path = "deviceId"),
                    MapRow("temperature", path = "vals.temperature", min = "-40", max = "85"),
                ),
                {},
                { MapRow() },
                ::mappingSummary,
            ) { row, set -> MappingRow(row, set) }
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun MappingRowsNarrow() = MappingRowsPreview(dark = false)

@Preview(widthDp = 900)
@Composable
private fun MappingRowsWide() = MappingRowsPreview(dark = false)

@Preview(widthDp = 900)
@Composable
private fun MappingRowsWideDark() = MappingRowsPreview(dark = true)
