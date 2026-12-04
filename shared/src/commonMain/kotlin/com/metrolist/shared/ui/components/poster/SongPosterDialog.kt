/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: song poster dialog. Loads the songs' artwork, renders the poster
// (first artwork doubles as the background photo; picking a photo from the
// device is not wired yet) and hands the image to the platform share
// action. No background removal: that needs an on-device segmentation
// model and is explicitly out of scope for this version.

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.metrolist.shared.ui.components.poster

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_name
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.logo
import com.metrolist.shared.generated.resources.preview
import com.metrolist.shared.generated.resources.song_poster
import com.metrolist.shared.generated.resources.song_poster_description
import com.metrolist.shared.generated.resources.song_poster_failed
import com.metrolist.shared.generated.resources.song_poster_share
import com.metrolist.shared.generated.resources.song_poster_top_songs
import com.metrolist.shared.ui.components.ContainedLoadingIndicator
import com.metrolist.shared.ui.components.Dialog
import com.metrolist.shared.ui.utils.toImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SongPosterDialog(
    songs: List<PosterSongInput>,
    onExport: suspend (ImageBitmap) -> Boolean,
    onDismiss: () -> Unit,
) {
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var loading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val context = LocalPlatformContext.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val logo = painterResource(Res.drawable.logo)
    val appName = stringResource(Res.string.app_name)
    val heading = stringResource(Res.string.song_poster_top_songs)
    val direction = LocalLayoutDirection.current

    LaunchedEffect(songs) {
        try {
            val loaded =
                songs.take(SONG_POSTER_MAX_SONGS).map { song ->
                    val image =
                        song.thumbnailUrl?.let { url ->
                            runCatching {
                                SingletonImageLoader
                                    .get(context)
                                    .execute(
                                        ImageRequest
                                            .Builder(context)
                                            .data(url)
                                            .size(512)
                                            .build(),
                                    ).image
                                    ?.toImageBitmap()
                            }.getOrNull()
                        }
                    PosterSong(song.title, song.artist, image)
                }
            val photo = loaded.firstOrNull { it.artwork != null }?.artwork
            bitmap =
                withContext(Dispatchers.Default) {
                    renderSongPoster(loaded, photo, appName, heading, measurer, logo, direction)
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    Dialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = !busy, dismissOnClickOutside = !busy),
    ) {
        Surface(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.song_poster), style = MaterialTheme.typography.headlineSmall)
                Text(stringResource(Res.string.song_poster_description), style = MaterialTheme.typography.bodySmall)
                Box(Modifier.fillMaxWidth().aspectRatio(1080f / 1350f), contentAlignment = Alignment.Center) {
                    bitmap?.let { Image(it, stringResource(Res.string.preview), Modifier.fillMaxSize()) }
                    if (loading) ContainedLoadingIndicator()
                }
                if (failed) Text(stringResource(Res.string.song_poster_failed), color = MaterialTheme.colorScheme.error)
                if (busy) LoadingIndicator(Modifier.size(24.dp))
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(Res.string.cancel)) }
                    Button(
                        enabled = bitmap != null && !busy,
                        onClick = {
                            val image = bitmap ?: return@Button
                            busy = true
                            scope.launch {
                                try {
                                    if (onExport(image)) onDismiss()
                                } catch (_: Exception) {
                                    failed = true
                                } finally {
                                    busy = false
                                }
                            }
                        },
                    ) { Text(stringResource(Res.string.song_poster_share)) }
                }
            }
        }
    }
}
