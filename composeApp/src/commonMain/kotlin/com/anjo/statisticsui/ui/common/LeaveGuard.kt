package com.anjo.statisticsui.ui.common

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.anjo.statisticsui.i18n.strings

class LeaveGuard {
    var unsaved by mutableStateOf(false)
    var pending by mutableStateOf<(() -> Unit)?>(null)
        private set

    fun leave(action: () -> Unit) {
        if (unsaved) pending = action else action()
    }

    fun stay() {
        pending = null
    }

    fun discard() {
        val action = pending
        unsaved = false
        pending = null
        action?.invoke()
    }
}

val LocalLeaveGuard = staticCompositionLocalOf { LeaveGuard() }

@Composable
fun GuardUnsaved(unsaved: Boolean) {
    val guard = LocalLeaveGuard.current
    DisposableEffect(unsaved) {
        guard.unsaved = unsaved
        onDispose { guard.unsaved = false }
    }
}

@Composable
fun LeaveDialog(guard: LeaveGuard) {
    if (guard.pending == null) return
    AlertDialog(
        onDismissRequest = guard::stay,
        title = { Text(strings.discardQuestion) },
        text = { Text(strings.discardHelp) },
        confirmButton = { TextButton(onClick = guard::stay) { Text(strings.keepEditing) } },
        dismissButton = { TextButton(onClick = guard::discard) { Text(strings.discard) } },
    )
}
