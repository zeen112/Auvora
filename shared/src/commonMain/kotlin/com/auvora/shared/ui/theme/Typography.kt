// Tipografi Auvora spek definitif — font geometris rounded yang dibundel.
//
// Plus Jakarta Sans (teks UI) dan Poppins (display) — keduanya OFL,
// berkasnya di composeResources/font, lisensinya di
// composeResources/files/licenses/{plus-jakarta-sans,poppins}/OFL.txt.
// Plus Jakarta Sans adalah variable font (sumbu wght): tiap weight
// dipetakan lewat FontVariation.weight, pola yang sama dengan wrapped_flex.
// Poppins memakai berkas statis per weight.
//
// Glif yang tidak ada di font bundel (mis. CJK) tetap dirender lewat font
// fallback sistem platform — keluarga font di sini hanya menjadi pilihan
// utama, bukan satu-satunya sumber glif.
//
// Headline memakai tracking sedikit negatif, seperti judul geometris
// referensi — rapat, bukan renggang. Judul besar tebal; teks sekunder
// memakai warna redup dari AuvoraDesign.

package com.auvora.shared.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.sp
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.plus_jakarta_sans_variable
import com.auvora.shared.generated.resources.poppins_bold
import com.auvora.shared.generated.resources.poppins_medium
import com.auvora.shared.generated.resources.poppins_regular
import com.auvora.shared.generated.resources.poppins_semibold
import com.auvora.shared.settings.Settings
import com.auvora.shared.settings.resolveAppLanguageTag
import com.auvora.shared.state.GlobalYouTube
import org.jetbrains.compose.resources.Font

/** Satu instance variable Plus Jakarta Sans pada [weight] tertentu. */
@Composable
private fun jakartaSans(weight: Int) =
    Font(
        Res.font.plus_jakarta_sans_variable,
        FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

/** Keluarga teks UI: Plus Jakarta Sans (Regular/Medium/SemiBold/Bold). */
@Composable
fun AuvoraFontFamily(): FontFamily =
    FontFamily(
        jakartaSans(FontWeight.Normal.weight),
        jakartaSans(FontWeight.Medium.weight),
        jakartaSans(FontWeight.SemiBold.weight),
        jakartaSans(FontWeight.Bold.weight),
    )

/** Keluarga display: Poppins (Regular/Medium/SemiBold/Bold). */
@Composable
fun AuvoraDisplayFontFamily(): FontFamily =
    FontFamily(
        Font(Res.font.poppins_regular, FontWeight.Normal),
        Font(Res.font.poppins_medium, FontWeight.Medium),
        Font(Res.font.poppins_semibold, FontWeight.SemiBold),
        Font(Res.font.poppins_bold, FontWeight.Bold),
    )

@Composable
fun currentAppLocaleList(): LocaleList = resolveAppLocaleList(Settings.shared.appLanguage, systemLocaleList())

@Composable
internal expect fun systemLocaleList(): LocaleList

internal fun resolveAppLocaleList(
    configuredLanguage: String,
    systemLocales: LocaleList,
): LocaleList {
    if (configuredLanguage.isBlank() || configuredLanguage.equals(GlobalYouTube.SYSTEM, ignoreCase = true)) {
        return systemLocales
    }
    val primaryTag = resolveAppLanguageTag(configuredLanguage, systemLocales.map { it.toLanguageTag() })
    if (primaryTag.isBlank()) return systemLocales
    val primary = Locale(primaryTag)
    val fallbacks = systemLocales.localeList.filterNot { it.toLanguageTag().equals(primaryTag, ignoreCase = true) }
    return LocaleList(listOf(primary) + fallbacks)
}

@Composable
expect fun localeAwareSystemFontFamily(languageTag: String): FontFamily

@Composable
fun AuvoraTypography(localeList: LocaleList = currentAppLocaleList()): Typography {
    val font = AuvoraFontFamily()
    val displayFont = AuvoraDisplayFontFamily()

    return Typography(
        fontFamily = font,
        displayLarge =
            TextStyle(
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                localeList = localeList,
                fontSize = 57.sp,
                lineHeight = 64.sp,
                letterSpacing = (-0.25).sp,
            ),
        displayMedium =
            TextStyle(
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 45.sp,
                localeList = localeList,
                lineHeight = 52.sp,
                letterSpacing = (-0.25).sp,
            ),
        displaySmall =
            TextStyle(
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                localeList = localeList,
                lineHeight = 44.sp,
                letterSpacing = (-0.25).sp,
            ),
        headlineLarge =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                lineHeight = 40.sp,
                localeList = localeList,
                letterSpacing = (-0.25).sp,
            ),
        headlineMedium =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                localeList = localeList,
                lineHeight = 36.sp,
                letterSpacing = (-0.25).sp,
            ),
        headlineSmall =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                localeList = localeList,
                lineHeight = 32.sp,
                letterSpacing = (-0.25).sp,
            ),
        titleLarge =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.SemiBold,
                localeList = localeList,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                letterSpacing = 0.sp,
            ),
        titleMedium =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                localeList = localeList,
                lineHeight = 24.sp,
                letterSpacing = 0.15.sp,
            ),
        titleSmall =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                localeList = localeList,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        bodyLarge =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                localeList = localeList,
                lineHeight = 24.sp,
                letterSpacing = 0.5.sp,
            ),
        bodyMedium =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                localeList = localeList,
                lineHeight = 20.sp,
                letterSpacing = 0.25.sp,
            ),
        bodySmall =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                localeList = localeList,
                lineHeight = 16.sp,
                letterSpacing = 0.4.sp,
            ),
        labelLarge =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                localeList = localeList,
                lineHeight = 20.sp,
                letterSpacing = 0.1.sp,
            ),
        labelMedium =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                localeList = localeList,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
        labelSmall =
            TextStyle(
                fontFamily = font,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                localeList = localeList,
                lineHeight = 16.sp,
                letterSpacing = 0.5.sp,
            ),
    )
}
