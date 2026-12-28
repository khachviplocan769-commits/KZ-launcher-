package com.movtery.zalithlauncher.feature

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import com.movtery.zalithlauncher.feature.log.Logging

/** Loops a song picked by the user while the launcher is on screen. */
object KzMusic {
    private const val PREFS = "kz_ui"
    private const val KEY = "music"
    private var player: MediaPlayer? = null

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @JvmStatic
    fun hasSong(context: Context) = prefs(context).getString(KEY, null) != null

    @JvmStatic
    fun setSong(context: Context, uri: Uri?) {
        release()
        prefs(context).edit().putString(KEY, uri?.toString()).apply()
        if (uri != null) play(context)
    }

    @JvmStatic
    fun play(context: Context) {
        player?.let { it.start(); return }
        val song = prefs(context).getString(KEY, null) ?: return
        val newPlayer = MediaPlayer()
        runCatching {
            newPlayer.setDataSource(context.applicationContext, Uri.parse(song))
            newPlayer.isLooping = true
            newPlayer.prepare()
            newPlayer.start()
            player = newPlayer
        }.onFailure {
            //the file was moved or deleted
            newPlayer.release()
            Logging.e("KzMusic", it.toString())
        }
    }

    @JvmStatic
    fun pause() {
        player?.takeIf { it.isPlaying }?.pause()
    }

    @JvmStatic
    fun release() {
        player?.release()
        player = null
    }
}
