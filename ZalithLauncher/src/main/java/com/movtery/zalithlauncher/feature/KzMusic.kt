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
    private var isPreparing = false
    private var shouldPlay = false

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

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
        shouldPlay = true

        val currentPlayer = player
        if (currentPlayer != null) {
            if (!isPreparing) {
                runCatching {
                    if (!currentPlayer.isPlaying) currentPlayer.start()
                }.onFailure {
                    Logging.e("KzMusic", it.toString())
                    release()
                }
            }
            return
        }

        val song = prefs(context).getString(KEY, null) ?: return
        val newPlayer = MediaPlayer()
        player = newPlayer
        isPreparing = true

        newPlayer.setOnPreparedListener { preparedPlayer ->
            if (player !== preparedPlayer) {
                preparedPlayer.release()
                return@setOnPreparedListener
            }

            isPreparing = false
            if (shouldPlay) {
                runCatching { preparedPlayer.start() }
                    .onFailure {
                        Logging.e("KzMusic", it.toString())
                        release()
                    }
            }
        }

        newPlayer.setOnErrorListener { failedPlayer, what, extra ->
            Logging.e("KzMusic", "MediaPlayer error: what=$what, extra=$extra")
            if (player === failedPlayer) {
                player = null
                isPreparing = false
                shouldPlay = false
            }
            failedPlayer.release()
            true
        }

        runCatching {
            newPlayer.setDataSource(context.applicationContext, Uri.parse(song))
            newPlayer.isLooping = true
            // Decode and prepare away from the UI thread.
            newPlayer.prepareAsync()
        }.onFailure {
            if (player === newPlayer) {
                player = null
                isPreparing = false
                shouldPlay = false
            }
            newPlayer.release()
            Logging.e("KzMusic", it.toString())
        }
    }

    @JvmStatic
    fun pause() {
        shouldPlay = false
        val currentPlayer = player ?: return
        if (!isPreparing) {
            runCatching {
                if (currentPlayer.isPlaying) currentPlayer.pause()
            }.onFailure {
                Logging.e("KzMusic", it.toString())
                release()
            }
        }
    }

    @JvmStatic
    fun release() {
        shouldPlay = false
        isPreparing = false
        val currentPlayer = player
        player = null
        runCatching { currentPlayer?.release() }
            .onFailure { Logging.e("KzMusic", it.toString()) }
    }
}
