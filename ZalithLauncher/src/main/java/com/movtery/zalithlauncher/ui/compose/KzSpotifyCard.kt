package com.movtery.zalithlauncher.ui.compose

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object KzSpotifyCard {
    data class PlayerState(
        val title: String = "Spotify chưa phát nhạc",
        val artist: String = "Mở Spotify để chọn bài hát",
        val artwork: Bitmap? = null,
        val hasAccess: Boolean = false,
        val isPlaying: Boolean = false
    )

    private val state = mutableStateOf(PlayerState())

    @JvmStatic
    fun install(
        view: ComposeView,
        onConnect: Runnable,
        onPrevious: Runnable,
        onToggle: Runnable,
        onNext: Runnable
    ) {
        view.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        view.setContent {
            MaterialTheme {
                SpotifyCardContent(
                    player = state.value,
                    onConnect = { onConnect.run() },
                    onPrevious = { onPrevious.run() },
                    onToggle = { onToggle.run() },
                    onNext = { onNext.run() }
                )
            }
        }
    }

    @JvmStatic
    fun update(
        title: String?,
        artist: String?,
        artwork: Bitmap?,
        hasAccess: Boolean,
        isPlaying: Boolean
    ) {
        state.value = PlayerState(
            title = title?.takeIf { it.isNotBlank() } ?: "Spotify chưa phát nhạc",
            artist = artist?.takeIf { it.isNotBlank() } ?: "Mở Spotify để chọn bài hát",
            artwork = artwork,
            hasAccess = hasAccess,
            isPlaying = isPlaying
        )
    }
}

@androidx.compose.runtime.Composable
private fun SpotifyCardContent(
    player: KzSpotifyCard.PlayerState,
    onConnect: () -> Unit,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 5.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0x771D1830)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(listOf(Color(0x665F4D80), Color(0x221B1729), Color(0x443D3157))),
                    RoundedCornerShape(18.dp)
                )
                .border(1.dp, Color(0x77FFFFFF), RoundedCornerShape(18.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "KZ MUSIC • SPOTIFY",
                    color = Color(0xFFD7BFFF),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = if (player.hasAccess) "CONNECTED" else "NOT CONNECTED",
                    color = if (player.hasAccess) Color(0xFF9DE6B1) else Color(0xFFB9A9D2),
                    fontSize = 7.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF49316B), Color(0xFF211A30))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (player.artwork != null) {
                        Image(
                            bitmap = player.artwork.asImageBitmap(),
                            contentDescription = "Spotify album artwork",
                            modifier = Modifier.matchParentSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text("♫", color = Color(0xFFE4D4FF), fontSize = 17.sp)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = player.title,
                        color = Color(0xFFF3EDFF),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = player.artist,
                        color = Color(0xFFB9A9D2),
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        PlayerControl("◀|", onPrevious)
                        PlayerControl(if (player.isPlaying) "Ⅱ" else "▶", onToggle, emphasized = true)
                        PlayerControl("|▶", onNext)
                        Text(
                            text = if (player.hasAccess) "Spotify" else "Cấp quyền",
                            color = Color(0xFFD7BFFF),
                            fontSize = 8.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onConnect)
                                .padding(horizontal = 5.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun PlayerControl(
    label: String,
    onClick: () -> Unit,
    emphasized: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (emphasized) Color(0xFF7650A8) else Color(0x332A2437))
            .border(1.dp, Color(0x334A3D5E), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFFF3EDFF),
            fontSize = 8.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
