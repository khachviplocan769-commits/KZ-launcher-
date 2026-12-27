package com.movtery.zalithlauncher.ui.compose

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object KzQuickActions {
    @JvmStatic
    fun install(
        view: ComposeView,
        onAbout: Runnable,
        onControls: Runnable,
        onFiles: Runnable,
        onInstall: Runnable,
        onInstallLong: Runnable,
        onLogs: Runnable
    ) {
        view.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        view.setContent {
            MaterialTheme {
                QuickActionsContent(
                    onAbout = { onAbout.run() },
                    onControls = { onControls.run() },
                    onFiles = { onFiles.run() },
                    onInstall = { onInstall.run() },
                    onInstallLong = { onInstallLong.run() },
                    onLogs = { onLogs.run() }
                )
            }
        }
    }
}

@Composable
private fun QuickActionsContent(
    onAbout: () -> Unit,
    onControls: () -> Unit,
    onFiles: () -> Unit,
    onInstall: () -> Unit,
    onInstallLong: () -> Unit,
    onLogs: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        QuickAction("✦", "About", onAbout, Modifier.weight(1f))
        QuickAction("⌁", "Controls", onControls, Modifier.weight(1f))
        QuickAction("▤", "Files", onFiles, Modifier.weight(1f))
        QuickAction("＋", "Install", onInstall, Modifier.weight(1f), onInstallLong)
        QuickAction("↗", "Logs", onLogs, Modifier.weight(1f))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAction(
    glyph: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .background(Color(0x331B1728), RoundedCornerShape(12.dp))
            .border(1.dp, Color(0x33C7A8FF), RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 3.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = glyph,
            color = Color(0xFFD7BFFF),
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = label,
            color = Color(0xFFEAE3F6),
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
