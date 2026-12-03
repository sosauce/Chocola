@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.chocola.feature.settings.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.components.EmojiPicker
import com.sosauce.chocola.core.designsystem.components.WavySlider
import com.sosauce.chocola.core.domain.model.EqualizerPreset
import com.sosauce.chocola.core.presentation.preferences.rememberEnableEqualizer
import com.sosauce.chocola.core.presentation.preferences.rememberKeepAlive
import com.sosauce.chocola.core.presentation.preferences.rememberPauseOnMute
import com.sosauce.chocola.core.presentation.preferences.rememberReplayGain
import com.sosauce.chocola.core.presentation.preferences.rememberSeekButtonsDuration
import com.sosauce.nekobites.animations.bouncySpec
import com.sosauce.nekobites.components.SelectOverlayAction
import com.sosauce.nekobites.components.SelectOverlayItem
import com.sosauce.nekobites.components.Spacer
import com.sosauce.nekobites.components.settings.SelectableTile
import com.sosauce.nekobites.components.settings.SettingsGroup
import com.sosauce.nekobites.components.settings.SettingsItem
import com.sosauce.nekobites.components.settings.SettingsRow
import com.sosauce.nekobites.components.settings.SettingsSlider
import com.sosauce.nekobites.components.settings.SettingsSwitch

@Composable
fun ColumnScope.SettingsPlayback(
    state: PlaybackSettingsState,
    onHandlePlaybackSettingsActions: (PlaybackSettingsActions) -> Unit
) {
    var pauseOnMute by rememberPauseOnMute()
    var keepAlive by rememberKeepAlive()
    var replayGain by rememberReplayGain()
    var seekButtonsDuration by rememberSeekButtonsDuration()
    var enableEqualizer by rememberEnableEqualizer()
    var showNewPresetDialog by remember { mutableStateOf(false) }
    val currentGains = remember(state.eqBands) { state.eqBands.map { it.gain } }

    if (showNewPresetDialog) {
        EqPresetDialog(
            title = stringResource(R.string.eq_preset_new),
            icon = R.drawable.add,
            onDismissRequest = { showNewPresetDialog = false },
            onConfirm = { name, emoji ->
                onHandlePlaybackSettingsActions(PlaybackSettingsActions.CreatePreset(name, emoji))
            }
        )
    }

    SettingsGroup(title = stringResource(R.string.playback)) {
        SettingsSlider(
            title = stringResource(R.string.seek_buttons_duration),
            value = seekButtonsDuration,
            onValueChange = { seekButtonsDuration = it },
            unit = "s",
            slider = { state, onChange -> WavySlider(state, onChange) }
        )
        SettingsSwitch(
            title = stringResource(R.string.pause_on_mute),
            description = stringResource(R.string.pause_on_mute_desc),
            checked = pauseOnMute,
            onCheckedChange = { pauseOnMute = !pauseOnMute }
        )
        SettingsSwitch(
            title = stringResource(R.string.keep_alive),
            description = stringResource(R.string.keep_alive_desc),
            checked = keepAlive,
            onCheckedChange = { keepAlive = !keepAlive }
        )
        SettingsSwitch(
            title = stringResource(R.string.replay_gain),
            description = stringResource(R.string.replay_gain_desc),
            checked = replayGain,
            onCheckedChange = { replayGain = !replayGain }
        )
    }

    SettingsGroup(title = stringResource(R.string.equalizer)) {
        SettingsSwitch(
            title = stringResource(R.string.enable_equalizer),
            icon = R.drawable.eq,
            description = if (state.equalizerAvailable == false) {
                stringResource(R.string.equalizer_unavailable)
            } else null,
            enabled = state.equalizerAvailable != false,
            checked = enableEqualizer && state.equalizerAvailable != false,
            onCheckedChange = {
                onHandlePlaybackSettingsActions(PlaybackSettingsActions.ToggleEqualizer(!enableEqualizer))
                enableEqualizer = !enableEqualizer
            }
        )
        AnimatedVisibility(
            visible = enableEqualizer && state.equalizerAvailable != false
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SettingsItem {
                    SettingsRow(title = stringResource(R.string.settings_eq_presets))
                    LazyRow(
                        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.eqPresets) { preset ->
                            SelectableTile(
                                selected = preset.gains == currentGains,
                                onClick = {
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.UsePreset(
                                            preset.gains
                                        )
                                    )
                                },
                                label = preset.name
                            ) {
                                Text(
                                    text = preset.emoji,
                                    style = MaterialTheme.typography.headlineSmall
                                )
                            }
                        }
                        itemsIndexed(state.customEqPresets) { index, preset ->
                            CustomPresetTile(
                                modifier = Modifier.animateItem(),
                                preset = preset,
                                selected = preset.gains == currentGains,
                                onClick = {
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.UsePreset(preset.gains)
                                    )
                                },
                                onRename = { name, emoji ->
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.RenamePreset(index, name, emoji)
                                    )
                                },
                                onDelete = {
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.DeletePreset(index)
                                    )
                                }
                            )
                        }
                    }
                    Button(
                        onClick = { showNewPresetDialog = true },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.save),
                            contentDescription = null
                        )
                        Spacer(5.dp)
                        Text(
                            text = stringResource(R.string.save_current)
                        )
                    }
                }
                SettingsItem {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.eqBands) { (frequency, gain) ->
                            EqualizerBand(
                                frequency = frequency,
                                gain = gain,
                                onBandGainChanged = { freq, newGain ->
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.SetBandGain(freq, newGain)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerBand(
    frequency: Float,
    gain: Float,
    onBandGainChanged: (Float, Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sliderState = rememberSliderState(
        value = gain,
        trackRange = -15f..15f
    )
    LaunchedEffect(gain) { sliderState.value = gain }
    val label =
        if (frequency >= 1000) "${frequency.toInt() / 1000}kHz" else "${frequency.toInt()}Hz"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer
        ) {
            Text(
                text = "${sliderState.value.toInt()}dB",
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        VerticalSlider(
            state = sliderState,
            topToBottom = false,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = { onBandGainChanged(frequency, sliderState.value) },
            modifier = Modifier
                .padding(vertical = 10.dp)
                .height(260.dp),
            thumb = { state ->
                val rotation by animateFloatAsState(
                    targetValue = state.value * 10,
                    animationSpec = bouncySpec()
                )

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = MaterialShapes.Circle.toShape()
                        )
                        .graphicsLayer {
                            rotationZ = rotation
                        },
                    contentAlignment = Alignment.Center
                ) {

                    Box(
                        modifier = Modifier
                            .size(25.dp)
                            .background(
                                color = MaterialTheme.colorScheme.onPrimary,
                                shape = MaterialShapes.VerySunny.toShape()
                            )
                    )
                }
            },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                    trackInsideCornerSize = 0.dp,
                    modifier = Modifier.width(40.dp)
                )
            }
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = colors.onSurfaceVariant
        )
    }
}

