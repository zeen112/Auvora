/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: song poster. Up to five songs on floating glass cards over a
// photo. Static image only for now: automatic background removal needs an
// on-device segmentation model and is not implemented yet, so the photo is
// shown full-bleed behind a dark scrim instead of being cut out.

package com.metrolist.shared.ui.components.poster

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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp

const val SONG_POSTER_MAX_SONGS = 5
const val SONG_POSTER_WIDTH = 1080
const val SONG_POSTER_HEIGHT = 1350

/** One song on the poster; [thumbnailUrl] is loaded by the dialog. */
data class PosterSongInput(
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
)

data class PosterSong(
    val title: String,
    val artist: String,
    val artwork: ImageBitmap?,
)

fun renderSongPoster(
    songs: List<PosterSong>,
    photo: ImageBitmap?,
    appName: String,
    heading: String,
    textMeasurer: TextMeasurer,
    logo: Painter,
    layoutDirection: LayoutDirection,
): ImageBitmap {
    val shown = songs.take(SONG_POSTER_MAX_SONGS)
    val width = SONG_POSTER_WIDTH
    val height = SONG_POSTER_HEIGHT
    val bitmap = ImageBitmap(width, height)
    val density = Density(1f, fontScale = 1f)
    val padding = 72f
    val cardHeight = 176f
    val cardGap = 28f
    val cardsTop = 300f
    CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(width.toFloat(), height.toFloat())) {
        if (photo != null) {
            val crop = minOf(photo.width, photo.height)
            drawImage(
                photo,
                srcOffset = IntOffset((photo.width - crop) / 2, (photo.height - crop) / 2),
                srcSize = IntSize(crop, crop),
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(width, height),
            )
            drawRect(Color.Black.copy(alpha = 0.55f))
        } else {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1B1B2F), Color(0xFF0E0E18))))
        }

        fun label(
            text: String,
            x: Float,
            y: Float,
            fontSize: Float,
            color: Color,
            maxWidth: Float,
            weight: FontWeight = FontWeight.Bold,
        ) {
            val layout =
                textMeasurer.measure(
                    text,
                    style =
                        TextStyle(
                            color = color,
                            fontSize = fontSize.sp,
                            fontWeight = weight,
                            textAlign = TextAlign.Start,
                        ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = maxWidth.toInt()),
                    density = density,
                    layoutDirection = layoutDirection,
                )
            drawText(layout, topLeft = Offset(x, y))
        }
        label(appName, padding, 84f, 44f, Color.White, width - 2 * padding)
        label(heading, padding, 150f, 34f, Color.White.copy(alpha = 0.7f), width - 2 * padding, FontWeight.Medium)
        shown.forEachIndexed { index, song ->
            val xOffset = if (index % 2 == 0) 0f else 56f
            val top = cardsTop + index * (cardHeight + cardGap)
            val left = padding + xOffset
            val cardWidth = width - 2 * padding - 56f
            drawRoundRect(
                Color.White.copy(alpha = 0.14f),
                topLeft = Offset(left, top),
                size = Size(cardWidth, cardHeight),
                cornerRadius = CornerRadius(32f),
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.4f),
                topLeft = Offset(left, top),
                size = Size(cardWidth, cardHeight),
                cornerRadius = CornerRadius(32f),
                style = Stroke(width = 2f),
            )
            val artSide = 132f
            val artLeft = left + 22f
            val artTop = top + 22f
            song.artwork?.let { art ->
                val crop = minOf(art.width, art.height)
                val clip =
                    Path().apply {
                        addRoundRect(
                            RoundRect(
                                artLeft,
                                artTop,
                                artLeft + artSide,
                                artTop + artSide,
                                CornerRadius(20f),
                            ),
                        )
                    }
                clipPath(clip) {
                    drawImage(
                        art,
                        srcOffset = IntOffset((art.width - crop) / 2, (art.height - crop) / 2),
                        srcSize = IntSize(crop, crop),
                        dstOffset = IntOffset(artLeft.toInt(), artTop.toInt()),
                        dstSize = IntSize(artSide.toInt(), artSide.toInt()),
                    )
                }
            }
            val textX = artLeft + artSide + 24f
            val textWidth = left + cardWidth - 24f - textX
            label("${index + 1}.", textX, top + 26f, 30f, Color.White.copy(alpha = 0.6f), 60f)
            label(song.title, textX + 56f, top + 22f, 40f, Color.White, textWidth - 56f)
            label(song.artist, textX + 56f, top + 82f, 32f, Color.White.copy(alpha = 0.7f), textWidth - 56f, FontWeight.Medium)
        }
        val footerY = height - 120f
        drawCircle(Color.White.copy(alpha = 0.7f), radius = 22f, center = Offset(padding + 22f, footerY + 18f))
        translate(padding + 4f, footerY) {
            with(logo) {
                draw(Size(40f, 40f), colorFilter = ColorFilter.tint(Color(0xFF0E0E18)))
            }
        }
        label(appName, padding + 62f, footerY + 2f, 28f, Color.White.copy(alpha = 0.7f), width - padding - 62f)
    }
    return bitmap
}
