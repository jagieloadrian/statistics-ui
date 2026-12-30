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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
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
import com.anjo.statisticsui.ui.common.Detail
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.ListEditor
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.ScreenHeader
import com.anjo.statisticsui.ui.common.SectionCard
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.StateChip
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.dashboard.displayZone
import com.anjo.statisticsui.ui.dashboard.shortTime
import com.anjo.statisticsui.ui.theme.PreviewTheme
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.anjo.statisticsui.ui.theme.success
import com.anjo.statisticsui.ui.theme.warning
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Account_tree
import com.composables.icons.materialsymbols.rounded.Key
import com.composables.icons.materialsymbols.rounded.Refresh
import com.composables.icons.materialsymbols.rounded.Science
import com.composables.icons.materialsymbols.rounded.Sensors
import com.composables.icons.materialsymbols.rounded.Swap_vert
import com.composables.icons.materialsymbols.rounded.Tune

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
    val zone = displayZone()
    val guard = LocalLeaveGuard.current
    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        ScreenHeader(strings.sources) {
            if (!isCompact()) {
                TextButton(onClick = { state.bundleOpen = true }) { Text(strings.exportImport) }
            } else if (state.selected == null) {
                IconButton(onClick = { state.bundleOpen = true }) {
                    Icon(MaterialSymbols.Rounded.Swap_vert, contentDescription = strings.exportImport)
                }
            }
            if (!isCompact() || state.selected == null) {
                NewButton(strings.newSource, emphasized = state.selected == null) { guard.leave(state::startNew) }
            }
        }
        ErrorText(state.error)
        AdminListDetail(
            AdminItems(
                MaterialSymbols.Rounded.Sensors,
                state.listed,
                state.loading,
                strings.noSources,
                state.selectedId,
                state::select,
            ),
            backText = strings.allSources,
            onBack = state::close,
            subtitle = { item ->
                state.states[item.id]?.let { strings.lastRecord(it.lastRecordAt?.shortTime(zone) ?: strings.never) }
            },
            status = { id -> state.states[id]?.let { StateChip(it.state) } },
            detail = state.selected?.let { source -> { key(state.editing) { SourceDetail(state, source) } } },
        )
    }
}

@Composable
private fun SourceDetail(
    state: SourcesState,
    source: Source,
) {
    val form = rememberSourceFormState(source, state.isNew, state.sources.map { it.id })
    val guard = LocalLeaveGuard.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
        if (state.editing) {
            SourceForm(
                form,
                datasets = state.datasets,
                pubsub = state.pubsub,
                onSaved = state::onSaved,
                onCancel = { guard.leave { if (state.isNew) state.close() else state.editing = false } },
                onDelete = { state.delete(source.id) },
            )
        } else {
            SourceStatusCards(source, onPause = { paused -> form.setPaused(paused, state::onSaved) })
            SectionCard(strings.details, MaterialSymbols.Rounded.Tune) {
                Detail(strings.dataset, source.dataset)
                Detail(strings.channel, optionName(source.channel.type))
                SelectionContainer { Text(source.ingestAddress(state.pubsub)) }
                Detail(strings.mapping, form.rows.joinToString("\n", transform = ::mappingSummary))
                FilledTonalButton(onClick = { state.editing = true }) { Text(strings.editSource) }
            }
            ErrorText(form.error)
        }
    }
}

@Composable
private fun SourceForm(
    form: SourceFormState,
    datasets: List<String>,
    pubsub: PubSubInfo?,
    onSaved: (Source) -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
) {
    val source = form.source
    val errors = form.errors
    var asJson by remember { mutableStateOf(false) }
    GuardUnsaved(form.changed)
    SectionCard(strings.details, MaterialSymbols.Rounded.Tune) {
        Field(
            strings.id,
            source.id,
            enabled = form.isNew,
            error = errors["id"],
            onBlur = { form.shown.leave("id") },
        ) { form.edit(source.copy(id = it)) }
        Field(strings.optional(strings.label), source.label.orEmpty()) { form.edit(source.copy(label = it.ifBlank { null })) }
        Picker(strings.dataset, source.dataset, datasets) { form.edit(source.copy(dataset = it)) }
        ErrorText(errors["dataset"]?.let { "${strings.dataset}: $it" })
        Picker(
            strings.channel,
            source.channel.type,
            CHANNEL_TYPES,
            text = ::optionName,
        ) { form.edit(source.copy(channel = Channel(it))) }
        ErrorText(errors["channel"]?.let { "${strings.channel}: $it" })
        Text(
            source.ingestAddress(pubsub),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Field(
            strings.rateLimit,
            form.rate,
            keyboardType = KeyboardType.Decimal,
            error = errors["rate"],
            onBlur = { form.shown.leave("rate") },
        ) { form.rate = it }
    }
    ListEditor(
        strings.mapping,
        strings.addField,
        form.rows,
        form::editRows,
        { MapRow() },
        ::mappingSummary,
        icon = MaterialSymbols.Rounded.Account_tree,
    ) { row, set -> MappingRow(row, set) }
    if (asJson || errors["mapping"] != null) {
        Field(
            strings.mappingJson,
            form.mappingJson,
            Modifier.height(220.dp),
            singleLine = false,
            error = errors["mapping"],
            onBlur = { form.shown.leave("mapping") },
        ) { form.mappingJson = it }
        TextButton(onClick = form::applyJson) { Text(strings.applyJson) }
    } else {
        TextButton(onClick = { asJson = true }) { Text(strings.editAsJson) }
    }
    if (!form.isNew) MappingTestCard(source.id, form::mapping)
    ErrorText(form.error)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
        Button(onClick = { form.save(onSaved) }) { Text(strings.saveSource) }
        TextButton(onClick = onCancel) { Text(strings.cancel) }
        if (!form.isNew) {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(strings.deleteSource) }
        }
    }
}

