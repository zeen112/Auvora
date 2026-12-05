package com.auvora.shared.ui.utils

import com.auvora.shared.crash.FileCrashStore
import com.auvora.shared.utils.XdgUtils
import java.io.File

internal actual suspend fun diagnosticDeviceInfo(): DiagnosticDeviceInfo =
    DiagnosticDeviceInfo(
        platform = System.getProperty("os.name"),
        version = System.getProperty("os.version"),
        device = System.getProperty("os.arch"),
        crashes = runCatching { FileCrashStore(File(XdgUtils.getXdgDataHome(), "metrolist/crashes")).count() }.getOrNull(),
    )
