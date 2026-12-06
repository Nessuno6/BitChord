package com.music.bitchord.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.auth.SpotifyOAuthManager
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.spotify.SpotifyOAuth
import com.music.bitchord.sharedui.resources.Res
import com.music.bitchord.sharedui.resources.spotify_logo
import com.music.bitchord.ui.oneui.OneUi
import com.music.bitchord.ui.oneui.OneUiCapsuleButton
import com.music.bitchord.ui.oneui.OneUiGray
import com.music.bitchord.ui.oneui.OneUiShapes
import com.music.bitchord.ui.oneui.OneUiTextButton
import org.jetbrains.compose.resources.painterResource

/**
 * Samsung One UI 9 26dp dialog for official Spotify OAuth 2.0 + PKCE sign-in.
 */
@Composable
fun SpotifyOAuthSetupDialog(
    onDismiss: () -> Unit,
) {
    val c = OneUi.colors
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val savedClientId by AppSettings.spotifyClientId.collectAsStateWithLifecycle()
    val oauthAccessToken by AppSettings.spotifyOAuthAccessToken.collectAsStateWithLifecycle()
    var clientId by remember(savedClientId) { mutableStateOf(savedClientId) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(OneUiShapes.Card)
                .background(c.surface)
                .padding(22.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(Res.drawable.spotify_logo),
                    contentDescription = null,
                    tint = c.spotifyGreen,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Spotify OAuth 2.0 (PKCE)",
                    style = OneUi.type.sectionHeader,
                    color = c.onSurface,
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Uses Spotify's official Web API with automatic refresh tokens — no sp_dc cookie needed.",
                style = OneUi.type.listSecondary,
                color = c.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))

            // Step 1: Redirect URI helper
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OneUiShapes.TileSmall)
                    .background(c.surfaceContainer)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Redirect URI (add in Spotify Dashboard)",
                            style = OneUi.type.caption,
                            color = c.onSurfaceVariant,
                        )
                        Text(
                            text = SpotifyOAuth.REDIRECT_URI,
                            style = OneUi.type.body.copy(fontWeight = FontWeight.SemiBold),
                            color = c.onSurface,
                        )
                    }
                    OneUiTextButton(
                        text = "Copy",
                        onClick = {
                            clipboard.setText(AnnotatedString(SpotifyOAuth.REDIRECT_URI))
                            Toast.makeText(context, "Copied redirect URI", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            OneUiTextButton(
                text = "Open Spotify Developer Dashboard",
                onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://developer.spotify.com/dashboard")),
                        )
                    }
                },
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = clientId,
                onValueChange = { clientId = it },
                label = { Text("Spotify Client ID") },
                singleLine = true,
                shape = OneUiShapes.TileSmall,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = c.spotifyGreen,
                    unfocusedBorderColor = c.divider,
                    focusedLabelColor = c.spotifyGreen,
                    unfocusedLabelColor = c.onSurfaceVariant,
                    focusedTextColor = c.onSurface,
                    unfocusedTextColor = c.onSurface,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (oauthAccessToken.isNotBlank()) {
                    OneUiCapsuleButton(
                        text = "Disconnect",
                        containerColor = c.surfaceContainer,
                        contentColor = c.negative,
                        onClick = {
                            AppSettings.clearSpotifyOAuth()
                            Toast.makeText(context, "Disconnected Spotify OAuth", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                    )
                } else {
                    OneUiTextButton(text = "Cancel", color = c.onSurfaceVariant, onClick = onDismiss)
                }
                OneUiCapsuleButton(
                    text = if (oauthAccessToken.isNotBlank()) "Reconnect" else "Connect",
                    containerColor = c.spotifyGreen,
                    contentColor = OneUiGray.G01,
                    enabled = clientId.trim().isNotEmpty(),
                    onClick = {
                        runCatching {
                            SpotifyOAuthManager.beginAuth(context, clientId)
                            onDismiss()
                        }.onFailure { err ->
                            Toast.makeText(context, err.message ?: "Could not start Spotify OAuth", Toast.LENGTH_LONG).show()
                        }
                    },
                )
            }
        }
    }
}
