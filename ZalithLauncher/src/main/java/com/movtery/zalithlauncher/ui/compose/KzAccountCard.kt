package com.movtery.zalithlauncher.ui.compose

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.feature.accounts.AccountUtils
import com.movtery.zalithlauncher.feature.log.Logging
import com.movtery.zalithlauncher.utils.skin.SkinLoader
import net.kdt.pojavlaunch.Tools
import net.kdt.pojavlaunch.value.MinecraftAccount

object KzAccountCard {
    data class AccountState(
        val username: String = "Thêm tài khoản",
        val accountType: String? = null,
        val avatar: Drawable? = null
    )

    private val state = mutableStateOf(AccountState())

    @JvmStatic
    fun install(view: ComposeView, onClick: Runnable) {
        view.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        view.isClickable = true
        view.isFocusable = true
        view.setOnClickListener { onClick.run() }
        view.setContent {
            MaterialTheme {
                AccountCardContent(state.value) { onClick.run() }
            }
        }
    }

    @JvmStatic
    fun update(context: Context, account: MinecraftAccount?) {
        if (account == null) {
            state.value = AccountState(
                username = context.getString(R.string.account_add),
                avatar = ContextCompat.getDrawable(context, R.drawable.ic_add)
            )
            return
        }

        val avatar = runCatching {
            SkinLoader.getAvatarDrawable(
                context,
                account,
                Tools.dpToPx(
                    context.resources.getDimensionPixelSize(R.dimen._52sdp).toFloat()
                ).toInt()
            )
        }.onFailure { error ->
            Logging.e("KzAccountCard", "Failed to load account avatar.", error)
        }.getOrNull()

        state.value = AccountState(
            username = account.username,
            accountType = AccountUtils.getAccountTypeName(context, account),
            avatar = avatar
        )
    }
}

@androidx.compose.runtime.Composable
private fun AccountCardContent(account: KzAccountCard.AccountState, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x881D1830),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .border(1.dp, Color(0x88E4D5FF), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        listOf(Color(0x665F4A82), Color(0x221A1728), Color(0x443C3156))
                    ), RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AndroidView(
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                },
                update = { imageView -> imageView.setImageDrawable(account.avatar) },
                modifier = Modifier.size(34.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = account.username,
                    color = Color(0xFFF3EDFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = account.accountType ?: "Tài khoản Minecraft",
                    color = Color(0xFFB9A9D2),
                    fontSize = 8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
