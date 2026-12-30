package com.anjo.statisticsui.ui.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.anjo.statisticsui.api.ApiException
import com.anjo.statisticsui.api.PlatformApi
import com.anjo.statisticsui.auth.SignIn
import com.anjo.statisticsui.auth.providerSignIn
import com.anjo.statisticsui.auth.providerSignOut
import com.anjo.statisticsui.auth.resumeProviderSignIn
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.common.attempt
import com.anjo.statisticsui.ui.common.reporting
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

class LoginState(
    private val api: PlatformApi,
    private val signIn: SignIn,
    private val scope: CoroutineScope,
) {
    var hasProvider by mutableStateOf(false)
        private set
    var noAccess by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var providerJob by mutableStateOf<Job?>(null)

    val ready get() = hasProvider || noAccess || error != null
    val waitsForProvider get() = providerJob != null

    suspend fun load(onSignedIn: (User) -> Unit) =
        reporting({ error = it }) {
            hasProvider = api.authConfig().oidc != null
            enter(onSignedIn) { if (hasProvider) resumeProviderSignIn(signIn) else api.me() }
        }

    fun retry(onSignedIn: (User) -> Unit) = scope.launch { load(onSignedIn) }

    fun signIn(onSignedIn: (User) -> Unit) {
        val job = scope.attempt({ error = it }) { enter(onSignedIn) { providerSignIn(signIn) } }
        providerJob = job
        job.invokeOnCompletion { providerJob = null }
    }

    fun cancel() {
        providerJob?.cancel()
    }

    fun signOut() =
        scope.attempt({ error = it }) {
            noAccess = false
            providerSignOut(signIn)
        }

    private suspend fun enter(
        onSignedIn: (User) -> Unit,
        user: suspend () -> User?,
    ) {
        noAccess = false
        try {
            user()?.let(onSignedIn)
        } catch (e: ApiException) {
            noAccess = e.status == HttpStatusCode.Forbidden.value
            throw e
        }
    }
}

@Composable
fun rememberLoginState(
    api: PlatformApi = koinInject(),
    signIn: SignIn = koinInject(),
): LoginState {
    val scope = rememberCoroutineScope()
    return remember { LoginState(api, signIn, scope) }
}
