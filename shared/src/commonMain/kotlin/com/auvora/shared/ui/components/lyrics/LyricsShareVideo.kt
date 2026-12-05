/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: share lyrics as a video. The selected lines are rendered frame by
// frame from the timed lyrics (WordTimestamp), so each word lights up as it
// is sung. Frames are keyframes: one per word boundary, each held for the
// time until the next boundary. The Android exporter repeats each keyframe
// at the video frame rate, so no per-frame rendering is needed on device.
// No audio track is written: the source song cannot be embedded, and
// WhatsApp / Instagram mute or strip foreign audio on re-uploads anyway.

package com.auvora.shared.ui.components.lyrics

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.auvora.shared.model.LyricsEntry
import com.auvora.shared.ui.theme.getGradientColors

/** The three share styles offered by Auvora, matching the Auvalys reference. */
enum class LyricsShareStyle { FOCUS, LYRICS, PLAYER_CARD }

/** Export sizes. The video frame is rendered at these exact pixel sizes. */
enum class LyricsShareRatio(
    val widthPx: Int,
    val heightPx: Int,
) {
    RATIO_1_1(1080, 1080),
    RATIO_4_5(1080, 1350),
    RATIO_9_16(1080, 1920),
    RATIO_16_9(1920, 1080),
}

enum class LyricsShareBackground { GLASS, PLAIN, BLUR, GRADIENT }

enum class LyricsShareFont { SANS, SERIF, MONOSPACE }

internal fun LyricsShareFont.fontFamily(): FontFamily =
    when (this) {
        LyricsShareFont.SANS -> FontFamily.SansSerif
        LyricsShareFont.SERIF -> FontFamily.Serif
        LyricsShareFont.MONOSPACE -> FontFamily.Monospace
    }

/** Stored as "STYLE|RATIO|BACKGROUND|FONT|WEIGHT" in Settings. */
data class LyricsShareVideoStyle(
    val shareStyle: LyricsShareStyle = LyricsShareStyle.LYRICS,
    val ratio: LyricsShareRatio = LyricsShareRatio.RATIO_9_16,
    val background: LyricsShareBackground = LyricsShareBackground.GLASS,
    val font: LyricsShareFont = LyricsShareFont.SANS,
    val fontWeight: Int = 700,
) {
    fun encode(): String = listOf(shareStyle.name, ratio.name, background.name, font.name, fontWeight.toString()).joinToString("|")

    companion object {
        fun decode(stored: String): LyricsShareVideoStyle =
            runCatching {
                val parts = stored.split("|")
                LyricsShareVideoStyle(
                    shareStyle = LyricsShareStyle.valueOf(parts[0]),
                    ratio = LyricsShareRatio.valueOf(parts[1]),
                    background = LyricsShareBackground.valueOf(parts[2]),
                    font = LyricsShareFont.valueOf(parts[3]),
                    fontWeight = parts[4].toInt().coerceIn(400, 900),
                )
            }.getOrDefault(LyricsShareVideoStyle())
    }
}

/** One word with its timing, in milliseconds, for the karaoke highlight. */
data class TimedLyricsWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    val lineIndex: Int,
    val hasTrailingSpace: Boolean = true,
)

/** One rendered frame plus how long it stays on screen. */
data class LyricsVideoKeyframe(
    val frame: ImageBitmap,
    val durationMs: Long,
)

const val LYRICS_VIDEO_MAX_DURATION_MS = 30_000L
const val LYRICS_VIDEO_MAX_FRAMES = 60

/**
 * Builds the word timeline for the selected lines. Lines without per-word
 * timing fall back to splitting the line across its line start/end, so the
 * video still highlights word by word.
 */
