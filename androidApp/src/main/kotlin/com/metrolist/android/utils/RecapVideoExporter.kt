/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Recap story video: encodes the still story frames rendered by
// renderRecapStoryFrames into an MP4 with the platform H.264 encoder. Each
// frame is shown for a few seconds, so three sections make a 15 second story
// for WhatsApp Status or Instagram Stories. Frames are converted to YUV once
// and reused for every repeated frame, and no audio track is written: the
// source songs cannot be embedded, and platforms mute or strip foreign audio
// on re-uploads anyway.
//
// This is written against the standard MediaCodec/MediaMuxer pattern but has
// not been run on a device in this VM (no Android SDK here); verify the
// output file on a real device before treating it as working.

package com.metrolist.android.utils

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.metrolist.shared.ui.statistics.RECAP_STORY_HEIGHT
import com.metrolist.shared.ui.statistics.RECAP_STORY_WIDTH
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

const val RECAP_VIDEO_FPS = 15
const val RECAP_VIDEO_SECONDS_PER_FRAME = 5
private const val RECAP_VIDEO_BIT_RATE = 8_000_000
private const val RECAP_VIDEO_IFRAME_INTERVAL_SECONDS = 1

suspend fun shareRecapVideo(
    context: Context,
    frames: List<ImageBitmap>,
    chooserTitle: String,
): Boolean {
    val file = exportRecapVideo(context, frames)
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

/** Encodes [frames] (1080x1920 stills) into a temporary MP4 in the cache directory. */
suspend fun exportRecapVideo(
    context: Context,
    frames: List<ImageBitmap>,
    fps: Int = RECAP_VIDEO_FPS,
    secondsPerFrame: Int = RECAP_VIDEO_SECONDS_PER_FRAME,
): File =
    withContext(Dispatchers.IO) {
        require(frames.isNotEmpty()) { "No recap frames to encode" }
        val directory = File(context.cacheDir, "videos").apply { mkdirs() }
        val file = File.createTempFile("recap_", ".mp4", directory)
        try {
            encodeRecapVideo(file, frames, fps, secondsPerFrame)
            file
        } catch (error: Exception) {
            file.delete()
            throw error
        }
    }

private fun encodeRecapVideo(
    file: File,
    frames: List<ImageBitmap>,
    fps: Int,
    secondsPerFrame: Int,
) {
    val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    // MediaCodec.getCodecInfo() needs API 29; minSdk is 24, so the colour
    // format is resolved through MediaCodecList instead.
    val colorFormat = chooseYuv420ColorFormat()
    val format =
        MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, RECAP_STORY_WIDTH, RECAP_STORY_HEIGHT).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, RECAP_VIDEO_BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, RECAP_VIDEO_IFRAME_INTERVAL_SECONDS)
        }
    val muxer = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    try {
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        // One YUV conversion per still; the encoder repeats the same bytes.
        val yuvFrames = frames.map { rgbToYuv420(it.asAndroidBitmap(), colorFormat) }
        var trackIndex = -1
        var frameIndex = 0L
        for (yuv in yuvFrames) {
            repeat(fps * secondsPerFrame) {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                if (inputIndex >= 0) {
                    val buffer = codec.getInputBuffer(inputIndex)
                    if (buffer != null) {
                        check(buffer.capacity() >= yuv.size) { "Encoder input buffer too small for a story frame" }
                        buffer.clear()
                        buffer.put(yuv)
                        codec.queueInputBuffer(inputIndex, 0, yuv.size, frameIndex * 1_000_000L / fps, 0)
                        frameIndex++
                    }
                }
                trackIndex = drainEncoder(codec, muxer, trackIndex, endOfStream = false)
            }
        }
        val inputIndex = codec.dequeueInputBuffer(10_000)
        if (inputIndex >= 0) {
            codec.queueInputBuffer(
                inputIndex,
                0,
                0,
                frameIndex * 1_000_000L / fps,
                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
            )
        }
        drainEncoder(codec, muxer, trackIndex, endOfStream = true)
    } finally {
        try {
            codec.stop()
        } catch (_: Exception) {
        }
        codec.release()
        try {
            muxer.stop()
        } catch (error: Exception) {
            Timber.tag("RecapVideo").w(error, "Failed to stop recap muxer")
        }
        muxer.release()
    }
}

private fun chooseYuv420ColorFormat(): Int {
    val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS)
    for (info in codecs.codecInfos) {
        if (!info.isEncoder) continue
        for (type in info.supportedTypes) {
            if (!type.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true)) continue
            val formats = info.getCapabilitiesForType(type).colorFormats
            for (
            preferred in
            listOf(
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible,
            )
            ) {
                if (preferred in formats) return preferred
            }
        }
    }
    throw IllegalStateException("No YUV420 encoder colour format available")
}

private fun drainEncoder(
    codec: MediaCodec,
    muxer: MediaMuxer,
    trackIndex: Int,
    endOfStream: Boolean,
): Int {
    var track = trackIndex
    val bufferInfo = MediaCodec.BufferInfo()
    var iterations = 0
    var consecutiveTryAgain = 0
    while (iterations++ < 1_000) {
        val status = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
        when {
            status == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                // At end of stream keep waiting briefly for the EOS buffer,
                // but never hang forever if the encoder stalls.
                consecutiveTryAgain++
                if (!endOfStream || consecutiveTryAgain >= 5) break else continue
            }

            status == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                if (track < 0) {
                    track = muxer.addTrack(codec.outputFormat)
                    muxer.start()
                }
            }

            status >= 0 -> {
                val buffer = codec.getOutputBuffer(status)
                if (buffer != null) {
                    if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0 && bufferInfo.size > 0 && track >= 0) {
                        buffer.position(bufferInfo.offset)
                        buffer.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(track, buffer, bufferInfo)
                    }
                }
                codec.releaseOutputBuffer(status, false)
                if (bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return track
            }
        }
    }
    return track
}

private fun rgbToYuv420(
    bitmap: Bitmap,
    colorFormat: Int,
): ByteArray {
    val width = bitmap.width
    val height = bitmap.height
    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
    val ySize = width * height
    val out = ByteArray(ySize * 3 / 2)
    var yIndex = 0
    for (j in 0 until height) {
        for (i in 0 until width) {
            val pixel = pixels[j * width + i]
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            out[yIndex++] = ((66 * r + 129 * g + 25 * b + 128) shr 8 + 16).coerceIn(0, 255).toByte()
        }
    }
    val planar = colorFormat == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
    var uIndex = ySize
    var vIndex = if (planar) ySize + ySize / 4 else ySize + 1
    for (j in 0 until height step 2) {
        for (i in 0 until width step 2) {
            var rSum = 0
            var gSum = 0
            var bSum = 0
            for (dj in 0..1) {
                for (di in 0..1) {
                    val pixel = pixels[(j + dj).coerceAtMost(height - 1) * width + (i + di).coerceAtMost(width - 1)]
                    rSum += (pixel shr 16) and 0xFF
                    gSum += (pixel shr 8) and 0xFF
                    bSum += pixel and 0xFF
                }
            }
            val r = rSum / 4
            val g = gSum / 4
            val b = bSum / 4
            val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8 + 128).coerceIn(0, 255).toByte()
            val v = ((112 * r - 94 * g - 18 * b + 128) shr 8 + 128).coerceIn(0, 255).toByte()
            if (planar) {
                out[uIndex++] = u
                out[vIndex++] = v
            } else {
                out[uIndex] = u
                out[vIndex] = v
                uIndex += 2
                vIndex += 2
            }
        }
    }
    return out
}
