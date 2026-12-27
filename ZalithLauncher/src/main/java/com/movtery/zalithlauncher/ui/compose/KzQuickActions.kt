package com.movtery.zalithlauncher.ui.compose

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.onSizeChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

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

private data class QuickActionItem(
    val id: String,
    val glyph: String,
    val label: String,
    val onClick: () -> Unit,
    val onLongClick: (() -> Unit)? = null
)

@Composable
private fun QuickActionsContent(
    onAbout: () -> Unit,
    onControls: () -> Unit,
    onFiles: () -> Unit,
    onInstall: () -> Unit,
    onInstallLong: () -> Unit,
    onLogs: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("kz_home_layout", Context.MODE_PRIVATE)
    }
    val defaults = remember(onAbout, onControls, onFiles, onInstall, onInstallLong, onLogs) {
        listOf(
            QuickActionItem("about", "✦", "About", onAbout),
            QuickActionItem("controls", "⌁", "Controls", onControls),
            QuickActionItem("files", "▤", "Files", onFiles),
            QuickActionItem("install", "＋", "Install", onInstall, onInstallLong),
            QuickActionItem("logs", "↗", "Logs", onLogs)
        )
    }
    val actions = remember {
        val order = preferences.getString("quick_action_order", null)
            ?.split(",")
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val byId = defaults.associateBy { it.id }
        mutableStateListOf<QuickActionItem>().apply {
            addAll(order.mapNotNull(byId::get))
            defaults.filterNot { item -> order.contains(item.id) }.forEach(::add)
        }
    }
    var itemWidthPx by remember { mutableIntStateOf(1) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDistance by remember { mutableStateOf(0f) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        actions.forEach { item ->
            QuickAction(
                item = item,
                modifier = Modifier
                    .weight(1f)
                    .onSizeChanged { itemWidthPx = it.width }
                    .pointerInput(item.id, itemWidthPx) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggedId = item.id
                                dragDistance = 0f
                            },
                            onDragEnd = {
                                draggedId = null
                                dragDistance = 0f
                                preferences.edit()
                                    .putString("quick_action_order", actions.joinToString(",") { it.id })
                                    .apply()
                            },
                            onDragCancel = {
                                draggedId = null
                                dragDistance = 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                if (draggedId == item.id && itemWidthPx > 0) {
                                    dragDistance += amount.x
                                    val steps = (dragDistance / itemWidthPx).toInt()
                                    if (steps != 0) {
                                        val from = actions.indexOfFirst { it.id == item.id }
                                        val to = (from + steps).coerceIn(0, actions.lastIndex)
                                        if (from >= 0 && to != from) {
                                            val moving = actions.removeAt(from)
                                            actions.add(to, moving)
                                            dragDistance -= steps * itemWidthPx
                                        }
                                    }
                                }
                            }
                        )
                    },
                isDragging = draggedId == item.id
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAction(
    item: QuickActionItem,
    modifier: Modifier = Modifier,
    isDragging: Boolean
) {
    Column(
        modifier = modifier
            .background(
                if (isDragging) Color(0x664B3470) else Color(0x331B1728),
                RoundedCornerShape(11.dp)
            )
            .border(
                1.dp,
                if (isDragging) Color(0xFFB58CFF) else Color(0x33C7A8FF),
                RoundedCornerShape(11.dp)
            )
            .combinedClickable(
                onClick = item.onClick,
                onLongClick = item.onLongClick
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = item.glyph,
            color = Color(0xFFD7BFFF),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = item.label,
            color = Color(0xFFEAE3F6),
            fontSize = 8.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