fun lyricsVideoWords(
    entries: List<LyricsEntry>,
    selectedIndices: Set<Int>? = null,
): List<TimedLyricsWord> {
    val words = mutableListOf<TimedLyricsWord>()
    entries.forEachIndexed { index, entry ->
        if (selectedIndices != null && index !in selectedIndices) return@forEachIndexed
        val timed = entry.words?.filter { it.text.isNotBlank() }
        if (!timed.isNullOrEmpty()) {
            timed.forEach { word ->
                words +=
                    TimedLyricsWord(
                        text = word.text,
                        startMs = (word.startTime * 1000).toLong(),
                        endMs = (word.endTime * 1000).toLong().coerceAtLeast((word.startTime * 1000).toLong() + 1),
                        lineIndex = index,
                        hasTrailingSpace = word.hasTrailingSpace,
                    )
            }
        } else if (entry.text.isNotBlank()) {
            val parts = entry.text.split(" ").filter { it.isNotBlank() }
            if (parts.isNotEmpty()) {
                val start = entry.time
                val end = (entry.endTime ?: (entry.time + 3000L)).coerceAtLeast(start + 500L)
                val perWord = (end - start) / parts.size
                parts.forEachIndexed { wordIndex, part ->
                    words +=
                        TimedLyricsWord(
                            text = part,
                            startMs = start + perWord * wordIndex,
                            endMs = start + perWord * (wordIndex + 1),
                            lineIndex = index,
                            hasTrailingSpace = wordIndex < parts.lastIndex,
                        )
                }
            }
        }
    }
    return words.sortedBy { it.startMs }
}

/**
 * Matches the plain-text selection (one line per row) back to the timed
 * entries, so the share dialog can offer a video even though it only
 * receives the selected text.
 */
fun matchLyricsEntries(
    selectedText: String,
    entries: List<LyricsEntry>,
): List<LyricsEntry> {
    val lines = selectedText.lines().map { it.trim() }.filter { it.isNotBlank() }
    if (lines.isEmpty() || entries.isEmpty()) return emptyList()

    fun normalized(text: String): String =
        text
            .trim()
            .removeSurrounding("(", ")")
            .trim()
            .lowercase()
    return lines
        .mapNotNull { line ->
            entries.firstOrNull { normalized(it.text) == normalized(line) }
                ?: entries.firstOrNull { normalized(it.text).contains(normalized(line)) }
                ?: entries.firstOrNull { normalized(line).contains(normalized(it.text)) && it.text.isNotBlank() }
        }.distinct()
}

data class LyricsVideoRenderParams(
    val title: String,
    val artist: String,
    val appName: String,
    val artwork: ImageBitmap?,
    val blurredArtwork: ImageBitmap?,
    val palette: List<Color>,
    val style: LyricsShareVideoStyle,
    val textMeasurer: TextMeasurer,
    val logo: Painter,
    val layoutDirection: LayoutDirection,
    val backgroundColor: Color = Color(0xFF242424),
    val textColor: Color = Color.White,
)

private fun LyricsVideoRenderParams.highlightColor(): Color = palette.firstOrNull() ?: Color(0xFF1DB954)

private fun DrawScope.drawLyricsShareBackground(params: LyricsVideoRenderParams) {
    val width = size.width
    val height = size.height
    when (params.style.background) {
        LyricsShareBackground.PLAIN -> {
            drawRect(params.backgroundColor)
        }

        LyricsShareBackground.BLUR -> {
            params.blurredArtwork?.let {
                val crop = minOf(it.width, it.height)
                drawImage(
                    it,
                    srcOffset = IntOffset((it.width - crop) / 2, (it.height - crop) / 2),
                    srcSize = IntSize(crop, crop),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(width.toInt(), height.toInt()),
                )
            } ?: drawRect(params.backgroundColor)
            drawRect(Color.Black.copy(alpha = 0.45f))
        }

        LyricsShareBackground.GRADIENT -> {
            val colors =
                params.palette.firstOrNull()?.let(::getGradientColors)
                    ?: listOf(params.backgroundColor, params.backgroundColor)
            drawRect(Brush.linearGradient(colors))
        }

        LyricsShareBackground.GLASS -> {
            params.blurredArtwork?.let {
                val crop = minOf(it.width, it.height)
                drawImage(
                    it,
                    srcOffset = IntOffset((it.width - crop) / 2, (it.height - crop) / 2),
                    srcSize = IntSize(crop, crop),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(width.toInt(), height.toInt()),
                )
            } ?: drawRect(params.backgroundColor)
            drawRect(Color.Black.copy(alpha = 0.55f))
        }
    }
}

private fun DrawScope.drawGlassCard(
    topLeft: Offset,
    size: Size,
    cornerRadius: Float,
) {
    drawRoundRect(
        Color.White.copy(alpha = 0.12f),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(cornerRadius),
    )
    drawRoundRect(
        Color.White.copy(alpha = 0.35f),
        topLeft = topLeft,
        size = size,
        cornerRadius = CornerRadius(cornerRadius),
        style = Stroke(width = 2f),
    )
}

