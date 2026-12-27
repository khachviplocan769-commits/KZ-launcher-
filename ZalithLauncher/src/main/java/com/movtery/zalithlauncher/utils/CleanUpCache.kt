package com.movtery.zalithlauncher.utils

import android.content.Context
import android.widget.Toast
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.task.Task
import com.movtery.zalithlauncher.task.TaskExecutors
import com.movtery.zalithlauncher.utils.file.FileTools
import com.movtery.zalithlauncher.utils.path.PathManager
import org.apache.commons.io.FileUtils
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class CleanUpCache {
    companion object {
        private val isCleaning = AtomicBoolean(false)

        @JvmStatic
        fun start(context: Context) {
            // Keep the guard active until the background task has actually finished.
            if (!isCleaning.compareAndSet(false, true)) return

            var totalSize = 0L
            var fileCount = 0

            try {
                Task.runTask {
                    val files = ArrayList<File>()
                    PathManager.DIR_CACHE.listFiles()?.let(files::addAll)
                    PathManager.DIR_APP_CACHE.listFiles()?.let(files::addAll)

                    File(PathManager.FILE_VERSION_LIST).takeIf(File::exists)?.let(files::add)

                    for (file in files) {
                        fileCount++
                        totalSize += runCatching { FileUtils.sizeOf(file) }.getOrDefault(0L)
                        FileUtils.deleteQuietly(file)
                    }
                }.ended(TaskExecutors.getAndroidUI()) {
                    if (fileCount > 0) {
                        Toast.makeText(
                            context,
                            context.getString(
                                R.string.clear_up_cache_clean_up,
                                FileTools.formatFileSize(totalSize)
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.clear_up_cache_not_found),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }.finallyTask(TaskExecutors.getAndroidUI(), Runnable {
                    isCleaning.set(false)
                }).execute()
            } catch (throwable: Throwable) {
                isCleaning.set(false)
                throw throwable
            }
        }

        private fun getList(vararg filesArray: Array<File>): MutableList<File> {
            val filesList: MutableList<File> = ArrayList()
            for (fileArray in filesArray) {
                filesList.addAll(listOf(*fileArray))
            }
            return filesList
        }
    }
}
