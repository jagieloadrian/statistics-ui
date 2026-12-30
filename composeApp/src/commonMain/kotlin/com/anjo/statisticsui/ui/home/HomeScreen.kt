package com.anjo.statisticsui.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Surface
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
import com.anjo.statisticsui.navigation.Screen
import com.anjo.statisticsui.ui.account.AccountScreen
import com.anjo.statisticsui.ui.common.EXPANDED_MIN_WIDTH
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.ScreenTitle
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.dashboard.NewDashboardDialog
import com.anjo.statisticsui.ui.theme.LARGE_MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.LARGE_PADDING
import com.anjo.statisticsui.ui.theme.LARGE_SMALL_PADDING
import com.anjo.statisticsui.ui.theme.MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_SMALL_PADDING
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_forward
import com.composables.icons.materialsymbols.rounded.Bookmark_add
import com.composables.icons.materialsymbols.rounded.Bookmark_added
import com.composables.icons.materialsymbols.rounded.Dashboard
import com.composables.icons.materialsymbols.rounded.Database
import com.composables.icons.materialsymbols.rounded.Sensors

private val CARD_MIN_WIDTH = 280.dp
private val FULL_LINE: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }

@Composable
fun HomeScreen(
    navController: NavHostController,
    state: HomeState = rememberHomeState(),
) {
    LaunchedEffect(Unit) { state.load() }
    Column(modifier = Modifier.fillMaxSize().padding(screenPadding())) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = MEDIUM_PADDING)) {
            ScreenTitle("Dashboards", Modifier.weight(1f))
            if (state.canCreate) {
                Button(onClick = { state.creating = true }) {
                    Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
                    Text("New dashboard", Modifier.padding(start = SMALL_PADDING))
                }
            }
        }
        ErrorText(state.error)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = CARD_MIN_WIDTH),
            horizontalArrangement = Arrangement.spacedBy(SMALL_MEDIUM_PADDING),
            verticalArrangement = Arrangement.spacedBy(SMALL_MEDIUM_PADDING),
        ) {
            if (state.loading) {
                item(span = FULL_LINE) { Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            } else if (state.dashboards.isEmpty() && state.error == null) {
                item(span = FULL_LINE) {
                    Text(
                        if (state.canCreate) {
                            "No dashboards yet. Create the first one with New dashboard."
                        } else {
                            "No dashboards yet. Ask an editor to share one with you."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(state.sortedDashboards, key = { it.id }) { dashboard ->
                DashboardCard(
                    title = dashboard.label?.ifBlank { null } ?: dashboard.id,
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
private fun DashboardCard(
    title: String,
    favourite: Boolean,
    onFavourite: () -> Unit,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Row(
            Modifier.fillMaxWidth().padding(SMALL_MEDIUM_PADDING),
            horizontalArrangement = Arrangement.spacedBy(SMALL_MEDIUM_PADDING),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer) {
                Icon(
                    MaterialSymbols.Rounded.Dashboard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(LARGE_SMALL_PADDING),
                )
            }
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
                    contentDescription = "Favourite",
                    tint = if (favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
