/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Recap as a short story video: each ranking section (top tracks, artists,
// albums) becomes one 1080x1920 still frame, rendered with the same
// statistics image renderer as the shared image. The Android exporter shows
// each frame for a few seconds, so three sections make a 15 second story.

package com.metrolist.shared.ui.statistics

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Typography
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.metrolist.shared.constants.CarouselItemCornerRadius
import com.metrolist.shared.ui.screens.StatisticsItem
import kotlin.math.min
import kotlin.math.roundToInt

const val RECAP_STORY_WIDTH = 1080
const val RECAP_STORY_HEIGHT = 1920

/** One story frame per ranking section, in the order they should appear. */
internal fun recapStoryChapters(sections: List<Pair<String, List<StatisticsItem>>>): List<Pair<String, List<StatisticsItem>>> =
    sections.filter { it.second.isNotEmpty() }.take(3)

/**
 * Non-composable mirror of the statistics artwork shape helper: the story
 * frames are rendered from a coroutine (withContext in the share dialog),
 * not from a @Composable context, so the @Composable shape helpers cannot
 * be called here. The on-screen helper cycles through MaterialShapes
 * cookies, but those need toPolygonShape() — a @Composable that uses
 * remember — and the experimental Material3 Expressive API, so the story
 * frames use a plain circle instead, the same outline the cookie shapes
 * approximate.
 */
private fun recapArtworkShape(item: StatisticsItem): Shape =
    if (item.circularArtwork) {
        CircleShape
    } else {
        RoundedCornerShape(CarouselItemCornerRadius)
    }

internal fun renderRecapStoryFrames(
    appName: String,
    period: String,
    summary: String,
    plays: String,
    duration: String,
    playsLabel: String,
    timeLabel: String,
    chapters: List<Pair<String, List<StatisticsItem>>>,
    artwork: Map<String, ImageBitmap>,
    colors: StatisticsImageColors,
    typography: Typography,
    heroShape: Shape,
    textMeasurer: TextMeasurer,
    layoutDirection: LayoutDirection,
    logo: Painter? = null,
    logoShape: Shape? = null,
    footer: String = "",
): List<ImageBitmap> =
    chapters.map { (title, items) ->
        val chapterSections = listOf(title to items)
        val chapterArtworkShapes =
            listOf(items.take(3).map { item -> recapArtworkShape(item) })
        // segmentedGroupShape is @Composable (and animated); a static frame
        // uses its settled value: outer 20.dp corners on every side.
        val chapterSectionShapes = listOf(RoundedCornerShape(20.dp))
        val content =
            renderStatisticsImage(
                appName,
                title,
                period,
                summary,
                plays,
                duration,
                playsLabel,
                timeLabel,
                chapterSections,
                artwork,
                chapterArtworkShapes,
                colors,
                typography,
                heroShape,
                chapterSectionShapes,
                textMeasurer,
                layoutDirection,
                logo,
                logoShape,
                footer,
            )
        renderRecapStoryFrame(content, colors.background, Density(2f), layoutDirection)
    }

/** Centres a variable-height statistics image on a fixed 1080x1920 story canvas. */
internal fun renderRecapStoryFrame(
    content: ImageBitmap,
    background: Color,
    density: Density,
    layoutDirection: LayoutDirection,
): ImageBitmap {
    val bitmap = ImageBitmap(RECAP_STORY_WIDTH, RECAP_STORY_HEIGHT)
    CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(RECAP_STORY_WIDTH.toFloat(), RECAP_STORY_HEIGHT.toFloat())) {
        drawRect(background)
        val scale =
            min(
                1f,
                minOf(
                    RECAP_STORY_WIDTH.toFloat() / content.width,
                    RECAP_STORY_HEIGHT.toFloat() / content.height,
                ),
            )
        val dstWidth = (content.width * scale).roundToInt()
        val dstHeight = (content.height * scale).roundToInt()
        drawImage(
            content,
            dstOffset = IntOffset((RECAP_STORY_WIDTH - dstWidth) / 2, (RECAP_STORY_HEIGHT - dstHeight) / 2),
            dstSize = IntSize(dstWidth, dstHeight),
        )
    }
    return bitmap
}
