package com.anjo.statisticsui.model

import com.anjo.statisticsui.i18n.SYSTEM_LANGUAGE
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val ADMIN = "admin"
const val EDITOR = "editor"
const val VIEWER = "viewer"
const val TEAM_PREFIX = "statistics-team-"

@Serializable
data class Prefs(
    val timeZone: String? = null,
    val units: String = "metric",
    val theme: String = "system",
    val accent: String = "teal",
    val language: String = SYSTEM_LANGUAGE,
    val homeDashboard: String? = null,
    val favourites: List<String> = emptyList(),
)

@Serializable
data class User(
    val sub: String,
    val email: String? = null,
    val name: String = sub,
    val role: String,
    val teams: List<String> = emptyList(),
    val prefs: Prefs = Prefs(),
)

@Serializable
data class AuthConfig(
    val oidc: OidcInfo? = null,
    val pubsub: PubSubInfo? = null,
)

@Serializable
data class PubSubInfo(
    val broker: String,
    val address: String,
)

@Serializable
data class OidcInfo(
    val issuer: String,
    val clientId: String,
    val scope: String,
)

@Serializable
data class OidcProvider(
    val issuer: String,
    @SerialName("authorization_endpoint") val authorizationEndpoint: String,
    @SerialName("token_endpoint") val tokenEndpoint: String,
    @SerialName("end_session_endpoint") val endSessionEndpoint: String? = null,
)

@Serializable
data class TokenAnswer(
    @SerialName("access_token") val accessToken: String,
    @SerialName("id_token") val idToken: String? = null,
)

fun teamName(group: String) = group.removePrefix(TEAM_PREFIX)
