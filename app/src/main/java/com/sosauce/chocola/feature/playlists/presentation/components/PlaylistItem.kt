@file:OptIn(
    ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.sosauce.chocola.feature.playlists.presentation.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.components.CuteListItem
import com.sosauce.chocola.core.presentation.components.MoreOptions
import com.sosauce.chocola.core.presentation.components.dialogs.PlaylistDeletionDialog
import com.sosauce.chocola.feature.playlists.presentation.PlaylistActions
import com.sosauce.chocola.feature.playlists.presentation.model.PlaylistUi
import com.sosauce.nekobites.components.AnimatedSelectedIcon
import sv.lib.squircleshape.CornerSmoothing
import sv.lib.squircleshape.SquircleShape

@Composable
fun PlaylistItem(
    modifier: Modifier = Modifier,
    playlist: PlaylistUi,
    onHandlePlaylistActions: (PlaylistActions) -> Unit,
    onClickPlaylist: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    isSelected: Boolean = false
) {

    var isDropdownExpanded by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeletionDialog by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.95f else 1f
    )
    val exportPlaylistLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
            uri?.let {
                onHandlePlaylistActions(
                    PlaylistActions.ExportM3uPlaylist(
                        uri = it,
                        tracks = playlist.tracks.mapTo(mutableSetOf()) { it.mediaId }
                    )
                )
            }

        }
    val playlistOptions = listOf(
        MoreOptions(
            text = { stringResource(if (playlist.isFavorite) R.string.remove_favorite else R.string.add_favorite) },
            onClick = {
                isDropdownExpanded = false
                onHandlePlaylistActions(
                    PlaylistActions.SetFavorite(
                        playlist.id,
                        !playlist.isFavorite
                    )
                )
            },
            icon = R.drawable.favorite
        ),
        MoreOptions(
            text = { stringResource(R.string.edit_playlist) },
            onClick = {
                isDropdownExpanded = false
                showEditDialog = true
            },
            icon = R.drawable.edit_rounded
        ),
        MoreOptions(
            text = { stringResource(R.string.export_playlist) },
            onClick = {
                isDropdownExpanded = false
                exportPlaylistLauncher.launch("${playlist.name.ifEmpty { "Playlist" }}.m3u")
            },
            icon = R.drawable.export
        ),
        MoreOptions(
            text = { stringResource(R.string.delete) },
            onClick = {
                isDropdownExpanded = false
                showDeletionDialog = true
            },
            icon = R.drawable.trash_rounded,
            tint = MaterialTheme.colorScheme.error
        )
    )

    if (showEditDialog) {
        EditPlaylist(
            playlist = playlist,
            onDismissRequest = { showEditDialog = false },
            onHandlePlaylistActions = onHandlePlaylistActions
        )
    }

    if (showDeletionDialog) {
        PlaylistDeletionDialog(
            playlists = listOf(playlist),
            onHandlePlaylistAction = onHandlePlaylistActions,
            onDismissRequest = { showDeletionDialog = false }
        )
    }


    CompositionLocalProvider(
        LocalContentColor provides if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.onSurface.copy(
            0.38f
        )
    ) {
        CuteListItem(
            modifier = modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            onClick = onClickPlaylist,
            onLongClick = onLongClick,
            backdrop = {
                playlist.banner?.let {
                    PlaylistBanner(banner = it, modifier = Modifier.fillMaxSize())
                }
            },
            leadingContent = {
                AnimatedSelectedIcon(
                    isSelected = isSelected
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(SquircleShape(smoothing = CornerSmoothing.Full))
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!playlist.emoji.isNullOrBlank()) {
                            Text(
                                text = playlist.emoji,
                                fontSize = 25.sp
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.queue_music_rounded),
                                contentDescription = null,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                }
            },
            trailingContent = {
                playlist.color?.let { color ->
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .background(
                                color = color,
                                shape = MaterialShapes.Circle.toShape()
                            )
                    )
                }
                IconButton(
                    onClick = { isDropdownExpanded = true },
                    shapes = IconButtonDefaults.shapes(),
                    enabled = enabled
                ) {
                    AnimatedContent(isDropdownExpanded) {
                        if (it) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = null
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.more_vert),
                                contentDescription = null
                            )
                        }
                    }
                }

                DropdownMenuPopup(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false }
                ) {
                    DropdownMenuGroup(
                        shapes = MenuDefaults.groupShapes()
                    ) {
                        playlistOptions.fastForEachIndexed { index, option ->
                            DropdownMenuItem(
                                onClick = option.onClick,
                                shape = when (index) {
                                    0 -> MenuDefaults.leadingItemShape
                                    playlistOptions.lastIndex -> MenuDefaults.trailingItemShape
                                    else -> MenuDefaults.middleItemShape
                                },
                                text = {
                                    Text(
                                        text = option.text(),
                                        color = option.tint ?: LocalContentColor.current
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(option.icon),
                                        contentDescription = null,
                                        tint = option.tint ?: LocalContentColor.current
                                    )
                                }
                            )
                        }
                    }
                }
            }
        ) {
            val textStyle = LocalTextStyle.current.copy(shadow = bannerTextShadow(playlist.banner))

            Text(
                text = playlist.name,
                style = textStyle,
                maxLines = 1,
                modifier = Modifier.basicMarquee()
            )

            val bottomText = if (enabled) {
                pluralStringResource(
                    R.plurals.tracks_plural,
                    playlist.tracks.size,
                    playlist.tracks.size
                )
            } else {
                stringResource(R.string.already_in_playlist)
            }

            Text(
                text = bottomText,
                style = textStyle,
                maxLines = 1,
                color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface.copy(
                    0.38f
                )
            )
        }
    }
}
