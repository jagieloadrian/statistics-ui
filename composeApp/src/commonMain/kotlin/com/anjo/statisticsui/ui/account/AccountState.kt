package com.anjo.statisticsui.ui.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.anjo.statisticsui.api.PlatformApi
import com.anjo.statisticsui.auth.Session
import com.anjo.statisticsui.auth.SignIn
import com.anjo.statisticsui.auth.providerSignOut
import com.anjo.statisticsui.model.Kind
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import com.anjo.statisticsui.ui.common.attempt
import com.anjo.statisticsui.ui.common.reporting
import io.ktor.http.Url
import io.ktor.http.protocolWithAuthority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private const val ADMIN_PATH = "/if/admin/"

class AccountState(
    private val api: PlatformApi,
    private val session: Session,
    private val signIn: SignIn,
    private val scope: CoroutineScope,
) {
    var prefs: Prefs
        get() = session.draftPrefs ?: session.user?.prefs ?: Prefs()
        set(value) {
            session.draftPrefs = value
        }
    var dashboards by mutableStateOf(emptyList<String>())
        private set
    var prefsInfo by mutableStateOf<String?>(null)
        private set
    var prefsError by mutableStateOf<String?>(null)
        private set
    var adminUrl by mutableStateOf<String?>(null)
        private set

    val user: User? get() = session.user
    val canSignOut get() = session.token != null

    suspend fun load() =
        reporting({ prefsError = it }) {
            if (session.user == null) api.me()
            dashboards = api.list(Kind.DASHBOARDS).map { it.id }
            adminUrl =
                api
                    .authConfig()
                    .oidc
                    ?.takeIf { session.isAdmin }
                    ?.let { Url(it.issuer).protocolWithAuthority + ADMIN_PATH }
        }

    fun signOut() = scope.launch { providerSignOut(signIn) }

    fun savePrefs() {
        prefsInfo = null
        scope.attempt({ prefsError = it }) {
            api.putPrefs(prefs)
            session.draftPrefs = null
            prefsInfo = "Preferences saved"
        }
    }

    fun discardPrefs() {
        session.draftPrefs = null
    }
}

@Composable
fun rememberAccountState(
    api: PlatformApi = koinInject(),
    session: Session = koinInject(),
    signIn: SignIn = koinInject(),
): AccountState {
    val scope = rememberCoroutineScope()
    return remember { AccountState(api, session, signIn, scope) }
}
