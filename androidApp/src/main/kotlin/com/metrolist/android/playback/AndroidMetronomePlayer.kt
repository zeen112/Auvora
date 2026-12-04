/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.playback

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.metrolist.shared.ui.player.MetronomePlayer
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Auvora Phase 4: audio click for the Practice Mode metronome.
 *
 * A short sine burst with a fast exponential decay, played through a static
 * [AudioTrack] so each beat only rewinds the playback head instead of
 * rebuilding the track. The accented downbeat is higher pitched than the
 * other beats. Best-effort: any failure is swallowed because the sheet's
 * visual pulse keeps working without audio.
 */
class AndroidMetronomePlayer : MetronomePlayer {
    private val sampleRate = 44_100
    private val accentBuffer = clickBuffer(frequencyHz = 1760, seconds = 0.06)
    private val normalBuffer = clickBuffer(frequencyHz = 880, seconds = 0.05)

    private var track: AudioTrack? = null
    private var loadedAccent: Boolean? = null
    private val lock = Any()

    override fun playClick(accent: Boolean) {
        synchronized(lock) {
            try {
                val buffer = if (accent) accentBuffer else normalBuffer
                var current = track
                if (current == null || loadedAccent != accent) {
                    current?.release()
                    val audioAttributes =
                        AudioAttributes
                            .Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    val audioFormat =
                        AudioFormat
                            .Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    current =
                        AudioTrack
                            .Builder()
                            .setAudioAttributes(audioAttributes)
                            .setAudioFormat(audioFormat)
                            .setBufferSizeInBytes(buffer.size * 2)
                            .setTransferMode(AudioTrack.MODE_STATIC)
                            .build()
                    current.write(buffer, 0, buffer.size)
                    loadedAccent = accent
                    track = current
                }
                current.stop()
                current.playbackHeadPosition = 0
                current.play()
            } catch (_: Exception) {
                // Click is best-effort; the visual pulse still works.
            }
        }
    }

    fun release() {
        synchronized(lock) {
            track?.release()
            track = null
            loadedAccent = null
        }
    }

    private fun clickBuffer(
        frequencyHz: Int,
        seconds: Double,
    ): ShortArray {
        val count = (sampleRate * seconds).toInt()
        return ShortArray(count) { index ->
            val time = index.toDouble() / sampleRate
            val envelope = exp(-time * 90.0)
            (sin(2 * PI * frequencyHz * time) * envelope * Short.MAX_VALUE).toInt().toShort()
        }
    }
}
