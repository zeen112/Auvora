/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: exports the lyrics-video keyframes built by
// buildLyricsVideoKeyframes into an MP4 and shares it with the system
// chooser, so it can go straight to WhatsApp Status or Instagram Stories.
// The video has no audio track: the source song cannot be embedded.
//
// Not run on a device in this VM (no Android SDK here); verify the output
// file on a real device before treating it as working.

package com.metrolist.android.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.metrolist.shared.ui.components.lyrics.LyricsVideoKeyframe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

const val LYRICS_VIDEO_FPS = 15

suspend fun shareLyricsVideo(
    context: Context,
    keyframes: List<LyricsVideoKeyframe>,
    chooserTitle: String,
): Boolean {
    val file = exportLyricsVideo(context, keyframes)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newUri(context.contentResolver, chooserTitle, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    return true
}

/** Encodes [keyframes] into a temporary MP4 in the cache directory. */
suspend fun exportLyricsVideo(
    context: Context,
    keyframes: List<LyricsVideoKeyframe>,
): File =
    withContext(Dispatchers.IO) {
        require(keyframes.isNotEmpty()) { "No lyrics video keyframes to encode" }
        val first = keyframes.first().frame
        val width = first.width
        val height = first.height
        require(keyframes.all { it.frame.width == width && it.frame.height == height }) {
            "Lyrics video frames must share one size"
        }
        val directory = File(context.cacheDir, "videos").apply { mkdirs() }
        val file = File.createTempFile("lyrics_", ".mp4", directory)
        try {
            val pixels = width.toLong() * height
            val bitRate = (8_000_000L * pixels / (1080L * 1920L)).coerceIn(2_000_000L, 12_000_000L).toInt()
            encodeVideoFrames(
                file,
                keyframes.map { VideoFrame(it.frame, it.durationMs) },
                width,
                height,
                fps = LYRICS_VIDEO_FPS,
                bitRate = bitRate,
            )
            file
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }
