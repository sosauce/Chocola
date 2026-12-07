package com.sosauce.chocola.feature.playlists.presentation.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.net.toUri
import com.sosauce.chocola.core.data.local.Playlist
import com.sosauce.chocola.core.domain.model.CuteTrack

@Immutable
data class PlaylistUi(
    val id: Int = 0,
    val emoji: String? = null,
    val name: String = "",
    val tracks: List<CuteTrack> = emptyList(),
    val color: Color? = null,
    val tags: Set<String> = emptySet(),
    val isFavorite: Boolean = false,
    val banner: Uri? = null
)

fun Playlist.toUi(allTracks: List<CuteTrack>): PlaylistUi = PlaylistUi(
    id = id,
    emoji = emoji.ifEmpty { null },
    name = name,
    tracks = allTracks.associateBy { it.mediaId }.let { byId -> musics.mapNotNull { byId[it] } },
    color = if (color == -1) null else Color(color),
    tags = tags,
    isFavorite = isFavorite,
    banner = banner.ifEmpty { null }?.toUri()
)

fun PlaylistUi.toEntity(): Playlist = Playlist(
    id = id,
    emoji = emoji.orEmpty(),
    name = name,
    musics = tracks.mapTo(mutableSetOf()) { it.mediaId },
    color = color?.toArgb() ?: -1,
    tags = tags,
    isFavorite = isFavorite,
    banner = banner?.toString().orEmpty()
)
