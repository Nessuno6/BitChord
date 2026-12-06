package com.music.bitchord.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.spotify.SpotifyOAuth
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Android coordinator for Spotify OAuth 2.0 + PKCE:
 * launches the system browser / Custom Tab, validates the callback state,
 * exchanges the authorization code, and refreshes access tokens automatically.
 */
object SpotifyOAuthManager {
    private val refreshMutex = Mutex()

    @Volatile private var pendingState: String? = null
    @Volatile private var pendingVerifier: String? = null
    @Volatile private var pendingClientId: String? = null

    fun beginAuth(context: Context, clientId: String) {
        val cleanId = clientId.trim()
        require(cleanId.isNotEmpty()) { "Spotify Client ID is required" }
        AppSettings.setSpotifyClientId(cleanId)

        val verifier = SpotifyOAuth.generateCodeVerifier()
        val challenge = SpotifyOAuth.generateCodeChallenge(verifier)
        val state = SpotifyOAuth.generateState()

        pendingVerifier = verifier
        pendingState = state
        pendingClientId = cleanId

        val url = SpotifyOAuth.buildAuthorizeUrl(
            clientId = cleanId,
            state = state,
            codeChallenge = challenge,
        )
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isCallbackUri(uri: Uri?): Boolean =
        uri != null && uri.scheme == "bitchord" && uri.host == "spotify-callback"

    suspend fun handleCallback(uri: Uri): Result<Unit> = runCatching {
        val error = uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            throw IllegalStateException("Spotify sign-in cancelled or denied: $error")
        }
        val code = uri.getQueryParameter("code")?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Missing Spotify authorization code")
        val state = uri.getQueryParameter("state")
        val expectedState = pendingState
        if (expectedState != null && state != expectedState) {
            throw IllegalStateException("Spotify OAuth state mismatch")
        }
        val verifier = pendingVerifier
            ?: throw IllegalStateException("No pending Spotify PKCE session — please try again")
        val clientId = pendingClientId?.takeIf { it.isNotBlank() }
            ?: AppSettings.spotifyClientId.value.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Missing Spotify Client ID")

        val tokens = SpotifyOAuth.exchangeCode(
            clientId = clientId,
            code = code,
            codeVerifier = verifier,
        )
        AppSettings.setSpotifyOAuthTokens(
            accessToken = tokens.accessToken,
            refreshToken = tokens.refreshToken,
            expiresAtMs = tokens.expiresAtMs,
        )
        pendingState = null
        pendingVerifier = null
        pendingClientId = null
    }

    /**
     * Returns a live OAuth bearer token, refreshing it automatically with the
     * stored refresh token when within 60 seconds of expiry.
     */
    suspend fun validAccessToken(): String? {
        val access = AppSettings.spotifyOAuthAccessToken.value
        val refresh = AppSettings.spotifyOAuthRefreshToken.value
        val clientId = AppSettings.spotifyClientId.value
        if (access.isBlank() && refresh.isBlank()) return null

        val now = System.currentTimeMillis()
        if (access.isNotBlank() && now < AppSettings.spotifyOAuthExpiresAtMs.value - 60_000L) {
            return access
        }
        if (refresh.isBlank() || clientId.isBlank()) {
            return access.takeIf { it.isNotBlank() }
        }
        return refreshMutex.withLock {
            val freshAccess = AppSettings.spotifyOAuthAccessToken.value
            if (freshAccess.isNotBlank() && System.currentTimeMillis() < AppSettings.spotifyOAuthExpiresAtMs.value - 60_000L) {
                return@withLock freshAccess
            }
            val refreshed = SpotifyOAuth.refreshAccessToken(clientId, refresh)
            AppSettings.setSpotifyOAuthTokens(
                accessToken = refreshed.accessToken,
                refreshToken = refreshed.refreshToken ?: refresh,
                expiresAtMs = refreshed.expiresAtMs,
            )
            refreshed.accessToken
        }
    }
}
