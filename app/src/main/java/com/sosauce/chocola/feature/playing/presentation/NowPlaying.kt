package com.sosauce.chocola.feature.playing.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.skydoves.cloudy.cloudy
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.NowPlayingButton
import com.sosauce.chocola.core.designsystem.components.ActionButtonsRow
import com.sosauce.chocola.core.designsystem.components.CuteSlider
import com.sosauce.chocola.core.domain.player.MusicState
import com.sosauce.chocola.core.domain.player.PlayerActions
import com.sosauce.chocola.core.presentation.components.PlaylistPicker
import com.sosauce.chocola.core.presentation.components.SpeedCard
import com.sosauce.chocola.core.presentation.components.TitleAndArtist
import com.sosauce.chocola.core.presentation.components.dialogs.tracksDetails.TracksDetailsDialog
import com.sosauce.chocola.core.presentation.navigation.Screen
import com.sosauce.chocola.core.presentation.preferences.rememberHiddenNowPlayingButtons
import com.sosauce.chocola.core.presentation.preferences.rememberAnimatedArtBackground
import com.sosauce.chocola.core.presentation.preferences.rememberIsLandscape
import com.sosauce.chocola.core.presentation.preferences.rememberSnapSpeedAndPitch
import com.sosauce.chocola.core.presentation.preferences.rememberUseArtAsBackground
import com.sosauce.chocola.feature.playing.presentation.components.Artwork
import com.sosauce.chocola.feature.playing.presentation.components.MoreOptionsButton
import com.sosauce.chocola.feature.playing.presentation.components.QuickActionsRow
import com.sosauce.chocola.feature.playing.presentation.components.hasVisibleQuickActions

@Composable
fun NowPlaying(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    position: () -> Long,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit = {}
) {
    NowPlayingLayout(
        modifier = modifier,
        musicState = musicState,
        position = position,
        hiddenButtons = rememberHiddenNowPlayingButtons(),
        onHandlePlayerActions = onHandlePlayerActions,
        onNavigate = onNavigate,
        onShrinkToSearchbar = onShrinkToSearchbar
    )
}

/**
 * The now playing UI without reading which buttons are hidden, so the settings preview can render
 * the exact same layout from its own state.
 */
@Composable
fun NowPlayingLayout(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    position: () -> Long,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit = {}
) {
    val isLandscape = rememberIsLandscape()
    if (isLandscape) {
        NowPlayingLandscape(
            musicState = musicState,
            position = position,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onShrinkToSearchbar
        )
    } else {
        NowPlayingContent(
            modifier = modifier,
            musicState = musicState,
            position = position,
            hiddenButtons = hiddenButtons,
            onHandlePlayerActions = onHandlePlayerActions,
            onNavigate = onNavigate,
            onShrinkToSearchbar = onShrinkToSearchbar
        )
    }

}

@Composable
private fun NowPlayingContent(
    modifier: Modifier = Modifier,
    musicState: MusicState,
    position: () -> Long,
    hiddenButtons: Set<NowPlayingButton>,
    onHandlePlayerActions: (PlayerActions) -> Unit,
    onNavigate: (Screen) -> Unit,
    onShrinkToSearchbar: () -> Unit
) {
    var snap by rememberSnapSpeedAndPitch()
    var showSpeedCard by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    val useArtBackground by rememberUseArtAsBackground()
    val animatedArtBackground by rememberAnimatedArtBackground()


    if (showDetailsDialog) {
        TracksDetailsDialog(
            track = musicState.track,
            onDismissRequest = { showDetailsDialog = false }
        )
    }

    if (showPlaylistDialog) {
        PlaylistPicker(
            mediaId = listOf(musicState.track.mediaId),
            onDismissRequest = { showPlaylistDialog = false }
        )
    }

    if (showSpeedCard) {
        SpeedCard(
            musicState = musicState,
            onHandlePlayerAction = onHandlePlayerActions,
            onDismissRequest = { showSpeedCard = false },
            shouldSnap = snap,
            onChangeSnap = { snap = !snap }
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                ),
                navigationIcon = {
                    AnimatedVisibility(
                        visible = NowPlayingButton.CLOSE !in hiddenButtons,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        IconButton(
                            onClick = onShrinkToSearchbar,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainer)
                            ),
                            modifier = Modifier
                                .padding(start = 15.dp)
                                .size(IconButtonDefaults.smallContainerSize(IconButtonDefaults.IconButtonWidthOption.Wide))

                        ) {
                            Icon(
                                painter = painterResource(R.drawable.arrow_down),
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                },
                actions = {
                    MoreOptionsButton(
                        modifier = Modifier.padding(end = 15.dp),
                        musicState = musicState,
                        onNavigate = onNavigate,
                        onShrinkToSearchbar = onShrinkToSearchbar,
                        onHandlePlayerActions = onHandlePlayerActions,
                        hiddenButtons = hiddenButtons
                    )
                }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = hasVisibleQuickActions(hiddenButtons),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                BottomAppBar(
                    containerColor = Color.Transparent
                ) {
                    QuickActionsRow(
                        musicState = musicState,
                        onShowSpeedCard = { showSpeedCard = true },
                        onHandlePlayerActions = onHandlePlayerActions,
                        hiddenButtons = hiddenButtons
                    )
                }
            }
        }
    ) { paddingValues ->


        if (animatedArtBackground) {
            AnimatedArtworkBackground(artUri = musicState.track.artUri)
        } else if (useArtBackground) {
            AsyncImage(
                model = musicState.track.artUri,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .cloudy(100),
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(
                    color = MaterialTheme.colorScheme.background.copy(0.7f),
                    blendMode = BlendMode.Darken
                )
            )
        }


        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(horizontal = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Artwork(
                // Lets the artwork shrink to a square that fits the leftover height in short windows
                // (e.g. split-screen), instead of overflowing.
                modifier = Modifier.weight(1f, fill = false),
                musicState = musicState,
                position = position,
                onHandlePlayerActions = onHandlePlayerActions
            )
            TitleAndArtist(
                title = musicState.track.title,
                artist = musicState.track.artist,
                album = musicState.track.album,
                isFavorite = musicState.track.isFavorite,
                onToggleFavorite = {
                    musicState.track.mediaId.toLongOrNull()
                        ?.let { onHandlePlayerActions(PlayerActions.ToggleFavorite(it)) }
                },
                hiddenButtons = hiddenButtons
            )
            CuteSlider(
                musicState = musicState,
                position = position,
                onHandlePlayerActions = onHandlePlayerActions
            )
            ActionButtonsRow(
                musicState = musicState,
                onHandlePlayerActions = onHandlePlayerActions,
                hiddenButtons = hiddenButtons
            )
        }
    }


}

