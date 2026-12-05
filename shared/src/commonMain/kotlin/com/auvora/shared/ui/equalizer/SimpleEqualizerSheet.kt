/*
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

// Auvora: easy equalizer. Three sliders (Bass, Vocals, Treble) on top of the
// existing 10-band parametric equalizer, plus the four simple presets. The
// detailed per-frequency editor stays one tap away.

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.auvora.shared.ui.equalizer

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auvora.shared.equalizer.EqualizerPreset
import com.auvora.shared.equalizer.EqualizerProfiles
import com.auvora.shared.equalizer.SIMPLE_EQ_MAX_DB
import com.auvora.shared.equalizer.SIMPLE_EQ_MIN_DB
import com.auvora.shared.equalizer.SimpleEqLevels
import com.auvora.shared.equalizer.applySimpleEqLevels
import com.auvora.shared.equalizer.applySimpleEqPreset
import com.auvora.shared.equalizer.simpleEqLevels
import com.auvora.shared.generated.resources.Res
import com.auvora.shared.generated.resources.eq_simple_bass
import com.auvora.shared.generated.resources.eq_simple_description
import com.auvora.shared.generated.resources.eq_simple_detailed
import com.auvora.shared.generated.resources.eq_simple_preset_bass
import com.auvora.shared.generated.resources.eq_simple_preset_flat
import com.auvora.shared.generated.resources.eq_simple_preset_treble
import com.auvora.shared.generated.resources.eq_simple_preset_vocal
import com.auvora.shared.generated.resources.eq_simple_title
import com.auvora.shared.generated.resources.eq_simple_treble
import com.auvora.shared.generated.resources.eq_simple_vocal
import com.auvora.shared.generated.resources.loudness_value
import com.auvora.shared.ui.components.ExpressiveFilterChip
import com.auvora.shared.ui.theme.AuvoraShapes
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun SimpleEqualizerContent(
    onOpenDetailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var levels by remember { mutableStateOf(simpleEqLevels(EqualizerProfiles.activeProfile)) }
    val activePresetId = EqualizerProfiles.activeProfileId

    fun apply(newLevels: SimpleEqLevels) {
        val clamped = newLevels.clamped()
        levels = clamped
        applySimpleEqLevels(clamped)
    }

    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(Res.string.eq_simple_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            stringResource(Res.string.eq_simple_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val presetScroll = rememberScrollState()
        Row(Modifier.fillMaxWidth().horizontalScroll(presetScroll), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                EqualizerPreset.FLAT to Res.string.eq_simple_preset_flat,
                EqualizerPreset.BASS to Res.string.eq_simple_preset_bass,
                EqualizerPreset.TREBLE to Res.string.eq_simple_preset_treble,
                EqualizerPreset.VOCAL to Res.string.eq_simple_preset_vocal,
            ).forEach { (preset, label) ->
                val presetLabel = stringResource(label)
                ExpressiveFilterChip(
                    selected = activePresetId == preset.profileId,
                    onClick = {
                        applySimpleEqPreset(preset, presetLabel)
                        levels =
                            when (preset) {
                                EqualizerPreset.BASS -> SimpleEqLevels(bassDb = 8.0)
                                EqualizerPreset.TREBLE -> SimpleEqLevels(trebleDb = 8.0)
                                EqualizerPreset.VOCAL -> SimpleEqLevels(vocalDb = 8.0)
                                else -> SimpleEqLevels()
                            }
                    },
                    label = { Text(stringResource(label)) },
                )
            }
        }
        SimpleEqSlider(
            label = stringResource(Res.string.eq_simple_bass),
            value = levels.bassDb,
            onValueChange = { apply(levels.copy(bassDb = it)) },
        )
        SimpleEqSlider(
            label = stringResource(Res.string.eq_simple_vocal),
            value = levels.vocalDb,
            onValueChange = { apply(levels.copy(vocalDb = it)) },
        )
        SimpleEqSlider(
            label = stringResource(Res.string.eq_simple_treble),
            value = levels.trebleDb,
            onValueChange = { apply(levels.copy(trebleDb = it)) },
        )
        Button(
            onClick = onOpenDetailed,
            modifier = Modifier.fillMaxWidth(),
            shapes = ButtonDefaults.shapes(shape = AuvoraShapes.pill),
        ) {
            Text(stringResource(Res.string.eq_simple_detailed))
        }
    }
}

@Composable
private fun SimpleEqSlider(
    label: String,
    value: Double,
    onValueChange: (Double) -> Unit,
) {
    val sliderState = rememberSliderState(value = value.toFloat(), trackRange = SIMPLE_EQ_MIN_DB.toFloat()..SIMPLE_EQ_MAX_DB.toFloat())
    sliderState.value = value.toFloat()
    Column {
        Text(
            "$label: ${stringResource(Res.string.loudness_value, value.roundToInt().toString())}",
            style = MaterialTheme.typography.titleSmall,
        )
        Slider(
            state = sliderState,
            onValueChange = { onValueChange(it.toDouble()) },
        )
    }
}
