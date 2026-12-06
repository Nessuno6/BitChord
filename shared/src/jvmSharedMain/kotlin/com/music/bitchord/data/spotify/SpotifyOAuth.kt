package com.music.bitchord.data.spotify

import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.FormBody
import okhttp3.Request
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class SpotifyOAuthTokens(
    val accessToken: String,
    val refreshToken: String?,
    val expiresAtMs: Long,
)

/**
 * Official Spotify OAuth 2.0 + PKCE client and Spotify Web API (`/v1/me/...`)
 * reader — replaces the fragile `sp_dc` cookie + internal GraphQL path.
 */
object SpotifyOAuth {
    const val REDIRECT_URI = "bitchord://spotify-callback"
    const val SCOPES = "playlist-read-private playlist-read-collaborative user-library-read"

    private const val AUTHORIZE_URL = "https://accounts.spotify.com/authorize"
    private const val TOKEN_URL = "https://accounts.spotify.com/api/token"
    private const val API_BASE = "https://api.spotify.com/v1"
    private const val LIKED_COVER = "https://misc.scdn.co/liked-songs/liked-songs-640.png"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val rng = SecureRandom()

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        rng.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun generateCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }

    fun generateState(): String {
        val bytes = ByteArray(24)
        rng.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun buildAuthorizeUrl(
        clientId: String,
        state: String,
        codeChallenge: String,
    ): String {
        fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
        return buildString {
            append(AUTHORIZE_URL)
            append("?response_type=code")
            append("&client_id=").append(enc(clientId.trim()))
            append("&scope=").append(enc(SCOPES))
            append("&redirect_uri=").append(enc(REDIRECT_URI))
            append("&state=").append(enc(state))
            append("&code_challenge_method=S256")
            append("&code_challenge=").append(enc(codeChallenge))
        }
    }

    suspend fun exchangeCode(
        clientId: String,
        code: String,
        codeVerifier: String,
    ): SpotifyOAuthTokens = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("grant_type", "authorization_code")
            .add("code", code)
            .add("redirect_uri", REDIRECT_URI)
            .add("client_id", clientId.trim())
            .add("code_verifier", codeVerifier)
            .build()
        postToken(body)
    }

    suspend fun refreshAccessToken(
        clientId: String,
        refreshToken: String,
    ): SpotifyOAuthTokens = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("grant_type", "refresh_token")
            .add("refresh_token", refreshToken)
            .add("client_id", clientId.trim())
            .build()
        postToken(body)
    }

    private fun postToken(body: FormBody): SpotifyOAuthTokens {
        val req = Request.Builder()
            .url(TOKEN_URL)
            .post(body)
            .header("Accept", "application/json")
            .build()
        val raw = Http.client.newCall(req).execute().use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                val err = runCatching {
                    val obj = json.parseToJsonElement(text).jsonObject
                    obj["error_description"]?.jsonPrimitive?.contentOrNull
                        ?: obj["error"]?.jsonPrimitive?.contentOrNull
                }.getOrNull()
                throw IllegalStateException("Spotify OAuth failed (${resp.code})${err?.let { ": $it" }.orEmpty()}")
            }
            text
        }
        val obj = json.parseToJsonElement(raw).jsonObject
        val access = obj["access_token"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Spotify OAuth returned no access token")
        val refresh = obj["refresh_token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        val expiresInSec = obj["expires_in"]?.jsonPrimitive?.intOrNull ?: 3600
        return SpotifyOAuthTokens(
            accessToken = access,
            refreshToken = refresh,
            expiresAtMs = System.currentTimeMillis() + expiresInSec * 1000L,
        )
    }

    /** Official Spotify Web API: `GET /v1/me/playlists` (paginated) with Liked Songs first. */
    suspend fun playlists(accessToken: String): List<SpotifyPlaylist> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<SpotifyPlaylist>()
        var nextUrl: String? = "$API_BASE/me/playlists?limit=50"
        while (nextUrl != null) {
            val obj = getJson(nextUrl, accessToken)
            val items = obj["items"]?.jsonArray.orEmpty()
            for (el in items) {
                val item = el as? JsonObject ?: continue
                val id = item["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                val name = item["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                val owner = item["owner"]?.jsonObject?.get("display_name")?.jsonPrimitive?.contentOrNull
                    ?.takeIf { it.isNotBlank() }
                val imageUrl = item["images"]?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("url")?.jsonPrimitive?.contentOrNull
                collected += SpotifyPlaylist(
                    id = id,
                    name = name,
                    owner = owner,
                    imageUrl = imageUrl,
                )
            }
            nextUrl = obj["next"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        }
        listOf(
            SpotifyPlaylist(
                id = SpotifyLibrary.LIKED_ID,
                name = "Liked Songs",
                owner = null,
                imageUrl = LIKED_COVER,
            ),
        ) + collected
    }

    /** Official Spotify Web API: `GET /v1/me/tracks` or `GET /v1/playlists/{id}/tracks`. */
    suspend fun tracks(
        accessToken: String,
        playlistId: String,
        onPage: (List<SpotifyTrack>) -> Unit = {},
    ): List<SpotifyTrack> = withContext(Dispatchers.IO) {
        val collected = mutableListOf<SpotifyTrack>()
        var nextUrl: String? = if (playlistId == SpotifyLibrary.LIKED_ID) {
            "$API_BASE/me/tracks?limit=50"
        } else {
            "$API_BASE/playlists/$playlistId/tracks?limit=100"
        }
        while (nextUrl != null) {
            val obj = getJson(nextUrl, accessToken)
            val items = obj["items"]?.jsonArray.orEmpty()
            for (el in items) {
                val trackObj = (el as? JsonObject)?.get("track") as? JsonObject ?: continue
                val id = trackObj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                val title = trackObj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: continue
                val artists = trackObj["artists"]?.jsonArray.orEmpty()
                    .mapNotNull { (it as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull }
                    .filter { it.isNotBlank() }
                    .joinToString(", ")
                val albumObj = trackObj["album"] as? JsonObject
                val album = albumObj?.get("name")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val imageUrl = albumObj?.get("images")?.jsonArray?.firstOrNull()?.jsonObject
                    ?.get("url")?.jsonPrimitive?.contentOrNull
                val durationMs = trackObj["duration_ms"]?.jsonPrimitive?.intOrNull ?: 0
                collected += SpotifyTrack(
                    id = id,
                    title = title,
                    artist = artists,
                    album = album,
                    durationMs = durationMs,
                    imageUrl = imageUrl,
                )
            }
            onPage(collected.toList())
            nextUrl = obj["next"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
        }
        collected
    }

    /** Official Spotify Web API: `GET /v1/playlists/{id}/images`. */
    suspend fun cover(accessToken: String, playlistId: String): String? = withContext(Dispatchers.IO) {
        if (playlistId == SpotifyLibrary.LIKED_ID) return@withContext LIKED_COVER
        val req = Request.Builder()
            .url("$API_BASE/playlists/$playlistId/images")
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .build()
        Http.client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@withContext null
            val arr = runCatching { json.parseToJsonElement(resp.body.string()).jsonArray }.getOrNull()
                ?: return@withContext null
            arr.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
        }
    }

    private fun getJson(url: String, accessToken: String): JsonObject {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .header("Accept", "application/json")
            .build()
        val raw = Http.client.newCall(req).execute().use { resp ->
            val text = resp.body.string()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Spotify API error (${resp.code})")
            }
            text
        }
        return json.parseToJsonElement(raw).jsonObject
    }
}
