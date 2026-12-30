package com.anjo.statisticsui.ui.login

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.i18n.strings
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.SPACE_16
import com.anjo.statisticsui.ui.theme.SPACE_4

@Composable
fun LoginScreen(
    onSignedIn: (User) -> Unit,
    state: LoginState = rememberLoginState(),
) {
    LaunchedEffect(Unit) { state.load(onSignedIn) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.padding(SPACE_16),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                Modifier.padding(screenPadding()).widthIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(SPACE_16),
            ) {
                StatsLogo(Modifier.size(LOGO_SIZE))
                Text(
                    "StatsFlow",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (state.ready) {
                    Text(
                        if (state.noAccess) strings.noAccess else strings.signIn,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                when {
                    state.noAccess -> {
                        Text(strings.askAdmin, color = MaterialTheme.colorScheme.onSurface)
                        OutlinedButton(onClick = { state.signOut() }, modifier = Modifier.fillMaxWidth()) { Text(strings.signOut) }
                    }

                    state.waitsForProvider -> {
                        Text(strings.waitingForBrowser, color = MaterialTheme.colorScheme.onSurface)
                        OutlinedButton(onClick = state::cancel, modifier = Modifier.fillMaxWidth()) { Text(strings.cancel) }
                    }

                    state.hasProvider -> {
                        Button(
                            onClick = { state.signIn(onSignedIn) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(strings.signInWithAuthentik) }
                    }

                    state.error != null -> {
                        Button(onClick = { state.retry(onSignedIn) }, modifier = Modifier.fillMaxWidth()) { Text(strings.tryAgain) }
                    }
                }
                ErrorText(state.error)
            }
        }
    }
}

private val LOGO_SIZE = 72.dp
private val LOGO_BARS = listOf(Color(0xFF4DD0E1) to 0.4f, Color(0xFF29B6F6) to 0.7f, Color(0xFFAB47BC) to 1f)

@Composable
private fun StatsLogo(modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        val barWidth = size.width / 5
        LOGO_BARS.forEachIndexed { index, (color, share) ->
            val barHeight = size.height * share
            drawRoundRect(
                color = color,
                topLeft = Offset(barWidth * (0.5f + index * 1.5f), size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(SPACE_4.toPx()),
            )
        }
        drawLine(
            color = lineColor,
            start = Offset(0f, size.height * 0.8f),
            end = Offset(size.width, size.height * 0.2f),
            strokeWidth = SPACE_4.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
