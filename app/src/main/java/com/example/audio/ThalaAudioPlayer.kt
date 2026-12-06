package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.R

/**
 * Dedicated local MP3 player for the 23-second MS Dhoni (#MSD7#) tribute soundtrack.
 * Always plays independently of the calculator's BEEP / CRT monitor mute setting.
 */
class ThalaAudioPlayer {
  private val lock = Any()
  private var mediaPlayer: MediaPlayer? = null

  fun start(context: Context) {
    synchronized(lock) {
      stopLocked()
      runCatching {
        val player = MediaPlayer()
        player.setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        )
        context.resources.openRawResourceFd(R.raw.thala_hukum_bgm).use { afd ->
          player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        }
        player.isLooping = false
        player.setOnCompletionListener { completed ->
          synchronized(lock) {
            if (mediaPlayer === completed) {
              runCatching { completed.release() }
              mediaPlayer = null
            }
          }
        }
        player.setOnErrorListener { errored, _, _ ->
          synchronized(lock) {
            if (mediaPlayer === errored) {
              runCatching { errored.release() }
              mediaPlayer = null
            }
          }
          true
        }
        player.prepare()
        player.start()
        mediaPlayer = player
      }
    }
  }

  fun stop() {
    synchronized(lock) {
      stopLocked()
    }
  }

  fun release() {
    stop()
  }

  private fun stopLocked() {
    val active = mediaPlayer ?: return
    mediaPlayer = null
    runCatching {
      if (active.isPlaying) {
        active.stop()
      }
    }
    runCatching { active.release() }
  }
}
