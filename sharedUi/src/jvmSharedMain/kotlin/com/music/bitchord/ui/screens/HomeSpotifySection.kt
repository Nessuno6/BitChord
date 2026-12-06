package com.music.bitchord.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.music.bitchord.data.spotify.SpotifyPlaylist
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.ui.oneui.OneUi
import com.music.bitchord.ui.oneui.OneUiCapsuleButton
import com.music.bitchord.ui.oneui.OneUiCardGroup
import com.music.bitchord.ui.oneui.OneUiDimens
import com.music.bitchord.ui.oneui.OneUiGray
import com.music.bitchord.ui.oneui.OneUiShapes
import com.music.bitchord.ui.oneui.OneUiTextButton
import com.music.bitchord.ui.oneui.RecoilKind
import com.music.bitchord.ui.oneui.recoilClickable
import org.jetbrains.compose.resources.painterResource

data class HomeSpotifyState(
    val connected: Boolean,
    val loading: Boolean = false,
    val playlists: List<SpotifyPlaylist> = emptyList(),
    val error: String? = null,
)

/**
 * First-class One UI 9 Spotify card on the main Home page.
 * Uses a flat 26dp One UI surface card with 10dp side margins and recoil on all interactive elements.
 */
@Composable
fun HomeSpotifySection(
    state: HomeSpotifyState,
    onPlaylistClick: (SpotifyPlaylist) -> Unit,
    onSeeAll: () -> Unit,
    onSignIn: () -> Unit,
    onTokenSetup: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = OneUi.colors
    OneUiCardGroup(
        modifier = modifier.padding(horizontal = OneUiDimens.PageMargin, vertical = 8.dp),
    ) {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(Res.drawable.spotify_logo),
                contentDescription = null,
                tint = c.spotifyGreen,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Spotify",
                style = OneUi.type.sectionHeader,
                color = c.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (state.connected) {
                OneUiTextButton(
                    text = "See all",
                    color = c.accent,
                    onClick = onSeeAll,
                )
            }
        }

        if (!state.connected) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
            ) {
                Text(
                    text = "Connect Spotify with official OAuth 2.0 (PKCE) to browse and play your Liked Songs and playlists directly from the home page.",
                    style = OneUi.type.body,
                    color = c.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OneUiCapsuleButton(
                        text = "Connect (OAuth)",
                        containerColor = c.spotifyGreen,
                        contentColor = OneUiGray.G01,
                        onClick = onSignIn,
                    )
                    OneUiCapsuleButton(
                        text = "Web sign-in",
                        containerColor = c.surfaceContainer,
                        contentColor = c.onSurface,
                        onClick = onTokenSetup,
                    )
                }
            }
        } else {
            when {
                state.loading && state.playlists.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = c.spotifyGreen,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                state.error != null && state.playlists.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = state.error,
                            style = OneUi.type.listSecondary,
                            color = c.negative,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OneUiCapsuleButton(
                            text = "Retry",
                            onClick = onRetry,
                        )
                    }
                }
                state.playlists.isEmpty() -> {
                    Text(
                        text = "No Spotify playlists found.",
                        style = OneUi.type.body,
                        color = c.onSurfaceVariant,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    )
                }
                else -> {
                    LazyRow(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.playlists.take(15), key = { it.id }) { playlist ->
                            SpotifyHomePlaylistTile(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyHomePlaylistTile(
    playlist: SpotifyPlaylist,
    onClick: () -> Unit,
) {
    val c = OneUi.colors
    Column(
        modifier = Modifier
            .width(128.dp)
            .clip(OneUiShapes.TileSmall)
            .recoilClickable(
                kind = RecoilKind.Card,
                shape = OneUiShapes.TileSmall,
                onClick = onClick,
            )
            .padding(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(OneUiShapes.TileSmall)
                .background(c.surfaceContainer),
        ) {
            if (!playlist.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = playlist.imageUrl,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(120.dp),
                )
            } else {
                Icon(
                    painter = painterResource(Res.drawable.spotify_logo),
                    contentDescription = null,
                    tint = c.spotifyGreen,
                    modifier = Modifier
                        .size(40.dp)
                        .align(Alignment.Center),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = playlist.name,
            style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
            color = c.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val owner = playlist.owner
        if (!owner.isNullOrBlank()) {
            Text(
                text = owner,
                style = OneUi.type.caption,
                color = c.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
