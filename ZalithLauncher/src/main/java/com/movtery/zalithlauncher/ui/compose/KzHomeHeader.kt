package com.movtery.zalithlauncher.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object KzHomeHeader {
    @JvmStatic
    fun install(view: ComposeView) {
        view.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        view.setContent {
            MaterialTheme {
                HomeHeaderContent()
            }
        }
    }
}

@Composable
private fun HomeHeaderContent() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0x661C1730)
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(listOf(Color(0x665E4C80), Color(0x221D172E), Color(0x443D3158))),
                    RoundedCornerShape(20.dp)
                )
                .border(1.dp, Color(0x99FFFFFF), RoundedCornerShape(20.dp))
                .padding(horizontal = 15.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFB58CFF))), CircleShape)
            )
            androidx.compose.foundation.layout.Column(
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "KZ LAUNCHER",
                    color = Color(0xFFF3EDFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = "MINECRAFT JAVA  •  ANDROID",
                    color = Color(0xFFB9A9D2),
                    fontSize = 9.sp,
                    letterSpacing = 0.7.sp
                )
            }
        }
    }
}
