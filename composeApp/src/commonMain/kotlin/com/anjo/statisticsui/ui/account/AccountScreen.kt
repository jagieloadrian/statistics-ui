package com.anjo.statisticsui.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.teamName
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.ScreenTitle
import com.anjo.statisticsui.ui.common.SectionTitle
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.dashboard.humanize
import com.anjo.statisticsui.ui.theme.ACCENTS
import com.anjo.statisticsui.ui.theme.PreviewTheme
import com.anjo.statisticsui.ui.theme.SMALL_MEDIUM_PADDING
import com.anjo.statisticsui.ui.theme.SMALL_PADDING
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Check
import com.composables.icons.materialsymbols.rounded.Logout

private val UNITS = listOf("metric", "imperial")
private val THEMES = listOf("system", "light", "dark")
private const val NO_HOME = "Home screen"
private val FIELD_WIDTH = 420.dp
private val SWATCH_SIZE = 48.dp

@Composable
fun AccountScreen(state: AccountState = rememberAccountState()) {
    LaunchedEffect(Unit) { state.load() }
    DisposableEffect(Unit) { onDispose(state::discardPrefs) }
    GuardUnsaved(state.unsaved)
    val prefs = state.prefs
    val uriHandler = LocalUriHandler.current

    fun save(changed: Prefs) {
        state.prefs = changed
        state.savePrefs()
    }

    Column(
        Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(SMALL_PADDING),
    ) {
        ScreenTitle("Account")
        state.user?.let { user ->
            Detail("Name", user.name)
            Detail("Email", user.email)
            Detail("Role", humanize(user.role))
            Detail("Teams", user.teams.joinToString(transform = ::teamName))
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
            state.adminUrl?.let { url ->
                OutlinedButton(onClick = { uriHandler.openUri(url) }) { Text("Manage people in Authentik") }
            }
            if (state.canSignOut) {
                OutlinedButton(onClick = { state.signOut() }) {
                    Icon(MaterialSymbols.Rounded.Logout, contentDescription = null)
                    Text("Sign out", Modifier.padding(start = SMALL_PADDING))
                }
            }
        }

        SectionTitle("Preferences")
        Picker("Theme", prefs.theme, THEMES, text = ::humanize) { save(prefs.copy(theme = it)) }
        AccentPicker(prefs.accent) { save(prefs.copy(accent = it)) }
        Picker("Units", prefs.units, UNITS, text = ::humanize) { save(prefs.copy(units = it)) }
        Picker(
            "Start screen",
            prefs.homeDashboard ?: NO_HOME,
            listOf(NO_HOME) + state.dashboards,
            Modifier.widthIn(max = FIELD_WIDTH).fillMaxWidth(),
        ) {
            save(prefs.copy(homeDashboard = it.takeUnless { home -> home == NO_HOME }))
        }
        Field(
            "Time zone (optional)",
            prefs.timeZone.orEmpty(),
            Modifier.widthIn(max = FIELD_WIDTH).fillMaxWidth(),
            help = "For example Europe/Warsaw. Leave empty to use this device's time zone.",
            onBlur = state::savePrefs,
        ) {
            state.prefs = prefs.copy(timeZone = it.trim().ifBlank { null })
        }
        if (state.saved) Text("Saved", color = MaterialTheme.colorScheme.onSurfaceVariant)
        ErrorText(state.prefsError)
    }
}

@Composable
private fun Detail(
    label: String,
    value: String?,
) {
    if (value.isNullOrBlank()) return
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun AccentPicker(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Text("Color: ${accentLabel(selected)}", color = MaterialTheme.colorScheme.onSurface)
    FlowRow(
        Modifier.widthIn(max = FIELD_WIDTH).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(SMALL_PADDING),
        verticalArrangement = Arrangement.spacedBy(SMALL_PADDING),
    ) {
        ACCENTS.forEach { (name, seed) ->
            Box(
                Modifier
                    .size(SWATCH_SIZE)
                    .clip(CircleShape)
                    .background(seed)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    .selectable(selected = name == selected, role = Role.RadioButton) { onSelect(name) }
                    .semantics { contentDescription = accentLabel(name) },
                contentAlignment = Alignment.Center,
            ) {
                if (name == selected) {
                    Icon(
                        MaterialSymbols.Rounded.Check,
                        contentDescription = null,
                        tint =
                            if (seed.luminance() >
                                0.4f
                            ) {
                                Color.Black
                            } else {
                                Color.White
                            },
                    )
                }
            }
        }
    }
}

private fun accentLabel(id: String) = id.replace('-', ' ').replaceFirstChar { it.uppercase() }

@Composable
private fun AccentPickerPreview(dark: Boolean) {
    PreviewTheme(dark) {
        Column(Modifier.padding(SMALL_PADDING), verticalArrangement = Arrangement.spacedBy(SMALL_PADDING)) {
            AccentPicker(Prefs().accent) {}
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun AccentPickerLight() = AccentPickerPreview(dark = false)

@Preview(widthDp = 360)
@Composable
private fun AccentPickerDark() = AccentPickerPreview(dark = true)
