package com.anjo.statisticsui.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.test.waitUntilAtLeastOneExists
import com.anjo.statisticsui.FakeBackend
import com.anjo.statisticsui.i18n.English
import com.anjo.statisticsui.i18n.Strings
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.ui.common.LeaveDialog
import com.anjo.statisticsui.ui.common.LeaveGuard
import com.anjo.statisticsui.ui.common.LocalLeaveGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.swing.Swing
import kotlinx.coroutines.withContext
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.time.Duration.Companion.minutes

internal const val WAIT_MILLIS = 30_000L

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.show(
    backend: FakeBackend,
    language: Strings = English,
    content: @Composable () -> Unit,
) {
    val koin =
        koinApplication {
            modules(
                module {
                    single { backend.api }
                    single { backend.session }
                    single { backend.signIn }
                },
            )
        }
    val guard = LeaveGuard()
    strings = language
    setContent {
        KoinIsolatedContext(koin) {
            MaterialTheme {
                CompositionLocalProvider(LocalLeaveGuard provides guard) {
                    content()
                    LeaveDialog(guard)
                }
            }
        }
    }
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.awaitText(
    text: String,
    substring: Boolean = false,
) = waitUntilAtLeastOneExists(hasText(text, substring), WAIT_MILLIS)

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.click(text: String) {
    waitUntilAtLeastOneExists(hasText(text) and hasClickAction(), WAIT_MILLIS)
    onNode(hasText(text) and hasClickAction()).reveal().performClick()
}

internal fun SemanticsNodeInteraction.reveal() =
    apply { if (hasAnyAncestor(hasScrollAction()).matches(fetchSemanticsNode())) performScrollTo() }

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.type(
    label: String,
    text: String,
    index: Int = 0,
) = onAllNodes(hasText(label) and hasSetTextAction())[index].performTextReplacement(text)

@OptIn(ExperimentalTestApi::class)
internal suspend fun uiTest(
    size: Size = Size(1024f, 768f),
    block: suspend ComposeUiTest.() -> Unit,
) = withContext(Dispatchers.Swing) { runSkikoComposeUiTest(size, testTimeout = 3.minutes, block = block) }

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.pick(
    label: String,
    option: String,
    index: Int = 0,
) {
    onAllNodes(hasText(label) and hasClickAction())[index].reveal().performClick()
    onNode(hasText(option) and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
}
