package com.movtery.zalithlauncher.ui.fragment

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
        stringResource(R.string.setting_category_experimental)
    )
    val glyphs = listOf("▣", "⌁", "⚙", "◈", "◇")
    var selectedPage by rememberSaveable { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF100F16)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(
                modifier = Modifier
                    .width(112.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF17151F)),
                containerColor = Color(0xFF17151F),
                contentColor = Color(0xFFEAE5F5)
            ) {
                labels.forEachIndexed { index, label ->
                    NavigationRailItem(
                        selected = selectedPage == index,
                        onClick = { selectedPage = index },
                        icon = { Text(glyphs[index], style = MaterialTheme.typography.titleMedium) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 2) },
                        alwaysShowLabel = true
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 4.dp)
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        ViewPager2(context).apply {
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
) : FragmentStateAdapter(fragment.requireActivity()) {
    override fun getItemCount(): Int = 5

    override fun createFragment(position: Int): Fragment = when (position) {
        1 -> ControlSettingsFragment(fragment)
        2 -> GameSettingsFragment()
        3 -> LauncherSettingsFragment(fragment)
        4 -> ExperimentalSettingsFragment()
        else -> VideoSettingsFragment()
    }
}
