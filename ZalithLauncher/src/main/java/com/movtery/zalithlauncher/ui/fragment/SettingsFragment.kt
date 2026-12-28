package com.movtery.zalithlauncher.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Switch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import com.movtery.zalithlauncher.feature.recorder.KzRecorderActivity
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.movtery.anim.AnimPlayer
import com.movtery.anim.animations.Animations
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.event.value.SettingsPageSwapEvent
import com.movtery.zalithlauncher.setting.Settings
import com.movtery.zalithlauncher.ui.fragment.settings.ControlSettingsFragment
import com.movtery.zalithlauncher.ui.fragment.settings.ExperimentalSettingsFragment
import com.movtery.zalithlauncher.ui.fragment.settings.GameSettingsFragment
import com.movtery.zalithlauncher.ui.fragment.settings.LauncherSettingsFragment
import com.movtery.zalithlauncher.ui.fragment.settings.KzPerformanceSettingsFragment
import com.movtery.zalithlauncher.ui.fragment.settings.VideoSettingsFragment
import org.greenrobot.eventbus.EventBus

private val KzBackground = Color(0xFF09070F)
private val KzPanel = Color(0xE6171222)
private val KzPurple = Color(0xFFB77AFF)
private val KzMuted = Color(0xFF9A91A8)

class SettingsFragment : FragmentWithAnim() {
    companion object {
        const val TAG: String = "SettingsFragment"
    }

    private var composeRoot: ComposeView? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).also { compose ->
            composeRoot = compose
            compose.setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            compose.setContent {
                MaterialTheme(colorScheme = darkColorScheme(
                    primary = KzPurple,
                    secondary = Color(0xFF9460D7),
                    surface = Color(0xFF17121F),
                    background = KzBackground
                )) {
                    SettingsComposeContent(
                        fragment = this,
                        onPageChanged = { page ->
                            EventBus.getDefault().post(SettingsPageSwapEvent(page))
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Settings.refreshSettings()
    }

    override fun onDestroyView() {
        composeRoot = null
        super.onDestroyView()
    }

    override fun slideIn(animPlayer: AnimPlayer) {
        composeRoot?.let { animPlayer.apply(AnimPlayer.Entry(it, Animations.BounceInRight)) }
    }

    override fun slideOut(animPlayer: AnimPlayer) {
        composeRoot?.let { animPlayer.apply(AnimPlayer.Entry(it, Animations.FadeOutLeft)) }
    }
}

@Composable
private fun SettingsComposeContent(
    fragment: FragmentWithAnim,
    onPageChanged: (Int) -> Unit
) {
    val labels = listOf(
        stringResource(R.string.setting_category_video),
        stringResource(R.string.setting_category_control),
        stringResource(R.string.setting_category_game),
        stringResource(R.string.setting_category_launcher),
        stringResource(R.string.setting_category_experimental),
        "KZ Boost",
        "KZ Studio"
    )
    val descriptions = listOf(
        "Renderer, driver and display",
        "Touch, mouse and controller",
        "Minecraft runtime and memory",
        "Launcher appearance and behavior",
        "Advanced options",
        "Device-focused profiles",
        "Effects and screen recording"
    )
    val glyphs = listOf("▣", "⌁", "⚙", "◈", "◇", "ϟ", "◉")
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }

    Surface(modifier = Modifier.fillMaxSize(), color = KzBackground) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF171022), KzBackground, Color(0xFF100A1A))
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(112.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(KzPanel)
                        .border(1.dp, Color(0x3DCAA5FF), RoundedCornerShape(22.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "KZ",
                        modifier = Modifier.padding(start = 9.dp, top = 2.dp),
                        color = Color(0xFFF1E8FF),
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "PREFERENCES",
                        modifier = Modifier.padding(start = 9.dp, bottom = 8.dp),
                        color = KzMuted,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp
                    )

                    labels.forEachIndexed { index, label ->
                        val selected = selectedPage == index
                        val itemColor by animateColorAsState(
                            targetValue = if (selected) Color(0xFF493064) else Color.Transparent,
                            label = "kz_settings_item_$index"
                        )
                        val textColor by animateColorAsState(
                            targetValue = if (selected) Color(0xFFFFF8FF) else Color(0xFFB7AEC4),
                            label = "kz_settings_text_$index"
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(itemColor)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) Color(0x887F54B5) else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedPage = index }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = glyphs[index],
                                color = if (selected) Color(0xFFE0C6FF) else Color(0xFF9588A8),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = label,
                                color = textColor,
                                fontSize = 10.sp,
                                lineHeight = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "VERSION 1.0 BETA",
                        modifier = Modifier.padding(start = 5.dp, top = 4.dp),
                        color = Color(0xFF71677F),
                        fontSize = 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xCC120E19))
                        .border(1.dp, Color(0x36C69AFF), RoundedCornerShape(22.dp))
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 5.dp, end = 3.dp, top = 3.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = labels[selectedPage].uppercase(),
                                color = Color(0xFFF4EDFF),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = descriptions[selectedPage],
                                color = KzMuted,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "KZ / 01",
                            color = Color(0xFFB98BFA),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Brush.horizontalGradient(
                                listOf(Color.Transparent, Color(0x887F54B5), Color.Transparent)
                            ))
                    )
                    Box(modifier = Modifier.weight(1f).padding(top = 7.dp)) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                ViewPager2(context).apply {
                                    id = View.generateViewId()
                                    isSaveEnabled = true
                                    orientation = ViewPager2.ORIENTATION_HORIZONTAL
                                    isUserInputEnabled = false
                                    offscreenPageLimit = 1
                                    adapter = SettingsViewPagerAdapter(fragment)
                                    registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
                                        override fun onPageSelected(position: Int) {
                                            selectedPage = position
                                            onPageChanged(position)
                                        }
                                    })
                                    setCurrentItem(selectedPage, false)
                                }
                            },
                            update = { pager ->
                                if (pager.currentItem != selectedPage) pager.setCurrentItem(selectedPage, false)
                            }
                        )
                    }
                }
            }
        }
    }
}

