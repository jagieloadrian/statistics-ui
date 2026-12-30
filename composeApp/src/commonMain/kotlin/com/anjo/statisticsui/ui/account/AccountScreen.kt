package com.anjo.statisticsui.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.anjo.statisticsui.i18n.LANGUAGES
import com.anjo.statisticsui.i18n.languageName
import com.anjo.statisticsui.i18n.optionName
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.model.teamName
import com.anjo.statisticsui.ui.common.Detail
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.Field
import com.anjo.statisticsui.ui.common.GuardUnsaved
import com.anjo.statisticsui.ui.common.Picker
import com.anjo.statisticsui.ui.common.ScreenHeader
import com.anjo.statisticsui.ui.common.SectionCard
import com.anjo.statisticsui.ui.common.TOUCH_SIZE
import com.anjo.statisticsui.ui.common.TwoPanes
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.ACCENTS
import com.anjo.statisticsui.ui.theme.PreviewTheme
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_8
import com.composables.icons.materialsymbols.MaterialSymbols
import com.composables.icons.materialsymbols.rounded.Check
import com.composables.icons.materialsymbols.rounded.Database
import com.composables.icons.materialsymbols.rounded.Logout
import com.composables.icons.materialsymbols.rounded.Palette
import com.composables.icons.materialsymbols.rounded.Person

private val UNITS = listOf("metric", "imperial")
private val THEMES = listOf("system", "light", "dark")
private const val NO_HOME = ""
private const val LIGHT_SWATCH = 0.4f
private val SWATCH_SIZE = 32.dp

@Composable
fun AccountScreen(state: AccountState = rememberAccountState()) {
    LaunchedEffect(Unit) { state.load() }
    DisposableEffect(Unit) { onDispose(state::discardPrefs) }
    GuardUnsaved(state.unsaved)
    val prefs = state.prefs

    fun save(changed: Prefs) {
        state.prefs = changed
        state.savePrefs()
    }

    Column(Modifier.fillMaxSize().padding(screenPadding()).verticalScroll(rememberScrollState())) {
        ScreenHeader(strings.account) {
            if (state.saved) Text(strings.saved, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        ErrorText(state.prefsError)
        TwoPanes(
            start = {
                state.user?.let { ProfileCard(state, it) }
            },
            end = {
                SectionCard(strings.appearance, MaterialSymbols.Rounded.Palette) {
                    Picker(strings.language, prefs.language, LANGUAGES, text = ::languageName) { save(prefs.copy(language = it)) }
                    Picker(strings.theme, prefs.theme, THEMES, text = ::optionName) { save(prefs.copy(theme = it)) }
                    AccentPicker(prefs.accent) { save(prefs.copy(accent = it)) }
                }
                SectionCard(strings.data, MaterialSymbols.Rounded.Database) {
                    Picker(strings.units, prefs.units, UNITS, text = ::optionName) { save(prefs.copy(units = it)) }
                    Picker(
                        strings.startScreen,
                        prefs.homeDashboard ?: NO_HOME,
                        listOf(NO_HOME) + state.dashboards,
                        text = { it.ifBlank { strings.homeScreen } },
                    ) {
                        save(prefs.copy(homeDashboard = it.takeUnless { home -> home == NO_HOME }))
                    }
                    Field(
                        strings.optional(strings.timeZone),
                        prefs.timeZone.orEmpty(),
                        help = strings.timeZoneHelp,
                        onBlur = state::savePrefs,
                    ) {
                        state.prefs = prefs.copy(timeZone = it.trim().ifBlank { null })
                    }
                }
            },
        )
    }
}

@Composable
private fun ProfileCard(
    state: AccountState,
    user: User,
) {
    val uriHandler = LocalUriHandler.current
    SectionCard(strings.profile, MaterialSymbols.Rounded.Person) {
        Detail(strings.name, user.name)
        Detail(strings.email, user.email)
        Detail(strings.role, optionName(user.role))
        Detail(strings.teams, user.teams.joinToString(transform = ::teamName))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(SPACE_8)) {
            state.adminUrl?.let { url ->
                OutlinedButton(onClick = { uriHandler.openUri(url) }) { Text(strings.managePeople) }
            }
            if (state.canSignOut) {
                OutlinedButton(onClick = { state.signOut() }) {
                    Icon(MaterialSymbols.Rounded.Logout, contentDescription = null)
                    Text(strings.signOut, Modifier.padding(start = SPACE_8))
                }
            }
        }
    }
}

@Composable
private fun AccentPicker(
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
        Text(strings.colorIs(optionName(selected)))
        FlowRow(Modifier.selectableGroup()) {
            ACCENTS.forEach { (name, seed) ->
                Box(
                    Modifier
                        .size(TOUCH_SIZE)
                        .clip(CircleShape)
                        .selectable(selected = name == selected, role = Role.RadioButton) { onSelect(name) }
                        .semantics { contentDescription = optionName(name) },
                    contentAlignment = Alignment.Center,
                ) {
                    Swatch(seed, checked = name == selected)
                }
            }
        }
    }
}

@Composable
private fun Swatch(
    color: Color,
    checked: Boolean,
) {
    Box(
        Modifier
            .size(SWATCH_SIZE)
            .background(color, CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Icon(
                MaterialSymbols.Rounded.Check,
                contentDescription = null,
                tint = if (color.luminance() > LIGHT_SWATCH) Color.Black else Color.White,
            )
        }
    }
}

@Composable
private fun AccentPickerPreview(dark: Boolean) {
    PreviewTheme(dark) {
        Column(Modifier.padding(SPACE_8), verticalArrangement = Arrangement.spacedBy(SPACE_8)) {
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
