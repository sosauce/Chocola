package com.sosauce.chocola.feature.settings.presentation

import androidx.compose.runtime.Stable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sosauce.chocola.core.data.audio.EqualizerManager
import com.sosauce.chocola.core.data.datastore.UserPreferences
import com.sosauce.chocola.core.domain.model.EqualizerBand
import com.sosauce.chocola.core.domain.model.EqualizerPreset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlaybackSettingsViewModel(
    private val equalizerManager: EqualizerManager,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _state = MutableStateFlow(PlaybackSettingsState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            equalizerManager.availability.collectLatest { available ->
                _state.update { it.copy(equalizerAvailable = available) }
            }
        }
        viewModelScope.launch {
            userPreferences.getCustomEqPresets.collectLatest { presets ->
                _state.update { it.copy(customEqPresets = presets) }
            }
        }
        viewModelScope.launch {
            equalizerManager.eqBands.collectLatest { bands ->
                _state.update {
                    it.copy(
                        eqBands = bands,
                        eqPresets = equalizerManager.getPresets()
                    )
                }
            }
        }
    }

    fun handlePlaybackSettingsActions(action: PlaybackSettingsActions) {
        when (action) {
            is PlaybackSettingsActions.ToggleEqualizer -> {
                equalizerManager.toggleEqualizer(action.enable)
            }

            is PlaybackSettingsActions.SetBandGain -> {
                viewModelScope.launch {
                    equalizerManager.setBandGain(action.frequency, action.gain)
                }
            }

            is PlaybackSettingsActions.UsePreset -> {
                viewModelScope.launch {
                    equalizerManager.usePreset(action.preset)
                }
            }

            is PlaybackSettingsActions.CreatePreset -> {
                val preset = EqualizerPreset(
                    name = action.name,
                    emoji = action.emoji,
                    gains = _state.value.eqBands.map { it.gain }
                )
                viewModelScope.launch {
                    userPreferences.editCustomEqPresets { add(preset) }
                }
            }

            is PlaybackSettingsActions.RenamePreset -> {
                viewModelScope.launch {
                    userPreferences.editCustomEqPresets {
                        this[action.index] = this[action.index].copy(
                            name = action.name,
                            emoji = action.emoji
                        )
                    }
                }
            }

            is PlaybackSettingsActions.DeletePreset -> {
                viewModelScope.launch {
                    userPreferences.editCustomEqPresets { removeAt(action.index) }
                }
            }
        }
    }


}

@Stable
data class PlaybackSettingsState(
    val eqBands: List<EqualizerBand> = emptyList(),
    val eqPresets: List<EqualizerPreset> = emptyList(),
    val customEqPresets: List<EqualizerPreset> = emptyList(),
    val equalizerAvailable: Boolean? = null
)

sealed interface PlaybackSettingsActions {
    data class ToggleEqualizer(val enable: Boolean) : PlaybackSettingsActions
    data class UsePreset(val preset: List<Float>) : PlaybackSettingsActions
    data class CreatePreset(val name: String, val emoji: String) : PlaybackSettingsActions
    data class RenamePreset(
        val index: Int,
        val name: String,
        val emoji: String
    ) : PlaybackSettingsActions

    data class DeletePreset(val index: Int) : PlaybackSettingsActions
    data class SetBandGain(
        val frequency: Float,
        val gain: Float
    ) : PlaybackSettingsActions
}


