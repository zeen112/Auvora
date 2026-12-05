/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.auvora.android.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.colorResource
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.WindowCompat
import com.auvora.android.extensions.findActivity
import com.auvora.android.utils.isAndroidTv
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.ThemeStyle
import com.auvora.shared.ui.LocalIsTv
import com.auvora.shared.ui.components.FocusOutlineProvider
import com.auvora.shared.ui.haptics.AuvoraHapticsProvider
import com.auvora.shared.ui.theme.AuvoraDesign
import com.auvora.shared.ui.theme.AuvoraMaterialShapes
import com.auvora.shared.ui.theme.DefaultThemeColor
import com.auvora.shared.ui.theme.LocalThemeStyle
import com.auvora.shared.ui.theme.ThemeColorExtractor
import com.auvora.shared.ui.theme.animateColorScheme
import com.auvora.shared.ui.theme.liquidGlass
import com.auvora.shared.ui.theme.orIfIllegible
import com.auvora.shared.ui.theme.pureBlack
import com.auvora.shared.ui.theme.shouldUseSystemDynamicColors
import com.auvora.shared.ui.theme.themeColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AuvoraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    pureBlack: Boolean = false,
    themeColor: Color = DefaultThemeColor,
    themeColorFromArtwork: Boolean = false,
    dynamicColor: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    // Gates the glass transform: when off, the plain Auvalys palette is used
    // even with the LIQUID_GLASS style selected.
    liquidGlassEnabled: Boolean = Settings.shared.liquidGlassEnabled,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lightStatusBars = SystemBarAppearance.playerLightStatusBars ?: (!darkTheme && SystemBarAppearance.imageOwners == 0)
    SideEffect {
        context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightStatusBars
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    val isTv = remember(context) { context.isAndroidTv() }
    val paletteStyle = Settings.shared.themePaletteStyle

    val useSystemDynamicColor = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val contrast = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) rememberSystemContrast(context) else 0f

    val baseColorScheme =
        if (useSystemDynamicColor) {
            val configuration = LocalConfiguration.current
            val wallpaperSeed = colorResource(android.R.color.system_accent1_500)
            remember(context, configuration, darkTheme, contrast, paletteStyle, wallpaperSeed) {
                val generated = { themeColorScheme(wallpaperSeed, darkTheme, paletteStyle, contrast.toDouble()) }
                if (shouldUseSystemDynamicColors(paletteStyle, wallpaperSeed)) {
                    systemDynamicColorScheme(context, darkTheme).orIfIllegible(darkTheme) {
                        Timber.w("System dynamic colors are illegible on %s; generating from the wallpaper seed", Build.MANUFACTURER)
                        generated()
                    }
                } else {
                    generated()
                }
            }
        } else {
            val generateScheme = {
                themeColorScheme(
                    themeColor,
                    darkTheme,
                    paletteStyle,
                    contrast.toDouble(),
                    seedFromArtwork = themeColorFromArtwork,
                )
            }
            key(darkTheme, contrast) {
                val initial =
                    remember(themeColorFromArtwork) { (themeColor to themeColorFromArtwork to paletteStyle) to generateScheme() }
                val scheme by produceState(
                    initialValue = initial.second,
                    key1 = themeColor,
                    key2 = paletteStyle,
                    key3 = themeColorFromArtwork,
                ) {
                    value =
                        if (initial.first == (themeColor to themeColorFromArtwork to paletteStyle)) {
                            initial.second
                        } else {
                            withContext(Dispatchers.Default) { generateScheme() }
                        }
                }
                scheme
            }
        }

    // LIQUID_GLASS keeps the same artwork/system seed as Material You and only
    // turns the container surfaces into glass; MATERIAL_YOU is unchanged.
    val themeStyle = Settings.shared.themeStyle
    val colorScheme =
        remember(baseColorScheme, pureBlack, darkTheme, themeStyle, liquidGlassEnabled) {
            val scheme =
                if (darkTheme && pureBlack) {
                    baseColorScheme.pureBlack()
                } else {
                    baseColorScheme
                }
            if (liquidGlassEnabled && themeStyle == ThemeStyle.LIQUID_GLASS) {
                scheme.liquidGlass().copy(
                    background = AuvoraDesign.SmokeBackground,
                    surface = AuvoraDesign.SmokeBackground,
                )
            } else {
                scheme
            }
        }

    val motionScheme = remember { MotionScheme.expressive() }
    val animatedColorScheme = animateColorScheme(colorScheme, motionScheme)
    val background = colorScheme.surface.toArgb()
    DisposableEffect(context, background) {
        context.findActivity()?.window?.setBackgroundDrawable(background.toDrawable())
        onDispose { }
    }

    MaterialExpressiveTheme(
        colorScheme = animatedColorScheme,
        typography = getAppTypography(),
        shapes = AuvoraMaterialShapes,
        motionScheme = motionScheme,
    ) {
        CompositionLocalProvider(LocalIsTv provides isTv, LocalThemeStyle provides themeStyle) {
            AuvoraHapticsProvider {
                FocusOutlineProvider(enabled = isTv, content = content)
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
@Composable
private fun rememberSystemContrast(context: Context): Float {
    val modeManager = remember(context) { context.getSystemService(UiModeManager::class.java) }
    var contrast by remember(modeManager) { mutableFloatStateOf(modeManager.contrast) }
    DisposableEffect(modeManager) {
        val listener = UiModeManager.ContrastChangeListener { contrast = it }
        modeManager.addContrastChangeListener(context.mainExecutor, listener)
        contrast = modeManager.contrast
        onDispose { modeManager.removeContrastChangeListener(listener) }
    }
    return contrast
}

fun Bitmap.extractThemeColor(): Color = ThemeColorExtractor().extractSeedColor(this)

internal object SystemBarAppearance {
    var imageOwners by mutableIntStateOf(0)
    var playerLightStatusBars by mutableStateOf<Boolean?>(null)
}
