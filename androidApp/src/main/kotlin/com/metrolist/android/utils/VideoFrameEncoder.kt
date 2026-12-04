/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: generic still-frame video encoder. Each input frame is held for
// its duration at the given frame rate, so callers only render keyframes
// (recap sections, lyrics word boundaries) instead of every frame. No audio
// track is written: the source songs cannot be embedded.
//
// Written against the standard MediaCodec/MediaMuxer pattern; verify the
// output file on a real device before treating it as working.

package com.metrolist.android.utils

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import timber.log.Timber
import java.io.File

data class VideoFrame(
    val image: ImageBitmap,
    val durationMs: Long,
)

/**
 * Encodes [frames] into [file] as H.264 MP4. All frames must share
 * [width] x [height] and both dimensions must be even (YUV420).
 */
fun encodeVideoFrames(
    file: File,
    frames: List<VideoFrame>,
    width: Int,
    height: Int,
    fps: Int = 15,
    bitRate: Int = 8_000_000,
) {
    require(frames.isNotEmpty()) { "No video frames to encode" }
    require(width % 2 == 0 && height % 2 == 0) { "Video dimensions must be even" }
    val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
    // MediaCodec.getCodecInfo() needs API 29; minSdk is 24, so the colour
    // format is resolved through MediaCodecList instead.
    val colorFormat = chooseVideoYuv420ColorFormat()
    val format =
        MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, colorFormat)
            setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }
    val muxer = MediaMuxer(file.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    try {
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
        var trackIndex = -1
        var frameIndex = 0L
        for ((image, durationMs) in frames) {
            val yuv = rgbToYuv420(image.asAndroidBitmap(), colorFormat)
            repeat(((durationMs * fps) / 1000L).toInt().coerceAtLeast(1)) {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                if (inputIndex >= 0) {
                    val buffer = codec.getInputBuffer(inputIndex)
                    if (buffer != null) {
                        check(buffer.capacity() >= yuv.size) { "Encoder input buffer too small for a video frame" }
                        buffer.clear()
                        buffer.put(yuv)
                        codec.queueInputBuffer(inputIndex, 0, yuv.size, frameIndex * 1_000_000L / fps, 0)
                        frameIndex++
                    }
                }
                trackIndex = drainVideoEncoder(codec, muxer, trackIndex, endOfStream = false)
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
        drainVideoEncoder(codec, muxer, trackIndex, endOfStream = true)
    } finally {
        try {
            codec.stop()
        } catch (_: Exception) {
        }
        codec.release()
        try {
            muxer.stop()
        } catch (error: Exception) {
            Timber.tag("VideoEncoder").w(error, "Failed to stop video muxer")
        }
        muxer.release()
    }
}

private fun chooseVideoYuv420ColorFormat(): Int {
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

private fun drainVideoEncoder(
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
