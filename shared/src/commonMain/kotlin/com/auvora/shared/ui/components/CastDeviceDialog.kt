package com.auvora.shared.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auvora.shared.cast.CastDevice
import com.auvora.shared.cast.CastError
import com.auvora.shared.cast.CastProtocol
import com.auvora.shared.cast.CastState
import com.auvora.shared.deviceconnect.DcSyncState
import com.auvora.shared.deviceconnect.DeviceConnectManager
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.cast_connection_failed
import com.auvora.shared.generated.resources.cast_discovery_failed
import com.auvora.shared.generated.resources.cast_no_media
import com.auvora.shared.generated.resources.cast_playback_failed
import com.auvora.shared.generated.resources.cast_stream_port_unavailable
import com.auvora.shared.generated.resources.cast_stream_unreachable
import com.auvora.shared.generated.resources.cast_unsupported_stream
import com.auvora.shared.generated.resources.dlna
import com.auvora.shared.generated.resources.fcast
import com.auvora.shared.generated.resources.google_cast
import com.auvora.shared.generated.resources.sonos
import com.auvora.shared.settings.Settings
import com.auvora.shared.ui.theme.AuvoraGlassVariant
import com.auvora.shared.ui.theme.AuvoraShapes
import com.auvora.shared.ui.theme.GlassPanel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun CastDeviceDialog(
    devices: List<CastDevice>,
    state: CastState,
    onDismiss: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onDeviceClick: (CastDevice) -> Unit,
    onDisconnect: () -> Unit,
    deviceState: DeviceConnectManager.State? = null,
    syncState: DcSyncState = DcSyncState(),
    onEnableDeviceConnect: (() -> Unit)? = null,
    onTransferTo: (String) -> Unit = {},
) {
    if (!Settings.shared.castEnabled) return
    val visible by LocalVisualWorkActive.current.collectAsState()
    DisposableEffect(visible) {
        if (visible) onStartDiscovery()
        onDispose(onStopDiscovery)
    }
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 480.dp),
    ) {
        // Dialog cast/perangkat: satu lempeng kaca FROSTED radius dialog 24dp.
        GlassPanel(
            shape = AuvoraShapes.dialog,
            variant = AuvoraGlassVariant.FROSTED,
        ) {
            ConnectedDevicesContent(
                devices = devices,
                castState = state,
                onDeviceClick = onDeviceClick,
                onDisconnectCast = onDisconnect,
                onClose = onDismiss,
                deviceState = deviceState,
                syncState = syncState,
                onEnableDeviceConnect = onEnableDeviceConnect,
                onTransferTo = onTransferTo,
                modifier = Modifier.heightIn(max = 640.dp),
            )
        }
    }
}

@Composable
internal fun protocolName(protocol: CastProtocol): String =
    stringResource(
        when (protocol) {
            CastProtocol.FCAST -> Res.string.fcast
            CastProtocol.GOOGLE_CAST -> Res.string.google_cast
            CastProtocol.DLNA -> Res.string.dlna
            CastProtocol.SONOS -> Res.string.sonos
        },
    )

internal val CastError.stringResource: StringResource
    get() =
        when (this) {
            CastError.DISCOVERY_FAILED -> Res.string.cast_discovery_failed
            CastError.NO_MEDIA -> Res.string.cast_no_media
            CastError.UNSUPPORTED_STREAM -> Res.string.cast_unsupported_stream
            CastError.CONNECTION_FAILED -> Res.string.cast_connection_failed
            CastError.PLAYBACK_FAILED -> Res.string.cast_playback_failed
            CastError.STREAM_PORT_UNAVAILABLE -> Res.string.cast_stream_port_unavailable
            CastError.STREAM_UNREACHABLE -> Res.string.cast_stream_unreachable
        }
