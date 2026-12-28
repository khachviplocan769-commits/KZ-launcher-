package com.movtery.zalithlauncher.ui.compose

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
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
        onLogs: Runnable,
        onRecorder: Runnable
    ) {
        view.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        view.setContent {
            MaterialTheme {
                QuickActionsContent(
                    onAbout = { onAbout.run() },
                    onControls = { onControls.run() },
                    onFiles = { onFiles.run() },
                    onInstall = { onInstall.run() },
                    onInstallLong = { onInstallLong.run() },
                    onLogs = { onLogs.run() },
                    onRecorder = { onRecorder.run() }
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
    onLogs: () -> Unit,
    onRecorder: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) {
        context.getSharedPreferences("kz_home_layout", Context.MODE_PRIVATE)
    }
    val defaults = remember(onAbout, onControls, onFiles, onInstall, onInstallLong, onLogs, onRecorder) {
        listOf(
            QuickActionItem("about", "✦", "About", onAbout),
            QuickActionItem("controls", "⌁", "Controls", onControls),
            QuickActionItem("files", "▤", "Files", onFiles),
            QuickActionItem("install", "＋", "Install", onInstall, onInstallLong),
            QuickActionItem("logs", "↗", "Logs", onLogs),
            QuickActionItem("recorder", "●", "Record", onRecorder)
        )
    }
    val actions = remember(defaults) {
        val order = preferences.getString("quick_action_order", null)
            ?.split(",")?.filter { it.isNotBlank() }.orEmpty()
        val byId = defaults.associateBy { it.id }
        mutableStateListOf<QuickActionItem>().apply {
            addAll(order.mapNotNull(byId::get))
            defaults.filterNot { it.id in order }.forEach(::add)
        }
    }
    var itemWidthPx by remember { mutableIntStateOf(1) }
    var itemHeightPx by remember { mutableIntStateOf(1) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragDistanceX by remember { mutableStateOf(0f) }
    var dragDistanceY by remember { mutableStateOf(0f) }

    fun moveDraggedItem(id: String, deltaX: Float, deltaY: Float) {
        if (itemWidthPx <= 0 || itemHeightPx <= 0) return
        dragDistanceX += deltaX
        dragDistanceY += deltaY
        val columnSteps = (dragDistanceX / itemWidthPx).toInt()
        val rowSteps = (dragDistanceY / itemHeightPx).toInt()
        if (columnSteps == 0 && rowSteps == 0) return
        val from = actions.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + columnSteps + rowSteps * 3).coerceIn(0, actions.lastIndex)
        if (to != from) {
            val moving = actions.removeAt(from)
            actions.add(to, moving)
            dragDistanceX -= columnSteps * itemWidthPx
            dragDistanceY -= rowSteps * itemHeightPx
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        actions.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                rowItems.forEach { item ->
                    QuickAction(
                        item = item,
                        isDragging = draggedId == item.id,
                        onItemSize = { width, height ->
                            itemWidthPx = width
                            itemHeightPx = height
                        },
                        onDragStart = {
                            draggedId = item.id
                            dragDistanceX = 0f
                            dragDistanceY = 0f
                        },
                        onDrag = { dx, dy -> moveDraggedItem(item.id, dx, dy) },
                        onDragEnd = {
                            draggedId = null
                            dragDistanceX = 0f
                            dragDistanceY = 0f
                            preferences.edit()
                                .putString("quick_action_order", actions.joinToString(",") { it.id })
                                .apply()
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAction(
    item: QuickActionItem,
    isDragging: Boolean,
    onItemSize: (Int, Int) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .onSizeChanged { onItemSize(it.width, it.height) }
            .background(
                if (isDragging) Brush.verticalGradient(listOf(Color(0xCC9A72D7), Color(0x88513B79)))
                else Brush.verticalGradient(listOf(Color(0x775D4B7A), Color(0x331D192C), Color(0x553E3455))),
                RoundedCornerShape(16.dp)
            )
            .border(
                0.8.dp,
                if (isDragging) Color.White else Color(0x77FFFFFF),
                RoundedCornerShape(16.dp)
            )
            .combinedClickable(onClick = item.onClick, onLongClick = item.onLongClick)
            .padding(horizontal = 5.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "⠿",
            modifier = Modifier.pointerInput(item.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, amount ->
                        change.consume()
                        onDrag(amount.x, amount.y)
                    }
                )
            },
            color = Color(0xFF9A8BAD),
            fontSize = 9.sp,
            lineHeight = 10.sp
        )
        Text(
            text = item.glyph,
            color = Color(0xFFE0CCFF),
            fontSize = 19.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = item.label,
            color = Color(0xFFF0E9FA),
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
