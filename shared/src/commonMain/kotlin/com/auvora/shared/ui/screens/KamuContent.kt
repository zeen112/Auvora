package com.auvora.shared.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.auvora.shared.auth.hasSupportedYouTubeAuthCookie
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.account
import com.auvora.shared.generated.resources.equalizer
import com.auvora.shared.generated.resources.history
import com.auvora.shared.generated.resources.kamu_auto_sync
import com.auvora.shared.generated.resources.kamu_auto_sync_desc
import com.auvora.shared.generated.resources.kamu_connected
import com.auvora.shared.generated.resources.kamu_listen_together_active
import com.auvora.shared.generated.resources.kamu_listen_together_none
import com.auvora.shared.generated.resources.kamu_manage
import com.auvora.shared.generated.resources.kamu_meetup
import com.auvora.shared.generated.resources.kamu_not_connected
import com.auvora.shared.generated.resources.kamu_recognize_music
import com.auvora.shared.generated.resources.kamu_recognize_music_desc
import com.auvora.shared.generated.resources.kamu_session_participants
import com.auvora.shared.generated.resources.kamu_sign_in
import com.auvora.shared.generated.resources.kamu_spotify
import com.auvora.shared.generated.resources.kamu_spotify_not_connected_desc
import com.auvora.shared.generated.resources.kamu_statistics_recap
import com.auvora.shared.generated.resources.kamu_switch_channel
import com.auvora.shared.generated.resources.kamu_title
import com.auvora.shared.generated.resources.kamu_youtube_music
import com.auvora.shared.generated.resources.kamu_youtube_not_signed_in
import com.auvora.shared.generated.resources.listen_together
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.components.AuvoraFlame
import com.auvora.shared.ui.components.ExpressiveSwitch
import com.auvora.shared.ui.components.images.AsyncImage
import com.auvora.shared.ui.icons.AuvoraIcons
import com.auvora.shared.ui.icons.AuvoraIconsBrand
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.GlassPanel
import com.auvora.shared.ui.theme.MdSpacing
import org.jetbrains.compose.resources.stringResource

/**
 * Ringkasan sesi Dengar Bersama yang sedang aktif, dibaca dari
 * [com.auvora.shared.listentogether.ListenTogetherManager] oleh pemanggil
 * (isInRoom / roomState). Tanpa ini, baris Dengar Bersama hanya menjadi
 * jalan masuk ke Titik Temu.
 */
data class ListenTogetherSessionInfo(
    val roomCode: String?,
    val isHost: Boolean,
    val participantCount: Int,
    val trackTitle: String?,
)

/**
 * Tab ke-4, "Kamu": akun, sinkron otomatis, dan jalan masuk ke Riwayat,
 * Statistik, Titik Temu, Dengar Bersama, Kenali musik, dan Ekualiser.
 * Semua status akun dibaca dari sesi yang sudah ada ([Settings.shared]);
 * masuk, keluar, dan ganti channel tinggal di pengelolaan akun yang dibuka
 * lewat [onManageYouTube] (AccountMenu yang sudah ada).
 */
