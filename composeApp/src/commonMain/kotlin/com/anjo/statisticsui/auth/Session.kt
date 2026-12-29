package com.anjo.statisticsui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.anjo.statisticsui.model.ADMIN
import com.anjo.statisticsui.model.EDITOR
import com.anjo.statisticsui.model.Prefs
import com.anjo.statisticsui.model.User
import org.koin.core.annotation.Singleton

@Singleton
class Session {
    var token by mutableStateOf<String?>(null)
        private set
    var idToken: String? = null
        private set
    var user by mutableStateOf<User?>(null)

    var draftPrefs by mutableStateOf<Prefs?>(null)

    val isAdmin get() = user?.role == ADMIN
    val canEdit get() = user?.role in setOf(ADMIN, EDITOR)

    fun signIn(
        token: String,
        user: User? = null,
        idToken: String? = null,
    ) {
        this.token = token
        this.idToken = idToken
        this.user = user
    }

    fun signOut() {
        token = null
        idToken = null
        user = null
        draftPrefs = null
    }
}
