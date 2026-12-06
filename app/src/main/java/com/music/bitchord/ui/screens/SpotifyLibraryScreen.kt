package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.R
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.spotify.SpotifyLibrary
import com.music.bitchord.data.spotify.SpotifyPlaylist
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.ui.oneui.OneUi
import com.music.bitchord.ui.oneui.OneUiCapsuleButton
import com.music.bitchord.ui.oneui.OneUiCardGroup
import com.music.bitchord.ui.oneui.OneUiDimens
import com.music.bitchord.ui.oneui.OneUiGray
import com.music.bitchord.ui.oneui.OneUiSectionLabel
import com.music.bitchord.ui.oneui.OneUiShapes
import com.music.bitchord.ui.oneui.RecoilKind
import com.music.bitchord.ui.oneui.recoilClickable
import org.jetbrains.compose.resources.painterResource

/**
 * The signed-in Spotify account's playlists, styled in Samsung One UI 9:
 * hero header, flat 26dp grouped surface cards, 10dp side margins, inset dividers, and recoil.
 */
@Composable
fun SpotifyLibraryScreen(
    onOpenPlaylist: (SpotifyPlaylist) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenTokenSetup: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    val cookie by AppSettings.spotifySpdcToken.collectAsStateWithLifecycle()
    val oauthToken by AppSettings.spotifyOAuthAccessToken.collectAsStateWithLifecycle()
    val connected = oauthToken.isNotBlank() || cookie.isNotBlank()
    var playlists by remember { mutableStateOf<List<SpotifyPlaylist>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(oauthToken, cookie) {
        if (!connected) {
            playlists = emptyList()
            error = null
            return@LaunchedEffect
        }
        loading = true
        error = null
        runCatching { SpotifyLibrary.playlists() }
            .onSuccess { playlists = it }
            .onFailure { error = it.message }
        loading = false
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(c.background),
        contentPadding = contentPadding,
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.spotify_logo),
                        contentDescription = null,
                        tint = c.spotifyGreen,
                        modifier = Modifier.size(34.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.spotify),
                        style = OneUi.type.hero,
                        color = c.onSurface,
                    )
                }
                if (connected && playlists.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${playlists.size} playlists",
                        style = OneUi.type.heroSubtitle,
                        color = c.onSurfaceVariant,
                    )
                }
            }
        }

        if (!connected) {
            item {
                OneUiCardGroup(
                    modifier = Modifier.padding(horizontal = OneUiDimens.PageMargin),
                ) {
                    Column(Modifier.padding(20.dp)) {
                        Text(
                            text = "Connect Spotify with official OAuth 2.0 (PKCE) to browse and play your Liked Songs and playlists.",
                            style = OneUi.type.body,
                            color = c.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OneUiCapsuleButton(
                                text = "Connect (OAuth)",
                                containerColor = c.spotifyGreen,
                                contentColor = OneUiGray.G01,
                                onClick = onOpenLogin,
                            )
                            OneUiCapsuleButton(
                                text = "Web sign-in",
                                onClick = onOpenTokenSetup,
                            )
                        }
                    }
                }
            }
        } else {
            if (loading) {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.spotifyGreen)
                    }
                }
            }
            error?.let { message ->
                item {
                    OneUiCardGroup(
                        modifier = Modifier.padding(horizontal = OneUiDimens.PageMargin, vertical = 8.dp),
                    ) {
                        Text(
                            text = message,
                            style = OneUi.type.body,
                            color = c.negative,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                }
            }
            if (playlists.isNotEmpty()) {
                item {
                    OneUiSectionLabel(
                        text = "Your Library",
                        modifier = Modifier.padding(horizontal = OneUiDimens.PageMargin),
                    )
                }
                item {
                    OneUiCardGroup(
                        modifier = Modifier.padding(horizontal = OneUiDimens.PageMargin),
                    ) {
                        playlists.forEachIndexed { index, item ->
                            SpotifyLibraryRow(
                                title = item.name,
                                subtitle = item.owner.orEmpty(),
                                imageUrl = item.imageUrl,
                                showDivider = index < playlists.lastIndex,
                                onClick = { onOpenPlaylist(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLibraryRow(
    title: String,
    subtitle: String,
    imageUrl: String?,
    showDivider: Boolean,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = OneUiDimens.ListRowDouble)
                .recoilClickable(
                    kind = RecoilKind.List,
                    shape = RectangleShape,
                    onClick = onClick,
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(OneUiShapes.Thumb)
                    .background(c.surfaceContainer),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = OneUi.type.listPrimary,
                    color = c.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = OneUi.type.listSecondary,
                        color = c.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 82.dp, end = 16.dp),
                thickness = 0.5.dp,
                color = c.divider,
            )
        }
    }
}
