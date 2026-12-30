package com.anjo.statisticsui.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.model.DefinitionSummary
import com.anjo.statisticsui.ui.common.EXPANDED_MIN_WIDTH
import com.anjo.statisticsui.ui.common.FORM_WIDTH
import com.anjo.statisticsui.ui.common.IconBadge
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import com.anjo.statisticsui.ui.common.Skeleton
import com.anjo.statisticsui.ui.common.cardColors
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_back

private val LIST_WIDTH = 340.dp
private val CARD_HEIGHT = 80.dp
private const val SKELETONS = 3

class AdminItems(
    val icon: ImageVector,
    val items: List<DefinitionSummary>,
    val loading: Boolean,
    val emptyText: String,
    val selectedId: String?,
    val onSelect: (String) -> Unit,
)

@Composable
fun AdminListDetail(
    list: AdminItems,
    backText: String,
    onBack: () -> Unit,
    subtitle: (DefinitionSummary) -> String?,
    status: @Composable (String) -> Unit = {},
    detail: (@Composable () -> Unit)?,
) {
    if (detail == null) {
        AdminList(list, subtitle, status, Modifier.fillMaxSize())
        return
    }
    val guard = LocalLeaveGuard.current
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(SPACE_24)) {
        val onePane = windowWidth() < EXPANDED_MIN_WIDTH
        if (!onePane) AdminList(list, subtitle, status, Modifier.width(LIST_WIDTH))
        Column(Modifier.weight(1f)) {
            if (onePane) {
                TextButton(onClick = { guard.leave(onBack) }) {
                    Icon(MaterialSymbols.Rounded.Arrow_back, contentDescription = null)
                    Text(backText, Modifier.padding(start = SPACE_8))
                }
            }
            Box(Modifier.widthIn(max = FORM_WIDTH)) { detail() }
        }
    }
}

@Composable
fun NewButton(
    text: String,
    emphasized: Boolean,
    onClick: () -> Unit,
) {
    val content: @Composable RowScope.() -> Unit = {
        Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
        Text(text, Modifier.padding(start = SPACE_8))
    }
    if (emphasized) Button(onClick, content = content) else FilledTonalButton(onClick, content = content)
}

@Composable
private fun AdminList(
    list: AdminItems,
    subtitle: (DefinitionSummary) -> String?,
    status: @Composable (String) -> Unit,
    modifier: Modifier,
) {
    val guard = LocalLeaveGuard.current
    LazyVerticalGrid(
        GridCells.Adaptive(LIST_WIDTH),
        modifier,
        horizontalArrangement = Arrangement.spacedBy(SPACE_16),
        verticalArrangement = Arrangement.spacedBy(SPACE_12),
    ) {
        if (list.items.isEmpty()) {
            if (list.loading) {
                items(SKELETONS) { Skeleton(Modifier.fillMaxWidth().height(CARD_HEIGHT)) }
            } else {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(list.emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(list.items, key = { it.id }) { item ->
            AdminCard(item, list.icon, subtitle(item), item.id == list.selectedId, { status(item.id) }) {
                guard.leave { list.onSelect(item.id) }
            }
        }
    }
}

@Composable
private fun AdminCard(
    item: DefinitionSummary,
    icon: ImageVector,
    subtitle: String?,
    selected: Boolean,
    status: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected },
        shape = MaterialTheme.shapes.large,
        colors = cardColors(selected),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(SPACE_16),
            horizontalArrangement = Arrangement.spacedBy(SPACE_12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(icon)
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(SPACE_8),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        item.label?.ifBlank { null } ?: item.id,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
                status()
            }
        }
    }
}
