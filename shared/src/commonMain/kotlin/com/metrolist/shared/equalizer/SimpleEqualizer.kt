/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: easy equalizer. No new DSP: the three sliders (Bass, Vocals,
// Treble) are mapped onto the existing 10-band parametric profile. Each
// band's gain is the log-frequency weighted average of the three levels, so
// sliding Bass only moves the low bands and sliding Treble only the high
// ones. Presets reuse the existing EqualizerPreset profiles.

package com.metrolist.shared.equalizer

import kotlin.math.ln
import kotlin.math.pow

const val SIMPLE_EQ_MIN_DB = -12.0
const val SIMPLE_EQ_MAX_DB = 12.0

data class SimpleEqLevels(
    val bassDb: Double = 0.0,
    val vocalDb: Double = 0.0,
    val trebleDb: Double = 0.0,
) {
    fun clamped(): SimpleEqLevels =
        copy(
            bassDb = bassDb.coerceIn(SIMPLE_EQ_MIN_DB, SIMPLE_EQ_MAX_DB),
            vocalDb = vocalDb.coerceIn(SIMPLE_EQ_MIN_DB, SIMPLE_EQ_MAX_DB),
            trebleDb = trebleDb.coerceIn(SIMPLE_EQ_MIN_DB, SIMPLE_EQ_MAX_DB),
        )
}

private fun logWeight(
    frequency: Double,
    center: Double,
): Double {
    val octaves = ln(frequency / center) / ln(2.0)
    return 2.0.pow(-0.5 * octaves * octaves)
}

/** Per-band gains for [levels], following the band frequencies of the profile. */
fun simpleEqGains(
    levels: SimpleEqLevels,
    frequencies: List<Double>,
): List<Double> {
    val clamped = levels.clamped()
    return frequencies.map { frequency ->
        val bassWeight = logWeight(frequency, 100.0)
        val vocalWeight = logWeight(frequency, 1000.0)
        val trebleWeight = logWeight(frequency, 8000.0)
        val total = bassWeight + vocalWeight + trebleWeight
        (clamped.bassDb * bassWeight + clamped.vocalDb * vocalWeight + clamped.trebleDb * trebleWeight) / total
    }
}

/** Reads the current profile back into the three simple levels. */
fun simpleEqLevels(profile: EqualizerProfile?): SimpleEqLevels {
    if (profile == null) return SimpleEqLevels()

    fun weighted(center: Double): Double {
        var weightedSum = 0.0
        var weightSum = 0.0
        profile.bands.forEach { band ->
            val weight = logWeight(band.frequency, center)
            weightedSum += band.gain * weight
            weightSum += weight
        }
        return if (weightSum > 0.0) (weightedSum / weightSum).coerceIn(SIMPLE_EQ_MIN_DB, SIMPLE_EQ_MAX_DB) else 0.0
    }
    return SimpleEqLevels(
        bassDb = weighted(100.0),
        vocalDb = weighted(1000.0),
        trebleDb = weighted(8000.0),
    )
}

/** Applies [levels] to the active profile, creating the default one if needed. */
fun applySimpleEqLevels(levels: SimpleEqLevels) {
    EqualizerProfiles.ensureDefaultProfile()
    val current = EqualizerProfiles.activeProfile ?: return
    val gains = simpleEqGains(levels, current.bands.map { it.frequency })
    val updated =
        current.copy(
            bands =
                current.bands.mapIndexed { index, band ->
                    band.withAdjustedGain(gains[index])
                },
        )
    EqualizerProfiles.editCurrent(updated)
    EqualizerProfiles.setEnabled(true)
}

/** The four simple presets, mapped onto the existing preset profiles. */
fun applySimpleEqPreset(
    preset: EqualizerPreset,
    name: String,
) {
    when (preset) {
        EqualizerPreset.FLAT -> EqualizerProfiles.activatePreset(EqualizerPreset.FLAT, name)
        EqualizerPreset.BASS -> EqualizerProfiles.activatePreset(EqualizerPreset.BASS, name)
        EqualizerPreset.TREBLE -> EqualizerProfiles.activatePreset(EqualizerPreset.TREBLE, name)
        EqualizerPreset.VOCAL -> EqualizerProfiles.activatePreset(EqualizerPreset.VOCAL, name)
        else -> EqualizerProfiles.activatePreset(preset, name)
    }
}
