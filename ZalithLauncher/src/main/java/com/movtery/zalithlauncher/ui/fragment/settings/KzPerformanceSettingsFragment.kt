package com.movtery.zalithlauncher.ui.fragment.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.Fragment
import com.movtery.zalithlauncher.setting.AllSettings
import net.kdt.pojavlaunch.Architecture
import net.kdt.pojavlaunch.Tools
import kotlin.math.roundToInt

/**
 * KZ-only performance workspace.
 * Presets only update existing, supported launcher settings; they do not force a renderer or driver.
 */
class KzPerformanceSettingsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
            )
            setContent {
                MaterialTheme {
                    KzPerformanceContent()
                }
            }
        }
    }
}

@Composable
private fun KzPerformanceContent() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val totalRam = remember { Tools.getTotalDeviceMemory(context) }
    val maxRam = remember {
        if (Architecture.is32BitsDevice() || totalRam < 2048) {
            minOf(1024, totalRam)
        } else {
            totalRam - if (totalRam < 3064) 800 else 1024
        }
    }.coerceAtLeast(256)
    val minRam = minOf(512, maxRam)

    var profile by rememberSaveable {
        mutableStateOf(AllSettings.kzPerformanceProfile.getValue())
    }
    var resolution by rememberSaveable {
        mutableIntStateOf(AllSettings.resolutionRatio.getValue().coerceIn(25, 150))
    }
    var ram by rememberSaveable {
        mutableIntStateOf(AllSettings.ramAllocation.value.getValue().coerceIn(minRam, maxRam))
    }

    fun saveProfile(name: String, scale: Int, ramPercent: Float) {
        val nextRam = (maxRam * ramPercent).roundToInt().coerceIn(minRam, maxRam)
        AllSettings.resolutionRatio.put(scale)
            .put(AllSettings.ramAllocation.value, nextRam)
            .put(AllSettings.kzPerformanceProfile, name)
            .save()
        resolution = scale
        ram = nextRam
        profile = name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "KZ PERFORMANCE",
                color = Color(0xFFD7C4FF),
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                "Bộ cấu hình riêng của KZ Launcher. Chọn nhanh cách phân bổ RAM và độ phân giải render.",
                color = Color(0xFFB7B0C3),
                fontSize = 12.sp
            )
        }

        ProfileCard(
            title = "Tiết kiệm pin",
            description = "Giảm độ phân giải render và mức RAM cấp cho Java.",
            selected = profile == "battery",
            onClick = { saveProfile("battery", 70, 0.60f) }
        )
        ProfileCard(
            title = "Cân bằng",
            description = "Cân đối chất lượng hình ảnh và bộ nhớ cho phiên chơi thông thường.",
            selected = profile == "balanced",
            onClick = { saveProfile("balanced", 85, 0.70f) }
        )
        ProfileCard(
            title = "Ưu tiên hiệu năng",
            description = "Tăng độ phân giải render và ngân sách RAM trong giới hạn an toàn.",
            selected = profile == "performance",
            onClick = { saveProfile("performance", 100, 0.80f) }
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF211C2B))
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Tùy chỉnh KZ", color = Color.White, fontWeight = FontWeight.Bold)
                Text("Render scale: $resolution%", color = Color(0xFFD7C4FF))
                Slider(
                    value = resolution.toFloat(),
                    onValueChange = { resolution = it.roundToInt() },
                    valueRange = 25f..150f,
                    onValueChangeFinished = {
                        AllSettings.resolutionRatio.put(resolution).save()
                        AllSettings.kzPerformanceProfile.put("custom").save()
                        profile = "custom"
                    }
                )
                Text("Java RAM: $ram MB", color = Color(0xFFD7C4FF))
                Slider(
                    value = ram.toFloat(),
                    onValueChange = { ram = it.roundToInt() },
                    valueRange = minRam.toFloat()..maxRam.toFloat(),
                    onValueChangeFinished = {
                        AllSettings.ramAllocation.value.put(ram).save()
                        AllSettings.kzPerformanceProfile.put("custom").save()
                        profile = "custom"
                    }
                )
                OutlinedButton(
                    onClick = {
                        resolution = AllSettings.resolutionRatio.defaultValue
                        ram = AllSettings.ramAllocation.value.defaultValue.coerceIn(minRam, maxRam)
                        AllSettings.resolutionRatio.put(resolution)
                            .put(AllSettings.ramAllocation.value, ram)
                            .put(AllSettings.kzPerformanceProfile, "custom")
                            .save()
                        profile = "custom"
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Khôi phục giá trị mặc định")
                }
            }
        }

        Text(
            "KZ không tự ép GPU dùng Vulkan, Turnip hoặc driver không tương thích. RAM được giới hạn theo dung lượng thiết bị và kiến trúc Android.",
            color = Color(0xFF9992A5),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun ProfileCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val container = if (selected) Color(0xFF392950) else Color(0xFF211C2B)
    val button: @Composable () -> Unit = {
        if (selected) {
            Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text("Đang sử dụng")
            }
        } else {
            OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Text("Áp dụng")
            }
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold)
            Text(description, color = Color(0xFFB7B0C3), fontSize = 12.sp)
            button()
        }
    }
}
