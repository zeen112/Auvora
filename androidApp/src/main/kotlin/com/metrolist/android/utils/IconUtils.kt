/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.android.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.metrolist.android.R
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.app_icon_aurum_dark
import com.metrolist.shared.generated.resources.app_icon_aurum_light
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_01
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_02
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_03
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_04
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_05
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_06
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_07
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_08
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_09
import com.metrolist.shared.generated.resources.app_icon_auvora_alt_10
import com.metrolist.shared.generated.resources.app_icon_auvora_aurora
import com.metrolist.shared.generated.resources.app_icon_auvora_glass
import com.metrolist.shared.generated.resources.app_icon_auvora_gold
import com.metrolist.shared.generated.resources.app_icon_auvora_light
import com.metrolist.shared.generated.resources.app_icon_auvora_midnight
import com.metrolist.shared.generated.resources.app_icon_auvora_mint
import com.metrolist.shared.generated.resources.app_icon_auvora_mono
import com.metrolist.shared.generated.resources.app_icon_auvora_neon
import com.metrolist.shared.generated.resources.app_icon_auvora_ocean
import com.metrolist.shared.generated.resources.app_icon_auvora_sunset
import com.metrolist.shared.generated.resources.app_icon_gradient_dark
import com.metrolist.shared.generated.resources.app_icon_gradient_light
import com.metrolist.shared.generated.resources.app_icon_haze_dark
import com.metrolist.shared.generated.resources.app_icon_haze_light
import com.metrolist.shared.generated.resources.app_icon_leap_dark
import com.metrolist.shared.generated.resources.app_icon_leap_light
import com.metrolist.shared.generated.resources.app_icon_metromallow
import com.metrolist.shared.generated.resources.app_icon_original
import com.metrolist.shared.generated.resources.app_icon_pride_aurora
import com.metrolist.shared.generated.resources.app_icon_pride_spectrum
import com.metrolist.shared.generated.resources.app_icon_static
import com.metrolist.shared.generated.resources.app_icon_train_black
import com.metrolist.shared.generated.resources.app_icon_train_white
import com.metrolist.shared.generated.resources.app_icon_zenith_dark
import com.metrolist.shared.generated.resources.app_icon_zenith_light
import com.metrolist.shared.settings.Settings
import org.jetbrains.compose.resources.StringResource

private const val MANIFEST_PACKAGE = "com.metrolist.android"
private val LEGACY_ALIAS_NAMES = listOf("MainActivityDefault", "MainActivityDynamic", "MainActivityDynamicBg")

