package com.anjo.statisticsui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.ui.common.EXPANDED_MIN_WIDTH
import com.anjo.statisticsui.ui.common.windowWidth
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_24
import com.anjo.statisticsui.ui.theme.SPACE_4
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Database
import com.composables.icons.materialsymbols.rounded.Home
import com.composables.icons.materialsymbols.rounded.Person
import com.composables.icons.materialsymbols.rounded.Sensors

private val DRAWER_WIDTH = 240.dp

private enum class MenuItem(
    val screen: Screen,
    val label: () -> String,
    val icon: ImageVector,
    val adminOnly: Boolean = false,
) {
    HOME(Screen.Main, { strings.home }, MaterialSymbols.Rounded.Home),
    SOURCES(Screen.Sources, { strings.sources }, MaterialSymbols.Rounded.Sensors, adminOnly = true),
    DATASETS(Screen.Datasets, { strings.datasets }, MaterialSymbols.Rounded.Database, adminOnly = true),
    ACCOUNT(Screen.Account, { strings.account }, MaterialSymbols.Rounded.Person),
}

@Composable
fun AppShell(
    route: String?,
    visible: Boolean,
    isAdmin: Boolean,
    onOpen: (Screen) -> Unit,
    content: @Composable () -> Unit,
) {
    val items = MenuItem.entries.filter { isAdmin || !it.adminOnly }
    val selected = items.firstOrNull { it.screen.route == route } ?: MenuItem.HOME
    val wide = windowWidth() >= EXPANDED_MIN_WIDTH

    Row(Modifier.fillMaxSize()) {
        if (visible && wide) Drawer(items, selected, onOpen)
        Column(Modifier.weight(1f)) {
            Box(Modifier.weight(1f)) { content() }
            if (visible && !wide) BottomBar(items, selected, onOpen)
        }
    }
}

@Composable
private fun BottomBar(
    items: List<MenuItem>,
    selected: MenuItem,
    onOpen: (Screen) -> Unit,
) {
    NavigationBar {
        items.forEach { item ->
            NavigationBarItem(
                selected = selected == item,
                onClick = { onOpen(item.screen) },
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.label(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}

@Composable
private fun Drawer(
    items: List<MenuItem>,
    selected: MenuItem,
    onOpen: (Screen) -> Unit,
) {
    PermanentDrawerSheet(Modifier.width(DRAWER_WIDTH)) {
        Text(
            text = "StatsFlow",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.headlineMedium.fontSize),
            modifier = Modifier.padding(SPACE_24),
        )
        items.forEach { item ->
            NavigationDrawerItem(
                label = { Text(item.label()) },
                selected = selected == item,
                onClick = { onOpen(item.screen) },
                icon = { Icon(item.icon, contentDescription = null) },
                modifier = Modifier.padding(horizontal = SPACE_12, vertical = SPACE_4),
            )
        }
    }
}
