package com.sosauce.chocola.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class EqualizerPreset(
    val name: String,
    val emoji: String,
    val gains: List<Float>
)
