package com.movtery.zalithlauncher.utils.platform

import android.app.ActivityManager
import android.content.Context

class MemoryUtils {
    companion object {
        @Volatile
        private var activityManager: ActivityManager? = null

        private fun getActivityManager(context: Context): ActivityManager {
            activityManager?.let { return it }
            return synchronized(this) {
                activityManager ?: (context.applicationContext
                    .getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
                    .also { activityManager = it }
            }
        }

        @JvmStatic
        fun getTotalDeviceMemory(context: Context): Long {
            val memInfo = ActivityManager.MemoryInfo()
            getActivityManager(context).getMemoryInfo(memInfo)
            return memInfo.totalMem
        }

        @JvmStatic
        fun getUsedDeviceMemory(context: Context): Long {
            val memInfo = ActivityManager.MemoryInfo()
            getActivityManager(context).getMemoryInfo(memInfo)
            return (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L)
        }

        @JvmStatic
        fun getFreeDeviceMemory(context: Context): Long {
            val memInfo = ActivityManager.MemoryInfo()
            getActivityManager(context).getMemoryInfo(memInfo)
            return memInfo.availMem
        }
    }
}