@Composable
private fun MappingRow(
    row: MapRow,
    set: (MapRow) -> Unit,
) {
    Field(strings.target, row.target) { set(row.copy(target = it)) }
    Field(strings.path, row.path) { set(row.copy(path = it)) }
    CheckboxField(strings.dimension, row.dim) { set(row.copy(dim = it)) }
    if (!row.dim) {
        CheckboxField(strings.required, row.required) { set(row.copy(required = it)) }
        Field(strings.optional(strings.min), row.min) { set(row.copy(min = it)) }
        Field(strings.optional(strings.max), row.max) { set(row.copy(max = it)) }
    }
}

@Composable
private fun SourceStatusCards(
    source: Source,
    onPause: (Boolean) -> Unit,
    ops: SourceOpsState = rememberSourceOpsState(source.id),
) {
    LaunchedEffect(source) { ops.refresh() }
    val zone = displayZone()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    SectionCard(
        strings.status,
        MaterialSymbols.Rounded.Sensors,
        actions = {
            IconButton(onClick = ops::refresh) { Icon(MaterialSymbols.Rounded.Refresh, contentDescription = strings.refresh, tint = muted) }
        },
    ) {
        ops.status?.let { status ->
            StateChip(status.state)
            Text(
                strings.lastRecord(status.lastRecordAt?.shortTime(zone) ?: strings.never),
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_4)) {
                Text(strings.accepted(status.accepted.hour, status.accepted.day), color = muted)
                Text(strings.rejected(status.rejected.hour, status.rejected.day), color = muted)
            }
            status.rejections.forEach { rejection ->
                Column {
                    Text(
                        "${rejection.at.shortTime(zone)}  ${rejection.reason}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    rejection.excerpt?.let { Text(it, color = muted, style = MaterialTheme.typography.bodyMedium) }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().toggleable(source.paused, role = Role.Switch, onValueChange = onPause),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.paused, Modifier.weight(1f))
            Switch(checked = source.paused, onCheckedChange = null, modifier = Modifier.padding(vertical = SPACE_8))
        }
    }
    TokenCard(ops)
    ErrorText(ops.error)
}

@Composable
private fun TokenCard(ops: SourceOpsState) {
    val clipboard = LocalClipboardManager.current
    SectionCard(strings.token, MaterialSymbols.Rounded.Key) {
        ConfirmButton(strings.newToken, strings.newTokenHelp, strings.createToken, ops::rotateCredential)
        ops.token?.let {
            Text(strings.copyToken, color = MaterialTheme.colorScheme.warning)
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer(Modifier.weight(1f)) { Text(it) }
                TextButton(onClick = { clipboard.setText(AnnotatedString(it)) }) { Text(strings.copy) }
            }
        }
    }
}

@Composable
private fun MappingTestCard(
    sourceId: String,
    mapping: () -> List<Rule>,
    ops: SourceOpsState = rememberSourceOpsState(sourceId),
) {
    SectionCard(strings.testMapping, MaterialSymbols.Rounded.Science) {
        Field(
            strings.samplePayload,
            ops.sample,
            Modifier.height(160.dp),
            singleLine = false,
            error = ops.sampleError,
        ) { ops.sample = it }
        OutlinedButton(onClick = { ops.testMapping(mapping) }) { Text(strings.testMapping) }
        ops.test?.let { test ->
            Text(strings.records(test.records.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
            test.records.forEach {
                SelectionContainer { Text(it.toString(), style = MaterialTheme.typography.bodyMedium) }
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
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
                OutlinedButton(onClick = bundle::export) { Text(strings.exportBundle) }
                Button(onClick = bundle::import) { Text(strings.importBundle) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.close) } },
    )
}

private fun mappingSummary(row: MapRow) = if (row.path.isBlank()) row.target else strings.mappedFrom(row.target, row.path)

@Composable
private fun MappingRowsPreview(dark: Boolean) {
    PreviewTheme(dark) {
        Column(Modifier.padding(SPACE_8), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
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