enum class AppIcon(
    val aliasName: String,
    val labelRes: StringResource,
    @DrawableRes val previewRes: Int,
    @DrawableRes val previewBackgroundRes: Int? = null,
    val enabledByDefault: Boolean = false,
) {
    ORIGINAL(
        aliasName = "MainActivityOriginal",
        labelRes = Res.string.app_icon_original,
        previewRes = R.drawable.app_icon_auvora_main_full,
        enabledByDefault = true,
    ),
    AUVORA_GLASS(
        aliasName = "MainActivityAuvoraGlass",
        labelRes = Res.string.app_icon_auvora_glass,
        previewRes = R.drawable.app_icon_auvora_glass_full,
    ),
    AUVORA_LIGHT(
        aliasName = "MainActivityAuvoraLight",
        labelRes = Res.string.app_icon_auvora_light,
        previewRes = R.drawable.app_icon_auvora_light_full,
    ),
    AUVORA_AURORA(
        aliasName = "MainActivityAuvoraAurora",
        labelRes = Res.string.app_icon_auvora_aurora,
        previewRes = R.drawable.app_icon_auvora_aurora_full,
    ),
    AUVORA_GOLD(
        aliasName = "MainActivityAuvoraGold",
        labelRes = Res.string.app_icon_auvora_gold,
        previewRes = R.drawable.app_icon_auvora_gold_full,
    ),
    AUVORA_NEON(
        aliasName = "MainActivityAuvoraNeon",
        labelRes = Res.string.app_icon_auvora_neon,
        previewRes = R.drawable.app_icon_auvora_neon_full,
    ),
    AUVORA_SUNSET(
        aliasName = "MainActivityAuvoraSunset",
        labelRes = Res.string.app_icon_auvora_sunset,
        previewRes = R.drawable.app_icon_auvora_sunset_full,
    ),
    AUVORA_OCEAN(
        aliasName = "MainActivityAuvoraOcean",
        labelRes = Res.string.app_icon_auvora_ocean,
        previewRes = R.drawable.app_icon_auvora_ocean_full,
    ),
    AUVORA_MINT(
        aliasName = "MainActivityAuvoraMint",
        labelRes = Res.string.app_icon_auvora_mint,
        previewRes = R.drawable.app_icon_auvora_mint_full,
    ),
    AUVORA_MONO(
        aliasName = "MainActivityAuvoraMono",
        labelRes = Res.string.app_icon_auvora_mono,
        previewRes = R.drawable.app_icon_auvora_mono_full,
    ),
    AUVORA_MIDNIGHT(
        aliasName = "MainActivityAuvoraMidnight",
        labelRes = Res.string.app_icon_auvora_midnight,
        previewRes = R.drawable.app_icon_auvora_midnight_full,
    ),
    AUVORA_ALT_01(
        aliasName = "MainActivityAuvoraAlt01",
        labelRes = Res.string.app_icon_auvora_alt_01,
        previewRes = R.drawable.app_icon_auvora_alt_01_full,
    ),
    AUVORA_ALT_02(
        aliasName = "MainActivityAuvoraAlt02",
        labelRes = Res.string.app_icon_auvora_alt_02,
        previewRes = R.drawable.app_icon_auvora_alt_02_full,
    ),
    AUVORA_ALT_03(
        aliasName = "MainActivityAuvoraAlt03",
        labelRes = Res.string.app_icon_auvora_alt_03,
        previewRes = R.drawable.app_icon_auvora_alt_03_full,
    ),
    AUVORA_ALT_04(
        aliasName = "MainActivityAuvoraAlt04",
        labelRes = Res.string.app_icon_auvora_alt_04,
        previewRes = R.drawable.app_icon_auvora_alt_04_full,
    ),
    AUVORA_ALT_05(
        aliasName = "MainActivityAuvoraAlt05",
        labelRes = Res.string.app_icon_auvora_alt_05,
        previewRes = R.drawable.app_icon_auvora_alt_05_full,
    ),
    AUVORA_ALT_06(
        aliasName = "MainActivityAuvoraAlt06",
        labelRes = Res.string.app_icon_auvora_alt_06,
        previewRes = R.drawable.app_icon_auvora_alt_06_full,
    ),
    AUVORA_ALT_07(
        aliasName = "MainActivityAuvoraAlt07",
        labelRes = Res.string.app_icon_auvora_alt_07,
        previewRes = R.drawable.app_icon_auvora_alt_07_full,
    ),
    AUVORA_ALT_08(
        aliasName = "MainActivityAuvoraAlt08",
        labelRes = Res.string.app_icon_auvora_alt_08,
        previewRes = R.drawable.app_icon_auvora_alt_08_full,
    ),
    AUVORA_ALT_09(
        aliasName = "MainActivityAuvoraAlt09",
        labelRes = Res.string.app_icon_auvora_alt_09,
        previewRes = R.drawable.app_icon_auvora_alt_09_full,
    ),
    AUVORA_ALT_10(
        aliasName = "MainActivityAuvoraAlt10",
        labelRes = Res.string.app_icon_auvora_alt_10,
        previewRes = R.drawable.app_icon_auvora_alt_10_full,
    ),
    AURUM_DARK(
        aliasName = "MainActivityAurumDark",
        labelRes = Res.string.app_icon_aurum_dark,
        previewRes = R.drawable.app_icon_aurum_dark_foreground,
        previewBackgroundRes = R.drawable.app_icon_aurum_dark_background,
    ),
    AURUM_LIGHT(
        aliasName = "MainActivityAurumLight",
        labelRes = Res.string.app_icon_aurum_light,
        previewRes = R.drawable.app_icon_aurum_light_foreground,
        previewBackgroundRes = R.drawable.app_icon_aurum_light_background,
    ),
    HAZE_DARK(
        aliasName = "MainActivityHazeDark",
        labelRes = Res.string.app_icon_haze_dark,
        previewRes = R.drawable.app_icon_haze_dark_foreground,
        previewBackgroundRes = R.drawable.app_icon_haze_dark_background,
    ),
    ARCTIC_HAZE(
        aliasName = "MainActivityArcticHaze",
        labelRes = Res.string.app_icon_haze_light,
        previewRes = R.drawable.app_icon_arctic_haze_foreground,
        previewBackgroundRes = R.drawable.app_icon_arctic_haze_background,
    ),
    LEAP_DARK(
        aliasName = "MainActivityLeapDark",
        labelRes = Res.string.app_icon_leap_dark,
        previewRes = R.drawable.app_icon_leap_dark_foreground,
        previewBackgroundRes = R.drawable.app_icon_leap_dark_background,
    ),
    LAVENDER_LEAP(
        aliasName = "MainActivityLavenderLeap",
        labelRes = Res.string.app_icon_leap_light,
        previewRes = R.drawable.app_icon_lavender_leap_foreground,
        previewBackgroundRes = R.drawable.app_icon_lavender_leap_background,
    ),
    METROMALLOW(
        aliasName = "MainActivityMetromallow",
        labelRes = Res.string.app_icon_metromallow,
        previewRes = R.drawable.app_icon_metromallow_foreground,
        previewBackgroundRes = R.drawable.app_icon_metromallow_background,
    ),
    PRIDE_SPECIAL(
        aliasName = "MainActivityPrideSpecial",
        labelRes = Res.string.app_icon_pride_aurora,
        previewRes = R.drawable.app_icon_pride_special_foreground,
        previewBackgroundRes = R.drawable.app_icon_pride_special_background,
    ),
    PRIDE_SPECTRUM(
        aliasName = "MainActivityPrideSpectrum",
        labelRes = Res.string.app_icon_pride_spectrum,
        previewRes = R.drawable.app_icon_pride_spectrum_foreground,
        previewBackgroundRes = R.drawable.app_icon_pride_spectrum_background,
    ),
    STATIC(
        aliasName = "MainActivityKayeStatic",
        labelRes = Res.string.app_icon_static,
        previewRes = R.drawable.app_icon_static_foreground,
        previewBackgroundRes = R.drawable.app_icon_static_background,
    ),
    ZENITH_WHITE(
        aliasName = "MainActivityZenithWhite",
        labelRes = Res.string.app_icon_zenith_dark,
        previewRes = R.drawable.app_icon_zenith_white_foreground,
        previewBackgroundRes = R.drawable.app_icon_zenith_white_background,
    ),
    ZENITH_BLACK(
        aliasName = "MainActivityZenithBlack",
        labelRes = Res.string.app_icon_zenith_light,
        previewRes = R.drawable.app_icon_zenith_black_foreground,
        previewBackgroundRes = R.drawable.app_icon_zenith_black_background,
    ),
    GRADIENT(
        aliasName = "MainActivityGradient",
        labelRes = Res.string.app_icon_gradient_dark,
        previewRes = R.drawable.app_icon_gradient_full,
    ),
    GRADIENT_LIGHT(
        aliasName = "MainActivityGradientLight",
        labelRes = Res.string.app_icon_gradient_light,
        previewRes = R.drawable.app_icon_gradient_light_full,
    ),
    TRAIN_BLACK(
        aliasName = "MainActivityTrainBlack",
        labelRes = Res.string.app_icon_train_black,
        previewRes = R.drawable.app_icon_train_black_full,
    ),
    TRAIN_WHITE(
        aliasName = "MainActivityTrainWhite",
        labelRes = Res.string.app_icon_train_white,
        previewRes = R.drawable.app_icon_train_white_full,
    ),
    ;

    companion object {
        fun fromPreference(value: String): AppIcon = entries.firstOrNull { it.name == value } ?: ORIGINAL
    }
}

object IconUtils {
    @Synchronized
    fun syncWithPreference(context: Context) = setIcon(context, AppIcon.fromPreference(Settings.shared.appIcon))

    @Synchronized
    fun setIcon(
        context: Context,
        icon: AppIcon,
    ) {
        val pm = context.packageManager
        val selectedComponent = icon.componentName(context)

        if (!pm.isEnabled(selectedComponent, icon.enabledByDefault)) {
            pm.setComponentEnabledSetting(
                selectedComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }

        AppIcon.entries.filterNot { it == icon }.forEach { other ->
            val component = other.componentName(context)
            if (pm.isEnabled(component, other.enabledByDefault)) {
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }

        LEGACY_ALIAS_NAMES.forEach { aliasName ->
            val component = ComponentName(context, "$MANIFEST_PACKAGE.$aliasName")
            if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }

    private fun AppIcon.componentName(context: Context) = ComponentName(context, "$MANIFEST_PACKAGE.$aliasName")

    private fun PackageManager.isEnabled(
        component: ComponentName,
        enabledByDefault: Boolean,
    ): Boolean =
        when (getComponentEnabledSetting(component)) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> enabledByDefault
            else -> false
        }
}