/**
 * Renders one frame of the lyrics video at [timeMs]. Words already sung are
 * full colour, the word being sung now is highlighted, upcoming words are
 * dimmed. At [Long.MAX_VALUE] every word is sung: the same renderer produces
 * the static share image.
 */
fun renderLyricsVideoFrame(
    words: List<TimedLyricsWord>,
    params: LyricsVideoRenderParams,
    timeMs: Long,
): ImageBitmap {
    val width = params.style.ratio.widthPx
    val height = params.style.ratio.heightPx
    val bitmap = ImageBitmap(width, height)
    val unit = width / 1080f
    val density = Density(unit, fontScale = 1f)
    val lines =
        words
            .groupBy { it.lineIndex }
            .toSortedMap()
            .values
            .toList()
    val fontFamily = params.style.font.fontFamily()
    val weight = FontWeight(params.style.fontWeight)
    val baseFontSize =
        when (params.style.shareStyle) {
            LyricsShareStyle.FOCUS -> 72f
            LyricsShareStyle.LYRICS -> 58f
            LyricsShareStyle.PLAYER_CARD -> 50f
        }
    val showHeader = params.style.shareStyle != LyricsShareStyle.FOCUS
    val headerHeight = if (showHeader) 260f * unit else 90f * unit
    val footerHeight = 110f * unit
    val padding = 96f * unit
    val maxTextWidth = width - 2 * padding
    val highlight = params.highlightColor()

    fun lineText(line: List<TimedLyricsWord>): AnnotatedString =
        buildAnnotatedString {
            line.forEach { word ->
                val sung = timeMs >= word.endMs
                val current = timeMs in word.startMs..<word.endMs
                val color =
                    when {
                        current -> highlight
                        sung -> params.textColor
                        else -> params.textColor.copy(alpha = 0.45f)
                    }
                withStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = if (current) FontWeight.Black else weight,
                        fontFamily = fontFamily,
                    ),
                ) { append(word.text) }
                if (word.hasTrailingSpace) append(" ")
            }
        }

    fun measureLine(
        line: List<TimedLyricsWord>,
        fontSize: Float,
    ) = params.textMeasurer.measure(
        lineText(line),
        style =
            TextStyle(
                fontSize = fontSize.sp,
                lineHeight = (fontSize * 1.3f).sp,
                fontFamily = fontFamily,
                fontWeight = weight,
                textAlign = TextAlign.Center,
            ),
        constraints = Constraints(maxWidth = maxTextWidth.toInt()),
        density = density,
        layoutDirection = params.layoutDirection,
    )

    val fontSize = baseFontSize * unit
    val lineHeight = fontSize * 1.35f
    val totalHeight = lines.size * lineHeight
    val lyricsTop = headerHeight + (height - headerHeight - footerHeight - totalHeight) / 2f

    CanvasDrawScope().draw(density, params.layoutDirection, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
        val path =
            Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(0f)))
            }
        clipPath(path) {
            drawLyricsShareBackground(params)
            if (params.style.background == LyricsShareBackground.GLASS) {
                drawGlassCard(
                    Offset(padding * 0.6f, headerHeight * 0.7f),
                    Size(width - padding * 1.2f, height - headerHeight * 0.7f - footerHeight * 0.6f),
                    48f * unit,
                )
            }
            if (showHeader) {
                val artSide = 150f * unit
                val artTop = 64f * unit
                params.artwork?.let { art ->
                    val crop = minOf(art.width, art.height)
                    val clip =
                        Path().apply {
                            addRoundRect(
                                RoundRect(
                                    padding,
                                    artTop,
                                    padding + artSide,
                                    artTop + artSide,
                                    CornerRadius(24f * unit),
                                ),
                            )
                        }
                    clipPath(clip) {
                        drawImage(
                            art,
                            srcOffset = IntOffset((art.width - crop) / 2, (art.height - crop) / 2),
                            srcSize = IntSize(crop, crop),
                            dstOffset = IntOffset(padding.toInt(), artTop.toInt()),
                            dstSize = IntSize(artSide.toInt(), artSide.toInt()),
                        )
                    }
                }
                val textX = padding + artSide + 32f * unit
                val textWidth = width - textX - padding

                fun label(
                    text: String,
                    y: Float,
                    fontSizePx: Float,
                    color: Color,
                ) {
                    val layout =
                        params.textMeasurer.measure(
                            text,
                            style =
                                TextStyle(
                                    color = color,
                                    fontSize = fontSizePx.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = fontFamily,
                                    textAlign = TextAlign.Start,
                                ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            constraints = Constraints(maxWidth = textWidth.toInt()),
                            density = density,
                            layoutDirection = params.layoutDirection,
                        )
                    drawText(layout, topLeft = Offset(textX, y))
                }
                label(params.title, artTop + 12f * unit, 44f * unit, params.textColor)
                label(params.artist, artTop + 78f * unit, 34f * unit, params.textColor.copy(alpha = 0.7f))
            }
            lines.forEachIndexed { index, line ->
                val layout = measureLine(line, fontSize)
                val scale = (maxTextWidth / layout.size.width.toFloat()).coerceAtMost(1f)
                val drawWidth = layout.size.width * scale
                val x = (width - drawWidth) / 2f
                val y = lyricsTop + index * lineHeight
                translate(x, y) {
                    scale(scale, pivot = Offset.Zero) { drawText(layout) }
                }
            }
            val footerY = height - footerHeight + 28f * unit
            val footerLayout =
                params.textMeasurer.measure(
                    params.appName,
                    style =
                        TextStyle(
                            color = params.textColor.copy(alpha = 0.7f),
                            fontSize = (28f * unit).sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = fontFamily,
                        ),
                    density = density,
                    layoutDirection = params.layoutDirection,
                )
            drawCircle(
                params.textColor.copy(alpha = 0.7f),
                radius = 22f * unit,
                center = Offset(padding + 22f * unit, footerY + 18f * unit),
            )
            translate(padding + 4f * unit, footerY) {
                with(params.logo) {
                    draw(
                        Size(40f * unit, 40f * unit),
                        colorFilter = ColorFilter.tint(params.backgroundColor),
                    )
                }
            }
            drawText(footerLayout, topLeft = Offset(padding + 62f * unit, footerY + 2f * unit))
        }
    }
    return bitmap
}

