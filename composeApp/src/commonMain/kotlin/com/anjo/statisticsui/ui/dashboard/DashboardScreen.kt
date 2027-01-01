package com.anjo.statisticsui.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavHostController
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Dashboard
import com.anjo.statisticsui.model.Widget
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.ScreenHeader
import com.anjo.statisticsui.ui.common.Skeleton
import com.anjo.statisticsui.ui.common.cardColors
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Delete
import com.composables.icons.materialsymbols.rounded.Edit
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

internal val RANGES
    get() = listOf(strings.hour1 to 1.hours, strings.hours24 to 1.days, strings.days7 to 7.days, strings.days30 to 30.days)

internal fun rangeText(iso: String) =
    if (iso.isBlank()) strings.notSet else RANGES.firstOrNull { (_, duration) -> duration.toIsoString() == iso }?.first ?: iso

private val ROW_HEIGHT = 96.dp
private const val SKELETON_ROWS = 4
private const val STALE_ALPHA = 0.4f

@Composable
fun DashboardScreen(
    id: String,
    navController: NavHostController,
    state: DashboardState = rememberDashboardState(id),
) {
    LaunchedEffect(state) { state.load() }
    LaunchedEffect(state.dashboard, state.range, state.values, state.editing) { state.runQueries() }
    val dashboard = state.dashboard

    Column(Modifier.fillMaxSize().padding(screenPadding())) {
        ScreenHeader(dashboard?.title?.ifBlank { null } ?: id, onBack = { navController.popBackStack() }) {
            if (!state.editing && dashboard?.canEdit == true) {
                IconButton(onClick = { state.confirmingDelete = true }) {
                    Icon(MaterialSymbols.Rounded.Delete, contentDescription = strings.deleteDashboard)
                }
                if (isCompact()) {
                    IconButton(onClick = { state.editing = true }) {
                        Icon(MaterialSymbols.Rounded.Edit, contentDescription = strings.editDashboard)
                    }
                } else {
                    FilledTonalButton(onClick = { state.editing = true }) {
                        Icon(MaterialSymbols.Rounded.Edit, contentDescription = null)
                        Text(strings.editDashboard, Modifier.padding(start = SPACE_8))
                    }
                }
            }
        }
        if (state.confirmingDelete) {
            DeleteDashboardDialog(
                title = dashboard?.title?.ifBlank { null } ?: id,
                onDismiss = { state.confirmingDelete = false },
                onDelete = { state.delete { navController.popBackStack() } },
            )
        }
        ErrorText(state.error)
        when {
            dashboard == null -> {
                if (state.error == null) Skeleton(Modifier.fillMaxWidth().height(ROW_HEIGHT * SKELETON_ROWS))
            }

            state.editing -> {
                DashboardEditor(initial = dashboard, onSave = state::save, onCancel = { state.editing = false })
            }

            else -> {
                DashboardView(dashboard, state)
            }
        }
    }
}

@Composable
private fun DeleteDashboardDialog(
    title: String,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.deleteDashboardQuestion(title)) },
        text = { Text(strings.deleteDashboardHelp) },
        confirmButton = {
            TextButton(
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) { Text(strings.delete) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}

@Composable
private fun DashboardView(
    dashboard: Dashboard,
    state: DashboardState,
) {
    VariableBar(dashboard, state.values, state.datasets, state.range, state::showLast, onChange = state::select)
    if (dashboard.widgets.isEmpty()) {
        Text(
            strings.noWidgets,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = SPACE_16),
        verticalArrangement = Arrangement.spacedBy(SPACE_16),
    ) {
        val compact = isCompact()
        val rows = if (compact) dashboard.widgets.map(::listOf) else layoutRows(dashboard.widgets)
        val drag = remember { TileDrag() }
        rows.forEach { row ->
            val raised = if (row.any { it.id == drag.active }) 1f else 0f
            Row(Modifier.fillMaxWidth().zIndex(raised), horizontalArrangement = Arrangement.spacedBy(SPACE_16)) {
                row.forEach { widget ->
                    Tile(
                        id = widget.id,
                        size = widget.size(),
                        drag = drag,
                        columnsResizable = !compact,
                        rowHeight = ROW_HEIGHT * LocalDensity.current.fontScale.coerceAtLeast(1f),
                        onResize = { state.resize(widget.id, it) },
                        onMove = { state.move(widget.id, it) },
                        modifier = Modifier.weight(if (compact) 1f else widget.span().toFloat()),
                    ) { WidgetCard(widget, state) }
                }
                val free = if (compact) 0 else COLUMNS - row.sumOf { it.span() }
                if (free > 0) Spacer(Modifier.weight(free.toFloat()))
            }
        }
    }
}

@Composable
private fun WidgetCard(
    widget: Widget,
    state: DashboardState,
) {
    Card(
        colors = cardColors(),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxSize(),
    ) {
        Column(Modifier.fillMaxSize().padding(SPACE_16)) {
            Text(
                resolveText(widget.title.ifBlank { widget.id }, state.values),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(end = SPACE_24, bottom = SPACE_8).semantics { heading() },
            )
            val freshness = if (state.stale && widget.id in state.results) STALE_ALPHA else 1f
            Widget(
                widget,
                state.results[widget.id],
                state.datasets[widget.query.dataset],
                Modifier.weight(1f).alpha(freshness),
                state.shownRange,
                state.viewOf(widget.id),
            ) { state.look(widget, it) }
        }
    }
}

@Composable
fun NewDashboardDialog(
    existingIds: List<String>,
    onDismiss: () -> Unit,
    onCreated: (String) -> Unit,
    state: NewDashboardState = rememberNewDashboardState(existingIds),
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newDashboard) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
                Field(strings.id, state.id, help = strings.idHelp, error = state.errors["id"], onBlur = { state.shown.leave("id") }) {
                    state.id = it
                }
                Field(strings.title, state.title) { state.title = it }
                ErrorText(state.error)
            }
        },
        confirmButton = {
            Button(onClick = { state.create(onCreated) }) { Text(strings.createDashboard) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(strings.cancel) } },
    )
}
