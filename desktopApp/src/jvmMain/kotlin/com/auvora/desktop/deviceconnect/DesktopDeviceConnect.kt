package com.auvora.desktop.deviceconnect

import com.auvora.shared.deviceconnect.DeviceConnectDeviceType
import com.auvora.shared.deviceconnect.DeviceConnectManager

object DesktopDeviceConnect {
    val manager = DeviceConnectManager(localDeviceType = DeviceConnectDeviceType.DESKTOP)
}