/**
 * Builds the keyframes for [words]: one frame per word boundary, held until
 * the next boundary. The total length is capped so a long selection cannot
 * produce a huge export.
 */
fun buildLyricsVideoKeyframes(
    words: List<TimedLyricsWord>,
    params: LyricsVideoRenderParams,
): List<LyricsVideoKeyframe> {
    if (words.isEmpty()) return emptyList()
    val start = words.minOf { it.startMs }
    val end = minOf(words.maxOf { it.endMs }, start + LYRICS_VIDEO_MAX_DURATION_MS)
    if (end <= start) return emptyList()
    val boundaries =
        (words.flatMap { listOf(it.startMs, it.endMs) } + end)
            .filter { it in start..end }
            .distinct()
            .sorted()
            .take(LYRICS_VIDEO_MAX_FRAMES + 1)
    val keyframes = mutableListOf<LyricsVideoKeyframe>()
    boundaries.forEachIndexed { index, boundary ->
        val next = boundaries.getOrNull(index + 1) ?: return@forEachIndexed
        val duration = next - boundary
        if (duration < 100L) return@forEachIndexed
        val frame = renderLyricsVideoFrame(words, params, boundary + 1)
        keyframes += LyricsVideoKeyframe(frame, duration)
    }
    return keyframes
}

/** Static share image in the new styles and ratios, rendered as a fully-sung frame. */
fun renderLyricsShareImage(
    words: List<TimedLyricsWord>,
    params: LyricsVideoRenderParams,
): ImageBitmap = renderLyricsVideoFrame(words, params, Long.MAX_VALUE)

/** Maps the new background choice onto the existing image renderer. */
internal fun LyricsShareBackground.toImageBackground(): LyricsImageBackground =
    when (this) {
        LyricsShareBackground.GLASS -> LyricsImageBackground.GLASS
        LyricsShareBackground.PLAIN -> LyricsImageBackground.SOLID
        LyricsShareBackground.BLUR -> LyricsImageBackground.BLUR
        LyricsShareBackground.GRADIENT -> LyricsImageBackground.GRADIENT
    }
