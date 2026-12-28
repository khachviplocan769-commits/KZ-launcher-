package com.movtery.zalithlauncher.ui.view

import android.content.Context

/** Launcher themes. [sky] is top, middle, bottom. A null [particle] means no particles. */
enum class KzTheme(val title: String, val sky: IntArray, val topBar: Int, val particle: Int?) {
    NONE("None", intArrayOf(0xFF14101C.toInt(), 0xFF1D1828.toInt(), 0xFF262033.toInt()), 0xFF1D1828.toInt(), null),
    CHRISTMAS("Christmas", intArrayOf(0xFF150629.toInt(), 0xFF3A1470.toInt(), 0xFF7B3FC4.toInt()), 0xFF2A1048.toInt(), 0xFFFFFFFF.toInt()),
    OCEAN("Ocean", intArrayOf(0xFF032238.toInt(), 0xFF065A87.toInt(), 0xFF27A0D0.toInt()), 0xFF053049.toInt(), 0xFFBFE9FF.toInt()),
    SAKURA("Sakura", intArrayOf(0xFF2B0F24.toInt(), 0xFF7A2E5C.toInt(), 0xFFD9709F.toInt()), 0xFF3F1733.toInt(), 0xFFFFC1D9.toInt()),
    GLACIER("Glacier", intArrayOf(0xFF0D2430.toInt(), 0xFF2F6678.toInt(), 0xFF8CC7D4.toInt()), 0xFF153440.toInt(), 0xFFE8FBFF.toInt()),
    NORTHERN_LIGHTS("Northern Lights", intArrayOf(0xFF050B1F.toInt(), 0xFF0B4F4A.toInt(), 0xFF3BBF8A.toInt()), 0xFF0A1B30.toInt(), 0xFFB8FFD9.toInt()),
    SUNSET("Sunset", intArrayOf(0xFF2A0F3D.toInt(), 0xFF9C3D4F.toInt(), 0xFFF08A4B.toInt()), 0xFF3D1745.toInt(), 0xFFFFE0B0.toInt()),
    SATURN("Saturn", intArrayOf(0xFF07060F.toInt(), 0xFF1C1638.toInt(), 0xFF4A3A6B.toInt()), 0xFF120E24.toInt(), 0xFFFFE9A8.toInt());

    companion object {
        private const val PREFS = "kz_ui"
        private const val KEY = "theme"

        @JvmStatic
        fun current(context: Context): KzTheme {
            val name = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            return values().firstOrNull { it.name == name } ?: CHRISTMAS
        }

        @JvmStatic
        fun save(context: Context, theme: KzTheme) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, theme.name).apply()
        }
    }
}
