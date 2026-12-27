package com.movtery.zalithlauncher.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
                    primary = Color(0xFFB58CFF),
                    secondary = Color(0xFF9A70E8),
                    surface = Color(0xFF17151F),
                    background = Color(0xFF100F16)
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
        "KZ Boost"
    )
    val glyphs = listOf("▣", "⌁", "⚙", "◈", "◇", "⚡")
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    val navPreferences = remember(context) {
        context.getSharedPreferences("kz_home_layout", android.content.Context.MODE_PRIVATE)
    }
    val pageOrder = remember {
        val saved = navPreferences.getString("settings_page_order", null)
            ?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.filter { it in 0..5 }.orEmpty()
        mutableStateListOf<Int>().apply {
            addAll(saved.distinct())
            (0..5).filterNot { it in this }.forEach(::add)
        }
    }
    // One item plus its spacing; reorder only after crossing a complete row.\n    val navItemHeightPx = with(LocalDensity.current) { 68.dp.toPx() }
    var draggedPage by remember { mutableIntStateOf(-1) }
    var navDragDistance by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF100F16)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(92.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF17151F))
                    .padding(horizontal = 7.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(
                    text = "KZ",
                    modifier = Modifier.padding(start = 9.dp),
                    color = Color(0xFFD7C4FF),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "SETTINGS",
                    modifier = Modifier.padding(start = 9.dp, bottom = 7.dp),
                    color = Color(0xFF898398),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )

                pageOrder.forEach { pageIndex ->
                    val label = labels[pageIndex]
                    val selected = selectedPage == pageIndex
                    val itemColor by animateColorAsState(
                        targetValue = if (selected) Color(0xFF34264D) else Color.Transparent,
                        label = "settings_item_$pageIndex"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) Color(0xFFF1E8FF) else Color(0xFFAAA5B6),
                        label = "settings_text_$pageIndex"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(pageIndex) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggedPage = pageIndex
                                        navDragDistance = 0f
                                    },
                                    onDragEnd = {
                                        draggedPage = -1
                                        navDragDistance = 0f
                                        navPreferences.edit().putString(
                                            "settings_page_order",
                                            pageOrder.joinToString(",")
                                        ).apply()
                                    },
                                    onDragCancel = {
                                        draggedPage = -1
                                        navDragDistance = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (draggedPage == pageIndex) {
                                            navDragDistance += amount.y
                                            while (kotlin.math.abs(navDragDistance) >= navItemHeightPx) {
                                                val direction = if (navDragDistance > 0f) 1 else -1
                                                val from = pageOrder.indexOf(pageIndex)
                                                val to = (from + direction).coerceIn(0, pageOrder.lastIndex)
                                                if (from >= 0 && to != from) {
                                                    val moving = pageOrder.removeAt(from)
                                                    pageOrder.add(to, moving)
                                                    navDragDistance -= direction * navItemHeightPx
                                                } else {
                                                    navDragDistance = 0f
                                                    break
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (draggedPage == pageIndex) Color(0x664B3470) else itemColor
                            )
                            .clickable { selectedPage = pageIndex }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = glyphs[pageIndex],
                            color = if (selected) Color(0xFFD1B5FF) else Color(0xFF91899F),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = label,
                            color = textColor,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 2
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "KZ LAUNCHER",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 3.dp),
                    color = Color(0xFF686274),
                    fontSize = 8.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF15131C))
                    .padding(4.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        ViewPager2(context).apply {
                            // FragmentStateAdapter requires a stable, non-NO_ID container ID.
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
                        if (pager.currentItem != selectedPage) {
                            pager.setCurrentItem(selectedPage, false)
                        }
                    }
                )
            }
        }
    }
}

private class SettingsViewPagerAdapter(
    private val fragment: FragmentWithAnim
) : FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 6

    override fun createFragment(position: Int): Fragment = when (position) {
        1 -> ControlSettingsFragment(fragment)
        2 -> GameSettingsFragment()
        3 -> LauncherSettingsFragment(fragment)
        4 -> ExperimentalSettingsFragment()
        5 -> KzPerformanceSettingsFragment()
        else -> VideoSettingsFragment()
    }
}