private class SettingsViewPagerAdapter(
    private val fragment: FragmentWithAnim
) : FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 7

    override fun createFragment(position: Int): Fragment = when (position) {
        1 -> ControlSettingsFragment(fragment)
        2 -> GameSettingsFragment()
        3 -> LauncherSettingsFragment(fragment)
        4 -> ExperimentalSettingsFragment()
        5 -> KzPerformanceSettingsFragment()
        6 -> KzStudioSettingsFragment()
        else -> VideoSettingsFragment()
    }
}


private class KzStudioSettingsFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View =
        ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val context = LocalContext.current
                val prefs = remember { context.getSharedPreferences(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.PREFS, android.content.Context.MODE_PRIVATE) }
                var effectsEnabled by remember { mutableStateOf(com.movtery.zalithlauncher.setting.Settings.Manager.getValue("animation", true) { it.toBooleanStrictOrNull() }) }
                var floatingEnabled by remember { mutableStateOf(prefs.getBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_FLOATING_ENABLED, false)) }
                var microphoneEnabled by remember { mutableStateOf(prefs.getBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_RECORD_MIC, false)) }
                var noiseSuppression by remember { mutableStateOf(prefs.getBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_NOISE_SUPPRESSION, true)) }
                var quality by remember { mutableStateOf(prefs.getString("record_quality", "1080p") ?: "1080p") }
                var fps by remember { mutableIntStateOf(prefs.getInt("record_fps", 30)) }
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StudioCard("LAUNCHER EFFECTS", "Hiệu ứng chuyển cảnh và chuyển động giao diện") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Launcher Effects", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Text("Bật hoặc tắt hiệu ứng giao diện", color = KzMuted, fontSize = 9.sp) }
                            Switch(checked = effectsEnabled, onCheckedChange = { enabled -> effectsEnabled = enabled; com.movtery.zalithlauncher.setting.Settings.Manager.put("animation", enabled).save() })
                        }
                    }
                    StudioCard("SCREEN RECORDING", "Thiết lập chất lượng quay màn hình") {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Nút quay nổi", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Text("Hiện nút điều khiển khi đang chơi", color = KzMuted, fontSize = 9.sp) }
                            Switch(checked = floatingEnabled, onCheckedChange = { enabled -> floatingEnabled = enabled; prefs.edit().putBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_FLOATING_ENABLED, enabled).apply() })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Thu âm micro", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Text("Ghi giọng nói cùng video", color = KzMuted, fontSize = 9.sp) }
                            Switch(checked = microphoneEnabled, onCheckedChange = { enabled -> microphoneEnabled = enabled; prefs.edit().putBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_RECORD_MIC, enabled).apply() })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Text("Lọc ồn micro", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 12.sp); Text("Dùng nguồn thu âm tối ưu cho đàm thoại khi thiết bị hỗ trợ", color = KzMuted, fontSize = 9.sp) }
                            Switch(checked = noiseSuppression, enabled = microphoneEnabled, onCheckedChange = { enabled -> noiseSuppression = enabled; prefs.edit().putBoolean(com.movtery.zalithlauncher.feature.recorder.KzScreenRecorderService.KEY_NOISE_SUPPRESSION, enabled).apply() })
                        }
                        Text("Âm thanh game: chưa hỗ trợ trên bộ mã hóa hiện tại", color = KzMuted, fontSize = 9.sp)
                        Text("Độ phân giải", color = Color(0xFFE7DDF5), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("720p", "1080p").forEach { option -> val selected = quality == option; Text(option, Modifier.clip(RoundedCornerShape(10.dp)).background(if (selected) Color(0xFF563777) else Color(0xFF292331)).border(1.dp, if (selected) KzPurple else Color(0x335F536D), RoundedCornerShape(10.dp)).clickable { quality = option; prefs.edit().putString("record_quality", option).apply() }.padding(horizontal = 15.dp, vertical = 9.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) } }
                        Text("Tốc độ khung hình", color = Color(0xFFE7DDF5), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf(30, 60).forEach { option -> val selected = fps == option; Text("$option FPS", Modifier.clip(RoundedCornerShape(10.dp)).background(if (selected) Color(0xFF563777) else Color(0xFF292331)).border(1.dp, if (selected) KzPurple else Color(0x335F536D), RoundedCornerShape(10.dp)).clickable { fps = option; prefs.edit().putInt("record_fps", option).apply() }.padding(horizontal = 15.dp, vertical = 9.dp), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold) } }
                        Button(onClick = { context.startActivity(Intent(context, KzRecorderActivity::class.java)) }, modifier = Modifier.fillMaxWidth().padding(top = 4.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF68419A))) { Text("MỞ KZ SCREEN RECORDER", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
}

@Composable
private fun StudioCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xCC20192B)).border(1.dp, Color(0x557C5AA0), RoundedCornerShape(16.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = Color(0xFFEBDFFF), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp)
        Text(subtitle, color = KzMuted, fontSize = 9.sp)
        content()
    }
}