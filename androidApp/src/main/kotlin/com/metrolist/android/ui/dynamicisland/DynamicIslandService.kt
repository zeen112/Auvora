/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.ui.dynamicisland

import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewTreeLifecycleOwner
import com.metrolist.android.MainActivity
import com.metrolist.android.playback.PlayerConnection
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import com.metrolist.shared.settings.Settings as SharedSettings

/**
 * Auvora Phase 4: Dynamic Island floating player.
 *
 * A [WindowManager] overlay ([WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY])
 * hosting the Compose island. It only starts when the user enabled Dynamic
 * Island in Settings and granted the "Display over other apps" permission;
 * without the permission the service stops itself immediately and the
 * feature stays off.
 *
 * Compose in a service window needs a lifecycle owner, so this service
 * owns a [LifecycleRegistry] and exposes it to the [ComposeView]. The island
 * keeps no saveable state, so no SavedStateRegistryOwner is provided. This
 * has not been verified on a real device yet: overlay behaviour varies by
 * vendor (some ROMs kill background services aggressively or block the
 * overlay entirely).
 */
class DynamicIslandService :
    Service(),
    LifecycleOwner,
    KoinComponent {
    private val playerConnection: PlayerConnection by inject()

    private val lifecycleRegistry = LifecycleRegistry(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private var windowManager: WindowManager? = null
    private var islandView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (!SharedSettings.shared.dynamicIslandEnabled || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        val density = resources.displayMetrics.density
        // TYPE_APPLICATION_OVERLAY needs API 26; the app still supports API 24.
        val overlayType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT,
            )
        params.apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (24 * density).toInt()
        }
        val view =
            ComposeView(this).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                ViewTreeLifecycleOwner.set(this, this@DynamicIslandService)
                setContent {
                    DynamicIslandView(
                        playerConnection = playerConnection,
                        onMove = { offset ->
                            // layoutParams here would resolve to this ComposeView's
                            // ViewGroup.LayoutParams (no x/y); the overlay position
                            // lives on the service's WindowManager.LayoutParams.
                            val current = this@DynamicIslandService.layoutParams ?: return@DynamicIslandView
                            current.x += offset.x.toInt()
                            current.y += offset.y.toInt()
                            islandView?.let { windowManager?.updateViewLayout(it, current) }
                        },
                        onOpenPlayer = { openPlayer() },
                        onClose = { close() },
                    )
                }
            }
        windowManager = getSystemService(WindowManager::class.java)
        windowManager?.addView(view, params)
        islandView = view
        layoutParams = params
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int = START_STICKY

    override fun onDestroy() {
        islandView?.let { runCatching { windowManager?.removeView(it) } }
        islandView = null
        layoutParams = null
        windowManager = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun openPlayer() {
        val intent =
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
        startActivity(intent)
    }

    private fun close() {
        SharedSettings.shared.dynamicIslandEnabled = false
        stopSelf()
    }
}
