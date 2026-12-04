/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.dynamicisland

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.dynamic_island_permission_denied
import com.metrolist.shared.generated.resources.dynamic_island_permission_message
import com.metrolist.shared.generated.resources.dynamic_island_permission_open
import com.metrolist.shared.generated.resources.dynamic_island_permission_title
import com.metrolist.shared.generated.resources.dynamic_island_turn_off
import com.metrolist.shared.settings.Settings as SharedSettings
import org.jetbrains.compose.resources.stringResource

/** Whether the system lets this app draw over other apps. */
fun hasDynamicIslandPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

private fun overlayPermissionIntent(context: Context): Intent =
    Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        "package:${context.packageName}".toUri(),
    ).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }

fun startDynamicIsland(context: Context) {
    context.startService(Intent(context, DynamicIslandService::class.java))
}

fun stopDynamicIsland(context: Context) {
    context.stopService(Intent(context, DynamicIslandService::class.java))
}

/**
 * Observes [SharedSettings.dynamicIslandEnabled] and owns the overlay
 * permission flow. The permission is only ever requested after the user
 * turns the toggle on in Settings, and only after this dialog explains why:
 * nothing is requested silently. If the user declines in the system
 * settings, the dialog comes back with the denial explained and the toggle
 * can be switched off from here.
 */
@Composable
fun DynamicIslandPermissionGate() {
    val enabled = SharedSettings.shared.dynamicIslandEnabled
    val context = LocalContext.current
    var showRationale by remember { mutableStateOf(false) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (hasDynamicIslandPermission(context)) {
                permissionDenied = false
                startDynamicIsland(context)
            } else {
                permissionDenied = true
                showRationale = true
            }
        }

    LaunchedEffect(enabled) {
        if (!enabled) {
            stopDynamicIsland(context)
            showRationale = false
            permissionDenied = false
            return@LaunchedEffect
        }
        if (hasDynamicIslandPermission(context)) {
            startDynamicIsland(context)
        } else {
            showRationale = true
        }
    }

    if (showRationale) {
        AlertDialog(
            onDismissRequest = {
                showRationale = false
                SharedSettings.shared.dynamicIslandEnabled = false
            },
            title = { Text(stringResource(Res.string.dynamic_island_permission_title)) },
            text = {
                Text(
                    stringResource(
                        if (permissionDenied) {
                            Res.string.dynamic_island_permission_denied
                        } else {
                            Res.string.dynamic_island_permission_message
                        },
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRationale = false
                        permissionLauncher.launch(overlayPermissionIntent(context))
                    },
                ) {
                    Text(stringResource(Res.string.dynamic_island_permission_open))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showRationale = false
                        SharedSettings.shared.dynamicIslandEnabled = false
                    },
                ) {
                    Text(stringResource(Res.string.dynamic_island_turn_off))
                }
            },
        )
    }
}
