package com.movtery.zalithlauncher.task

import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

class TaskExecutors {
    companion object {
        private val defaultExecutors: ExecutorService = ThreadPoolExecutor(
            4,
            4,
            30,
            TimeUnit.SECONDS,
            LinkedBlockingQueue()
        ).apply {
            // Keep the existing four-task concurrency, but release idle worker
            // threads after 30 seconds so the launcher does not retain them forever.
            allowCoreThreadTimeOut(true)
        }
        private val uiHandler = Handler(Looper.getMainLooper())

        @JvmStatic
        fun getDefault(): ExecutorService {
            return defaultExecutors
        }

        @JvmStatic
        fun getAndroidUI(): Executor {
            return Executor { r: Runnable -> uiHandler.post(r) }
        }

        @JvmStatic
        fun getUIHandler() = uiHandler

        @JvmStatic
        fun runInUIThread(runnable: Runnable) {
            uiHandler.post(runnable)
        }
    }
}