@Composable
private fun CustomPresetTile(
    modifier: Modifier = Modifier,
    preset: EqualizerPreset,
    selected: Boolean,
    onClick: () -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    if (showRenameDialog) {
        EqPresetDialog(
            title = stringResource(R.string.rename),
            icon = R.drawable.edit_rounded,
            initialName = preset.name,
            initialEmoji = preset.emoji,
            onDismissRequest = { showRenameDialog = false },
            onConfirm = onRename
        )
    }

    SelectOverlayItem(
        modifier = modifier,
        actions = listOf(
            SelectOverlayAction(
                label = stringResource(R.string.edit),
                icon = R.drawable.edit_rounded,
                onClick = {
                    showMenu = false
                    showRenameDialog = true
                }
            ),
            SelectOverlayAction(
                label = stringResource(R.string.delete),
                icon = R.drawable.trash_rounded,
                isDestructive = true,
                onClick = {
                    showMenu = false
                    onDelete()
                }
            )
        ),
        onSelect = {}
    ) { toggle ->
        Box {
            SelectableTile(
                selected = selected,
                onClick = onClick,
                label = preset.name
            ) {
                Text(
                    text = preset.emoji,
                    style = MaterialTheme.typography.headlineSmall
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .semantics {
                        contentDescription = preset.name
                        this.selected = selected
                    }
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = toggle
                    )
            )
        }
    }
}

@Composable
private fun EqPresetDialog(
    title: String,
    icon: Int,
    onDismissRequest: () -> Unit,
    onConfirm: (String, String) -> Unit,
    initialName: String = "",
    initialEmoji: String = ""
) {
    val nameState = rememberTextFieldState(initialName)
    var emoji by remember { mutableStateOf(initialEmoji) }
    var showEmojiPicker by remember { mutableStateOf(false) }

    if (showEmojiPicker) {
        Dialog(
            onDismissRequest = { showEmojiPicker = false },
            properties = DialogProperties(
                dismissOnBackPress = true,
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            EmojiPicker(
                onEmojiPicked = { emoji = it },
                onDismiss = { showEmojiPicker = false }
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        nameState.text.toString().trim(),
                        emoji.ifBlank { DEFAULT_PRESET_EMOJI }
                    )
                    onDismissRequest()
                },
                enabled = nameState.text.isNotBlank(),
                shapes = ButtonDefaults.shapes()
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes()
            ) { Text(stringResource(R.string.cancel)) }
        },
        icon = {
            Icon(
                painter = painterResource(icon),
                contentDescription = null
            )
        },
        title = { Text(title) },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.name_and_emoji),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 15.dp, vertical = 4.dp)
                )
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainerHighest)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { showEmojiPicker = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (emoji.isNotBlank()) {
                                AnimatedContent(emoji) {
                                    Text(
                                        text = it,
                                        fontSize = 35.sp
                                    )
                                }
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.add_emoji_rounded),
                                    contentDescription = stringResource(R.string.emoji),
                                    modifier = Modifier.size(35.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            state = nameState,
                            lineLimits = TextFieldLineLimits.SingleLine,
                            shape = RoundedCornerShape(12.dp),
                            placeholder = { Text(stringResource(R.string.name)) }
                        )
                    }
                }
            }
        }
    )
}

private const val DEFAULT_PRESET_EMOJI = "🎚️"
