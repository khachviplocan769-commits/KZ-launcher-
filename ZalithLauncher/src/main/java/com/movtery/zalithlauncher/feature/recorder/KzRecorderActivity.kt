package com.movtery.zalithlauncher.feature.recorder

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import java.io.File

class KzRecorderActivity : ComponentActivity() {
    private lateinit var status: TextView
    private lateinit var floatingSwitch: Switch

    private val microphonePermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchScreenCapture()
        else Toast.makeText(this, "Bạn chưa cấp quyền micro; hãy tắt thu micro hoặc cấp quyền để tiếp tục.", Toast.LENGTH_LONG).show()
    }

    private val captureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val service = Intent(this, KzScreenRecorderService::class.java).apply {
                action = KzScreenRecorderService.ACTION_START
                putExtra(KzScreenRecorderService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(KzScreenRecorderService.EXTRA_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, service)
            status.text = "Đang quay • nút nổi sẽ hiện trong game"
            Toast.makeText(this, "KZ Recorder đã bắt đầu quay", Toast.LENGTH_SHORT).show()
        } else status.text = "Bạn chưa cấp quyền quay màn hình"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
            setBackgroundColor(0xFF120D1B.toInt())
        }
        val title = TextView(this).apply {
            text = "KZ SCREEN RECORDER"
            textSize = 22f
            setTextColor(0xFFE9DFFF.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(0xFFC8B7E8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        }
        floatingSwitch = Switch(this).apply {
            text = "Hiện nút quay nổi trong game"
            setTextColor(0xFFE9DFFF.toInt())
            isChecked = getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE)
                .getBoolean(KzScreenRecorderService.KEY_FLOATING_ENABLED, false)
            setOnCheckedChangeListener { _, enabled ->
                getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean(KzScreenRecorderService.KEY_FLOATING_ENABLED, enabled).apply()
                if (enabled && !Settings.canDrawOverlays(this@KzRecorderActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                } else if (enabled) {
                    startService(Intent(this@KzRecorderActivity, KzScreenRecorderService::class.java)
                        .setAction(KzScreenRecorderService.ACTION_SHOW_FLOATING))
                } else {
                    startService(Intent(this@KzRecorderActivity, KzScreenRecorderService::class.java)
                        .setAction(KzScreenRecorderService.ACTION_HIDE_FLOATING))
                }
            }
        }
        val start = Button(this).apply {
            text = "BẮT ĐẦU QUAY"
            setOnClickListener {
                if (floatingSwitch.isChecked && !Settings.canDrawOverlays(this@KzRecorderActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")))
                    return@setOnClickListener
                }
                val prefs = getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE)
                val wantsMicrophone = prefs.getBoolean(KzScreenRecorderService.KEY_RECORD_MIC, false)
                if (wantsMicrophone && ContextCompat.checkSelfPermission(
                        this@KzRecorderActivity, Manifest.permission.RECORD_AUDIO
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    return@setOnClickListener
                }
                launchScreenCapture()
            }
        }
        val stop = Button(this).apply {
            text = "DỪNG & LƯU"
            setOnClickListener {
                startService(Intent(this@KzRecorderActivity, KzScreenRecorderService::class.java)
                    .setAction(KzScreenRecorderService.ACTION_STOP))
                status.text = "Đã dừng và lưu video"
            }
        }
        val last = Button(this).apply {
            text = "KIỂM TRA VIDEO CUỐI"
            setOnClickListener {
                val path = getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE)
                    .getString(KzScreenRecorderService.KEY_LAST_FILE, null)
                if (path != null && File(path).exists())
                    Toast.makeText(this@KzRecorderActivity, "Đã lưu: $path", Toast.LENGTH_LONG).show()
                else Toast.makeText(this@KzRecorderActivity, "Chưa có video nào", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(title)
        root.addView(status)
        root.addView(floatingSwitch)
        root.addView(start)
        root.addView(stop)
        root.addView(last)
        setContentView(root)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::floatingSwitch.isInitialized) {
            val enabled = getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE)
                .getBoolean(KzScreenRecorderService.KEY_FLOATING_ENABLED, false)
            floatingSwitch.isChecked = enabled
            if (enabled && Settings.canDrawOverlays(this)) {
                startService(Intent(this, KzScreenRecorderService::class.java)
                    .setAction(KzScreenRecorderService.ACTION_SHOW_FLOATING))
            }
            refreshStatus()
        }
    }

    private fun launchScreenCapture() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        captureLauncher.launch(manager.createScreenCaptureIntent())
    }

    private fun refreshStatus() {
        val prefs = getSharedPreferences(KzScreenRecorderService.PREFS, Context.MODE_PRIVATE)
        status.text = if (prefs.getBoolean(KzScreenRecorderService.KEY_RECORDING, false))
            "Đang quay màn hình • 30 FPS" else "Sẵn sàng • bật nút nổi để điều khiển trong game"
    }
}
