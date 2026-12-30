package com.anjo.statisticsui.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.navigation.Screen
import com.anjo.statisticsui.ui.account.AccountScreen
import com.anjo.statisticsui.ui.common.EXPANDED_MIN_WIDTH
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.IconBadge
import com.anjo.statisticsui.ui.common.ScreenTitle
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.Skeleton
import com.anjo.statisticsui.ui.common.StateChip
import com.anjo.statisticsui.ui.common.cardColors
import com.anjo.statisticsui.ui.common.isCompact
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.dashboard.NewDashboardDialog
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_32
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.anjo.statisticsui.ui.theme.SPACE_56
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_forward
import com.composables.icons.materialsymbols.rounded.Bookmark_add
import com.composables.icons.materialsymbols.rounded.Bookmark_added
import com.composables.icons.materialsymbols.rounded.Chevron_right
import com.composables.icons.materialsymbols.rounded.Dashboard
import com.composables.icons.materialsymbols.rounded.Database
import com.composables.icons.materialsymbols.rounded.Sensors

private val CARD_MIN_WIDTH = 300.dp
private val SPARKLINE_HEIGHT = 56.dp
private val SKELETON_HEIGHT = 200.dp
private const val SKELETONS = 3
private val FULL_LINE: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@Composable
fun HomeScreen(
    navController: NavHostController,
    state: HomeState = rememberHomeState(),
) {
    LaunchedEffect(Unit) {
        state.load()
        state.loadSourceStates()
    }
    Column(modifier = Modifier.fillMaxSize().padding(screenPadding())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = SPACE_24)) {
            ScreenTitle(strings.dashboards, Modifier.weight(1f))
            if (state.canCreate) {
                Button(onClick = { state.creating = true }) {
                    Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
                    Text(strings.newDashboard, Modifier.padding(start = SPACE_8))
                }
            }
        }
        ErrorText(state.error)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = CARD_MIN_WIDTH),
            horizontalArrangement = Arrangement.spacedBy(SPACE_16),
            verticalArrangement = Arrangement.spacedBy(SPACE_16),
        ) {
            if (state.sourceStates.isNotEmpty()) {
                item(span = FULL_LINE) { SourcesCard(state.sourceStates) { navController.navigate(Screen.Sources.route) } }
            }
            if (state.loading) {
                items(SKELETONS) { Skeleton(Modifier.fillMaxWidth().height(SKELETON_HEIGHT)) }
            } else if (state.dashboards.isEmpty() && state.error == null) {
                item(span = FULL_LINE) {
                    Text(
                        if (state.canCreate) {
                            strings.noDashboardsEditor
                        } else {
                            strings.noDashboardsViewer
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.sortedDashboards, key = { it.id }) { dashboard ->
                LaunchedEffect(dashboard.id) { state.preview(dashboard.id) }
                DashboardCard(
                    title = dashboard.label?.ifBlank { null } ?: dashboard.id,
                    preview = state.previews[dashboard.id],
                    favourite = dashboard.id in state.favourites,
                    onFavourite = { state.toggleFavourite(dashboard.id) },
                ) { navController.navigate(Screen.DashboardView.route(dashboard.id)) }
            }
        }
    }

    if (state.creating) {
        NewDashboardDialog(
            existingIds = state.dashboards.map { it.id },
            onDismiss = { state.creating = false },
            onCreated = { id ->
                state.creating = false
                navController.navigate(Screen.DashboardView.route(id))
            },
        )
    }
}

@Composable
private fun SourcesCard(
    states: Map<String, Int>,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, shape = MaterialTheme.shapes.large, colors = cardColors()) {
        Row(
            Modifier.fillMaxWidth().padding(SPACE_16),
            horizontalArrangement = Arrangement.spacedBy(SPACE_12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(MaterialSymbols.Rounded.Sensors)
            FlowRow(
                Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(SPACE_12),
                verticalArrangement = Arrangement.spacedBy(SPACE_4),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.sources, style = MaterialTheme.typography.titleMedium)
                states.forEach { (state, count) -> StateChip(state, count) }
            }
            Icon(MaterialSymbols.Rounded.Chevron_right, contentDescription = null)
        }
    }
}

@Composable
private fun DashboardCard(
    title: String,
    preview: Result<Preview?>?,
    favourite: Boolean,
    onFavourite: () -> Unit,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, shape = MaterialTheme.shapes.large, colors = cardColors()) {
        Column(Modifier.fillMaxWidth().padding(SPACE_16), verticalArrangement = Arrangement.spacedBy(SPACE_12)) {
            Row(horizontalArrangement = Arrangement.spacedBy(SPACE_12), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(MaterialSymbols.Rounded.Dashboard)
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconToggleButton(checked = favourite, onCheckedChange = { onFavourite() }) {
                    Icon(
                        if (favourite) MaterialSymbols.Rounded.Bookmark_added else MaterialSymbols.Rounded.Bookmark_add,
                        contentDescription = strings.favourite,
                        tint = if (favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            PreviewContent(preview)
        }
    }
}

@Composable
private fun PreviewContent(preview: Result<Preview?>?) {
    val shown = preview?.getOrNull()
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column {
        Text(
            when {
                shown != null -> shown.label
                preview == null -> ""
                preview.isFailure -> strings.widgetError
                else -> strings.noData
            },
            style = MaterialTheme.typography.bodyMedium,
            color = muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(shown?.value.orEmpty(), style = MaterialTheme.typography.displaySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    val chart = Modifier.fillMaxWidth().height(SPARKLINE_HEIGHT)
    when {
        preview == null -> Skeleton(chart)
        shown == null -> if (!isCompact()) Spacer(chart)
        else -> Box(chart) { Sparkline(shown.lines, Modifier.fillMaxSize()) }
    }
}
