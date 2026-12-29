package com.anjo.statisticsui.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.common.ErrorText
import com.anjo.statisticsui.ui.common.screenPadding
import com.anjo.statisticsui.ui.theme.SMALL_MEDIUM_PADDING

@Composable
fun LoginScreen(
    onSignedIn: (User) -> Unit,
    state: LoginState = rememberLoginState(),
) {
    LaunchedEffect(Unit) { state.load(onSignedIn) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.padding(SMALL_MEDIUM_PADDING),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                Modifier.padding(screenPadding()).widthIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(SMALL_MEDIUM_PADDING),
            ) {
                Text(
                    "StatsFlow",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (state.noAccess) "No access" else "Sign in",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                when {
                    state.noAccess -> {
                        Text("Ask an admin to add you to a Statistics group in Authentik.", color = MaterialTheme.colorScheme.onSurface)
                        OutlinedButton(onClick = { state.signOut() }, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
                    }

                    state.waitsForProvider -> {
                        Text("Waiting for the browser…", color = MaterialTheme.colorScheme.onSurface)
                        OutlinedButton(onClick = state::cancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                    }

                    state.hasProvider -> {
                        Button(
                            onClick = { state.signIn(onSignedIn) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Sign in with Authentik") }
                    }

                    state.error != null -> {
                        Button(onClick = { state.retry(onSignedIn) }, modifier = Modifier.fillMaxWidth()) { Text("Try again") }
                    }
                }
                ErrorText(state.error)
            }
        }
    }
}
