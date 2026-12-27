package com.movtery.zalithlauncher.ui.compose

import android.content.Context
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
        view.setOnClickListener { onClick.run() }
        view.setContent {
            MaterialTheme {
                AccountCardContent(state.value)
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
private fun AccountCardContent(account: KzAccountCard.AccountState) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xB8171321),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .border(1.dp, Color(0x55C7A8FF), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .background(Color(0x221D152B))
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            AndroidView(
                factory = { context ->
                    ImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                },
                update = { imageView -> imageView.setImageDrawable(account.avatar) },
                modifier = Modifier.size(52.dp)
            )
            Text(
                text = account.username,
                color = Color(0xFFF3EDFF),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            account.accountType?.let { type ->
                Text(
                    text = type,
                    color = Color(0xFFB9A9D2),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