@Composable
fun KamuScreen(
    onOpenHistory: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenListenTogether: () -> Unit,
    onOpenRecognition: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onManageYouTube: () -> Unit,
    onManageSpotify: () -> Unit,
    listenTogetherSession: ListenTogetherSessionInfo? = null,
) {
    val youTubeSignedIn = hasSupportedYouTubeAuthCookie(Settings.shared.innerTubeCookie)
    val youTubeName = Settings.shared.accountName.takeIf { it.isNotBlank() }
    val youTubeHandle = Settings.shared.accountChannelHandle.takeIf { it.isNotBlank() }
    val youTubeEmail = Settings.shared.accountEmail.takeIf { it.isNotBlank() }
    val youTubeThumbnail = Settings.shared.accountThumbnail.takeIf { it.isNotBlank() }
    val spotifyConnected = Settings.shared.spotifySession.isNotBlank()
    val autoSync = Settings.shared.ytmSync

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = MdSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
    ) {
        Spacer(Modifier.height(MdSpacing.xs))
        Text(
            stringResource(Res.string.kamu_title),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.semantics { heading() }.padding(horizontal = MdSpacing.xxs),
        )
        Text(
            stringResource(Res.string.account),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = MdSpacing.xxs, top = MdSpacing.xs),
        )
        AccountCard(
            icon = {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF0000).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AuvoraIconsBrand.Youtube,
                        contentDescription = null,
                        tint = Color(0xFFFF0000),
                        modifier = Modifier.size(26.dp),
                    )
                }
            },
            title = stringResource(Res.string.kamu_youtube_music),
            statusConnected = youTubeSignedIn,
            name = youTubeName,
            subtitle =
                youTubeHandle ?: youTubeEmail
                    ?: if (youTubeSignedIn) null else stringResource(Res.string.kamu_youtube_not_signed_in),
            thumbnailUrl = youTubeThumbnail,
            onManage = onManageYouTube,
        )
        // Jalan masuk akun YouTube: masuk / ganti channel dikerjakan di
        // AccountMenu yang dibuka tombol Kelola di atas.
        Row(Modifier.fillMaxWidth().padding(horizontal = MdSpacing.xxs), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onManageYouTube, shapes = ButtonDefaults.shapes()) {
                Text(
                    stringResource(
                        if (youTubeSignedIn) Res.string.kamu_switch_channel else Res.string.kamu_sign_in,
                    ),
                )
            }
        }
        AccountCard(
            icon = {
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1DB954).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        AuvoraIcons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = Color(0xFF1DB954),
                        modifier = Modifier.size(26.dp),
                    )
                }
            },
            title = stringResource(Res.string.kamu_spotify),
            statusConnected = spotifyConnected,
            name = null,
            subtitle = if (spotifyConnected) null else stringResource(Res.string.kamu_spotify_not_connected_desc),
            thumbnailUrl = null,
            onManage = onManageSpotify,
        )
        GlassPanel(shape = AuvoraShapes.card) {
            Row(
                Modifier.fillMaxWidth().padding(MdSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
            ) {
                Icon(
                    AuvoraIcons.Outlined.Sync,
                    contentDescription = null,
                    tint = AuvoraDesign.Accent,
                    modifier = Modifier.size(24.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.kamu_auto_sync),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        stringResource(Res.string.kamu_auto_sync_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSwitch(
                    checked = autoSync,
                    onCheckedChange = { Settings.shared.ytmSync = it },
                )
            }
        }
        GlassPanel(shape = AuvoraShapes.card) {
            Column(Modifier.fillMaxWidth().padding(vertical = MdSpacing.xxs)) {
                KamuMenuRow(
                    icon = AuvoraIcons.Outlined.History,
                    label = stringResource(Res.string.history),
                    subtitle = null,
                    onClick = onOpenHistory,
                )
                KamuMenuDivider()
                KamuMenuRow(
                    icon = AuvoraIcons.Outlined.BarChart,
                    label = stringResource(Res.string.kamu_statistics_recap),
                    subtitle = null,
                    onClick = onOpenStatistics,
                )
                KamuMenuDivider()
                KamuMenuRow(
                    icon = AuvoraIcons.Outlined.Group,
                    label = stringResource(Res.string.kamu_meetup),
                    subtitle = null,
                    onClick = onOpenListenTogether,
                )
                KamuMenuDivider()
                KamuMenuRow(
                    icon = AuvoraIcons.Outlined.Headphones,
                    label = stringResource(Res.string.listen_together),
                    subtitle =
                        if (listenTogetherSession != null) {
                            val code = listenTogetherSession.roomCode
                            val participants =
                                stringResource(
                                    Res.string.kamu_session_participants,
                                    listenTogetherSession.participantCount,
                                )
                            listOfNotNull(
                                stringResource(Res.string.kamu_listen_together_active),
                                code,
                                participants,
                                listenTogetherSession.trackTitle,
                            ).joinToString(" · ")
                        } else {
                            stringResource(Res.string.kamu_listen_together_none)
                        },
                    onClick = onOpenListenTogether,
                    showActiveDot = listenTogetherSession != null,
                )
                KamuMenuDivider()
                KamuMenuRow(
                    icon = AuvoraIcons.Rounded.Mic,
                    label = stringResource(Res.string.kamu_recognize_music),
                    subtitle = stringResource(Res.string.kamu_recognize_music_desc),
                    onClick = onOpenRecognition,
                )
                KamuMenuDivider()
                KamuMenuRow(
                    icon = AuvoraIcons.Outlined.Equalizer,
                    label = stringResource(Res.string.equalizer),
                    subtitle = null,
                    onClick = onOpenEqualizer,
                )
            }
        }
        Spacer(Modifier.height(MdSpacing.lg))
    }
}

@Composable
private fun AccountCard(
    icon: @Composable () -> Unit,
    title: String,
    statusConnected: Boolean,
    name: String?,
    subtitle: String?,
    thumbnailUrl: String?,
    onManage: () -> Unit,
) {
    GlassPanel(shape = AuvoraShapes.card) {
        Column(Modifier.fillMaxWidth().padding(MdSpacing.sm), verticalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm)) {
                if (thumbnailUrl != null) {
                    AsyncImage(
                        thumbnailUrl,
                        Modifier.size(48.dp).clip(CircleShape),
                    )
                } else {
                    icon()
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (name != null) {
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                StatusBadge(connected = statusConnected)
            }
            FilledTonalButton(
                onClick = onManage,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.kamu_manage))
            }
        }
    }
}

@Composable
private fun StatusBadge(connected: Boolean) {
    val color = if (connected) Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier =
            Modifier
                .clip(AuvoraShapes.pill)
                .background(color.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(
            stringResource(if (connected) Res.string.kamu_connected else Res.string.kamu_not_connected),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
private fun KamuMenuRow(
    icon: ImageVector,
    label: String,
    subtitle: String?,
    onClick: () -> Unit,
    showActiveDot: Boolean = false,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.sm),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = AuvoraDesign.Accent,
            modifier = Modifier.size(24.dp),
        )
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (showActiveDot) {
                    // Api kecil: ada sesi Dengar Bersama yang sedang aktif.
                    AuvoraFlame(Modifier.size(18.dp))
                }
            }
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            AuvoraIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun KamuMenuDivider() {
    HorizontalDivider(Modifier.padding(horizontal = MdSpacing.sm), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
}
