@file:OptIn(ExperimentalCoroutinesApi::class)

package com.sosauce.chocola.core.data.library

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.os.Bundle
import android.provider.MediaStore
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastMap
import androidx.core.net.toUri
import com.sosauce.chocola.core.data.content.observe
import com.sosauce.chocola.core.data.datastore.UserPreferences
import com.sosauce.chocola.core.domain.library.ordered
import com.sosauce.chocola.core.domain.library.sortByAlbum
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.model.TrackSort
import com.sosauce.chocola.core.domain.model.TracksSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import kotlin.math.min

/**
 * An abstract way of containing function related to scanning tracks, so any part of the app that needs to fetch tracks can use the same scanning rules
 */
class AbstractTracksScanner(
    private val context: Context,
    private val userPreferences: UserPreferences,
    private val ioCoroutineScope: CoroutineScope,
    private val safManager: SafManager
) {


    val latestTracks: StateFlow<List<CuteTrack>> by lazy {

        val mediaStoreFlow =
            context.contentResolver.observe(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        val minTrackDurationFlow = userPreferences.getMinTrackDuration()
        val whitelistedFoldersFlow = userPreferences.getWhitelistedFolders()
        val tracksSettingsFlow = userPreferences.tracksSettings()
        val hiddenTracksFlow = userPreferences.getHiddenTracks()

        combine(
            mediaStoreFlow,
            safManager.fetchLatestSafTracks(),
            minTrackDurationFlow,
            whitelistedFoldersFlow,
            hiddenTracksFlow,
            tracksSettingsFlow,
        ) { flows ->
            val safTracks = flows[1] as List<CuteTrack>
            val minDuration = flows[2] as Int
            val whitelistedFolders = flows[3] as Set<String>
            val hiddenTracksId = flows[4] as Set<String>
            val tracksSettings = flows[5] as TracksSettings

            val deviceTracks = fetchTracks(
                minTrackDuration = minDuration,
                hiddenTracksId = hiddenTracksId
            ).fastFilter { whitelistedFolders.contains(it.folder) }
            (deviceTracks + safTracks).ordered(tracksSettings)
        }.flowOn(Dispatchers.Default).stateIn(
            ioCoroutineScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )
    }

    private suspend fun fetchTracks(
        minTrackDuration: Int,
        hiddenTracksId: Set<String>
    ): List<CuteTrack> = withContext(Dispatchers.IO) {
        val tracks = mutableListOf<CuteTrack>()

        val ids = hiddenTracksId.mapNotNull { it.toLongOrNull() }

        val selection = buildString {
            if (ids.isNotEmpty()) {
                append("${MediaStore.Audio.Media._ID} NOT IN (${ids.joinToString(",")}) AND ")
            }
            append("${MediaStore.Audio.Media.DURATION} >= ? AND ")
            append("${MediaStore.Audio.Media.IS_MUSIC} != ?")
        }

        context.contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            TRACKS_PROJECTION,
            selection,
            arrayOf("${minTrackDuration * 1000}", "0"),
            null
        )?.use { it.readTracks(tracks) }

        tracks
    }

    /**
     * Fetches all hidden tracks, regardless of user settings, if a track is hidden, fetch it no questions asked
     */
    fun fetchHiddenTracks(): Flow<List<CuteTrack>> {
        return userPreferences.getHiddenTracks().mapLatest { hiddenIds ->
            val musics = mutableListOf<CuteTrack>()

            // SQLite caps bound variables (~999)
            hiddenIds.chunked(MAX_SQL_VARIABLES).fastForEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                val selection =
                    "${MediaStore.Audio.Media._ID} IN ($placeholders) AND " + "${MediaStore.Audio.Media.IS_MUSIC} != ?"


                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    TRACKS_PROJECTION,
                    selection,
                    chunk.toTypedArray() + arrayOf("0"),
                    "${MediaStore.Audio.Media.TITLE} ASC"
                )?.use { cursor ->
                    cursor.readTracks(musics)
                }

            }
            musics
        }.flowOn(Dispatchers.IO)
    }


    private fun Cursor.readTracks(into: MutableList<CuteTrack>) {
        val idColumn = getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
        val titleColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
        val artistColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
        val albumColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
        val folderColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
        val trackNbColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
        val albumIdColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
        val artistIdColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
        val durationColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
        val dateModifiedColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)
        val yearColumn = getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)

        while (moveToNext()) {


            val id = getLong(idColumn)
            val title = getString(titleColumn)
            val artist = getString(artistColumn)
            val album = getString(albumColumn)
            val filePath = getString(folderColumn)
            val folder = filePath.substringBeforeLast('/')
            val trackNumber = getInt(trackNbColumn)
            val albumId = getLong(albumIdColumn)
            val artistId = getLong(artistIdColumn)
            val durationMillis = getLong(durationColumn)
            val dateModified = getLong(dateModifiedColumn)
            val year = getInt(yearColumn)
            val uri = ContentUris.withAppendedId(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                id
            )


            val mediaId = id.toString()

            into.add(
                CuteTrack(
                    mediaId = mediaId,
                    uriString = uri.toString(),
                    artUri = "$uri/albumart",
                    title = title,
                    artist = artist,
                    album = album,
                    trackNumber = trackNumber,
                    folder = folder,
                    path = filePath,
                    isSaf = false,
                    albumId = albumId,
                    artistId = artistId,
                    durationMillis = durationMillis,
                    dateModifiedSeconds = dateModified,
                    year = year
                )
            )
        }
    }

    fun forceScanDevice() {
        // https://stackoverflow.com/a/77279718
        context.contentResolver.call(
            SCAN_CONTENT_URI,
            SCAN_VOLUME,
            SCAN_STORAGE,
            Bundle.EMPTY
        )
    }

    companion object {
        private const val SCAN_VOLUME = "scan_volume"
        private val SCAN_CONTENT_URI = "content://media".toUri()
        private const val SCAN_STORAGE = "external_primary"

        private const val MAX_SQL_VARIABLES = 900

        private val TRACKS_PROJECTION = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.ARTIST_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.YEAR
        )
    }

}
