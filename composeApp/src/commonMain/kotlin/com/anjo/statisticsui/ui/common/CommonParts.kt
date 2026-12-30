package com.anjo.statisticsui.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.plain
import com.anjo.statisticsui.ui.theme.SPACE_12
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_32
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.anjo.statisticsui.validation.FieldErrors
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Add
import com.composables.icons.materialsymbols.rounded.Arrow_back
import com.composables.icons.materialsymbols.rounded.Delete
import com.composables.icons.materialsymbols.rounded.Error
import com.composables.icons.materialsymbols.rounded.Expand_less
import com.composables.icons.materialsymbols.rounded.Expand_more

val LocalPrefs = compositionLocalOf { Prefs() }

val FORM_WIDTH = 600.dp
private val COMPACT_MAX_WIDTH = 600.dp
val EXPANDED_MIN_WIDTH = 840.dp
val TOUCH_SIZE = 48.dp

@Composable
fun windowWidth(): Dp =
    with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width
            .toDp()
    }

@Composable
fun isCompact() = windowWidth() < COMPACT_MAX_WIDTH

@Composable
fun screenPadding() = if (isCompact()) SPACE_16 else SPACE_32

@Composable
fun ScreenHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {},
) {
    val guard = LocalLeaveGuard.current
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = SPACE_16),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            onBack?.let { back ->
                IconButton(onClick = { guard.leave(back) }) {
                    Icon(MaterialSymbols.Rounded.Arrow_back, contentDescription = strings.back)
                }
            }
            ScreenTitle(title)
        }
        Row(verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

@Composable
fun ScreenTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = if (isCompact()) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics { heading() },
    )
}

@Composable
fun ErrorText(error: String?) {
    if (error != null) {
        Row(Modifier.padding(vertical = SPACE_8), horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
            Icon(MaterialSymbols.Rounded.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun Field(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    help: String? = null,
    error: String? = null,
    onBlur: () -> Unit = {},
    onChange: (String) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        enabled = enabled,
        singleLine = singleLine,
        isError = error != null,
        supportingText = (error ?: help)?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier =
            modifier.fillMaxWidth().onFocusChanged {
                if (focused && !it.isFocused) onBlur()
                focused = it.isFocused
            },
    )
}

class ShownErrors {
    private var submitted by mutableStateOf(false)
    private var left by mutableStateOf(emptySet<String>())

    fun leave(field: String) {
        left += field
    }

    fun submit() {
        submitted = true
    }

    fun reset() {
        submitted = false
        left = emptySet()
    }

    fun of(errors: FieldErrors): FieldErrors = if (submitted) errors else errors.filterKeys { it in left }
}

@Composable
fun CheckboxField(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.heightIn(min = TOUCH_SIZE).toggleable(checked, role = Role.Checkbox, onValueChange = onChange).padding(end = SPACE_8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked, onCheckedChange = null, modifier = Modifier.padding(SPACE_8))
        Text(label, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun ConfirmButton(
    text: String,
    consequence: String,
    confirmText: String,
    onConfirm: () -> Unit,
) {
    var asking by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { asking = true }) { Text(text) }
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("$text?") },
            text = { Text(consequence) },
            confirmButton = {
                TextButton(
                    onClick = {
                        asking = false
                        onConfirm()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(confirmText) }
            },
            dismissButton = { TextButton(onClick = { asking = false }) { Text(strings.cancel) } },
        )
    }
}

@Composable
fun Picker(
    label: String,
    value: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    text: (String) -> String = { it },
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    PickerBox(label, text(value), open, { open = it }, modifier.fillMaxWidth()) {
        options.forEach { option ->
            DropdownMenuItem(text = { Text(text(option)) }, onClick = {
                open = false
                onSelect(option)
            })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerBox(
    label: String,
    value: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    menuWidth: Dp = Dp.Unspecified,
    menu: @Composable ColumnScope.() -> Unit,
) {
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = onOpenChange, modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = open) },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = open,
            onDismissRequest = { onOpenChange(false) },
            modifier = Modifier.width(menuWidth),
            matchAnchorWidth = menuWidth == Dp.Unspecified,
            content = menu,
        )
    }
}

@Composable
fun <T> ListEditor(
    title: String,
    addText: String,
    items: List<T>,
    onChange: (List<T>) -> Unit,
    new: () -> T,
    summary: (T) -> String,
    icon: ImageVector? = null,
    row: @Composable ColumnScope.(T, (T) -> Unit) -> Unit,
) {
    if (icon == null) {
        SectionTitle(title)
        ListRows(addText, items, onChange, new, summary, row)
    } else {
        SectionCard(title, icon) { ListRows(addText, items, onChange, new, summary, row) }
    }
}

@Composable
private fun <T> ListRows(
    addText: String,
    items: List<T>,
    onChange: (List<T>) -> Unit,
    new: () -> T,
    summary: (T) -> String,
    row: @Composable ColumnScope.(T, (T) -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf<Int?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
        items.forEachIndexed { i, item ->
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier
                            .clickable(role = Role.Button) { open = if (open == i) null else i }
                            .padding(start = SPACE_16),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (open == i) MaterialSymbols.Rounded.Expand_less else MaterialSymbols.Rounded.Expand_more,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            summary(item).ifBlank { strings.notSet },
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f).padding(horizontal = SPACE_8, vertical = SPACE_12),
                        )
                        IconButton(
                            onClick = {
                                open = null
                                onChange(items.filterIndexed { j, _ -> j != i })
                            },
                        ) {
                            Icon(
                                MaterialSymbols.Rounded.Delete,
                                contentDescription = strings.remove,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (open == i) {
                        Column(
                            Modifier.padding(start = SPACE_16, end = SPACE_16, bottom = SPACE_16),
                            verticalArrangement = Arrangement.spacedBy(SPACE_16),
                        ) {
                            row(item) { changed -> onChange(items.mapIndexed { j, old -> if (j == i) changed else old }) }
                        }
                    }
                }
            }
        }
    }
    TextButton(
        onClick = {
            open = items.size
            onChange(items + new())
        },
    ) {
        Icon(MaterialSymbols.Rounded.Add, contentDescription = null)
        Text(addText)
    }
}

fun List<String>.joinWords() = filter { it.isNotBlank() }.distinctBy { it.lowercase() }.joinToString(", ")

@Composable
fun NumberField(
    label: String,
    value: Double?,
    modifier: Modifier = Modifier,
    help: String? = null,
    error: String? = null,
    onBlur: () -> Unit = {},
    onChange: (Double?) -> Unit,
) {
    var text by remember { mutableStateOf(value?.plain().orEmpty()) }
    val changedOutside = text.toDoubleOrNull() != value
    if (changedOutside) text = value?.plain().orEmpty()
    Field(label, text, modifier, keyboardType = KeyboardType.Decimal, help = help, error = error, onBlur = onBlur) {
        text = it
        onChange(it.toDoubleOrNull())
    }
}
