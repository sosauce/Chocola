package com.sosauce.chocola.feature.settings.presentation

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil3.imageLoader
import com.sosauce.chocola.core.data.audio.waveformCacheDir
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StorageViewModel(
    private val context: Context
) : ViewModel() {

    private val _state = MutableStateFlow(StorageState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) { refresh() }
    }

    fun handleStorageAction(action: StorageAction) {
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                StorageAction.ClearWaveforms -> clearWaveforms()
                StorageAction.ClearArtwork -> clearArtwork()
                StorageAction.ClearAll -> {
                    clearWaveforms()
                    clearArtwork()
                }
            }
            refresh()
        }
    }

    private fun clearWaveforms() = waveformCacheDir(context).deleteRecursively()

    private fun clearArtwork() = context.imageLoader.diskCache?.clear()

    private fun refresh() {
        _state.value = StorageState(
            waveformsBytes = waveformCacheDir(context).walk().filter { it.isFile }.sumOf { it.length() },
            artworkBytes = context.imageLoader.diskCache?.size ?: 0L
        )
    }
}

data class StorageState(
    val waveformsBytes: Long = 0L,
    val artworkBytes: Long = 0L
) {
    val totalBytes get() = waveformsBytes + artworkBytes
}

sealed interface StorageAction {
    data object ClearWaveforms : StorageAction
    data object ClearArtwork : StorageAction
    data object ClearAll : StorageAction
}
