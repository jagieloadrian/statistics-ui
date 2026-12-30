package com.anjo.statisticsui.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.ui.theme.PreviewTheme
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.anjo.statisticsui.ui.theme.success
import com.anjo.statisticsui.ui.theme.warning
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Sensors

private val BADGE_SIZE = 40.dp
private val TWO_PANES_MIN_WIDTH = 1200.dp

@Composable
fun cardColors(selected: Boolean = false) =
    CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.run { if (selected) secondaryContainer else surfaceContainerLow },
        contentColor = MaterialTheme.colorScheme.run { if (selected) onSecondaryContainer else onSurface },
    )

@Composable
fun SectionCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = cardColors()) {
        Column(Modifier.padding(SPACE_16), verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SPACE_12)) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                SectionTitle(title, Modifier.weight(1f))
                actions()
            }
            content()
        }
    }
}

@Composable
fun IconBadge(icon: ImageVector) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(BADGE_SIZE)) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(SPACE_8),
        )
    }
}

@Composable
fun Skeleton(modifier: Modifier) =
    Box(modifier.clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.surfaceContainerHighest))

@Composable
fun StateChip(
    state: String,
    count: Int? = null,
) {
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
            optionName(state) + count?.let { ": $it" }.orEmpty(),
            color = color,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = SPACE_8, vertical = 2.dp),
        )
    }
}

@Composable
fun Detail(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value)
    }
}

@Composable
fun TwoPanes(
    start: @Composable ColumnScope.() -> Unit,
    end: @Composable ColumnScope.() -> Unit,
) {
    if (windowWidth() < TWO_PANES_MIN_WIDTH) {
        Column(Modifier.widthIn(max = FORM_WIDTH), verticalArrangement = Arrangement.spacedBy(SPACE_16)) {
            start()
            end()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(SPACE_16)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SPACE_16), content = start)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SPACE_16), content = end)
        }
    }
}

@Composable
private fun CardsPreview(dark: Boolean) {
    PreviewTheme(dark) {
        SectionCard("Living room", MaterialSymbols.Rounded.Sensors, Modifier.padding(SPACE_16)) {
            StateChip("receiving")
            Detail("Dataset", "climate")
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun CardsLight() = CardsPreview(dark = false)

@Preview(widthDp = 360)
@Composable
private fun CardsDark() = CardsPreview(dark = true)
