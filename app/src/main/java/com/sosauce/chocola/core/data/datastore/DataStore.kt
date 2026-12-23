package com.sosauce.chocola.core.data.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sosauce.chocola.core.data.datastore.LegacyPreferencesKeys.EQUALIZER_BANDS
import com.sosauce.chocola.core.data.datastore.LegacyPreferencesKeys.EQUALIZER_PRESETS
import com.sosauce.chocola.core.data.datastore.PreferencesKeys.LAST_MUSIC_STATE
import com.sosauce.chocola.core.data.datastore.PreferencesKeys.LAST_POSITION
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

private const val PREFERENCES_NAME = "settings"

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = PREFERENCES_NAME,
    produceMigrations = {
        listOf(
            CleanupEqualizerSettingsMigration,
            ExtractPositionFromMusicStateMigration
        )
    }
)

// keys that are no longer in use
data object LegacyPreferencesKeys {
    val EQUALIZER_PRESETS = stringPreferencesKey("EQUALIZER_PRESETS")
    val EQUALIZER_BANDS = stringPreferencesKey("EQUALIZER_BANDS")
}

data object PreferencesKeys {
    val THEME = stringPreferencesKey("theme")
    val USE_SYSTEM_FONT = booleanPreferencesKey("use_sys_font")
    val WHITELISTED_FOLDERS = stringSetPreferencesKey("WHITELISTED_FOLDERS")
    val BLACKLISTED_FOLDERS = stringSetPreferencesKey("BLACKLISTED_FOLDERS")
    val HAS_SEEN_TIP = booleanPreferencesKey("has_seen_tip")
    val SNAP_SPEED_N_PITCH = booleanPreferencesKey("snap_peed_n_pitch")
    val USE_ART_THEME = booleanPreferencesKey("use_art_theme")
    val SHOW_X_BUTTON = booleanPreferencesKey("show_x_button")
    val SHOW_SHUFFLE_BUTTON = booleanPreferencesKey("show_shuffle_button")
    val SHOW_ALBUM_TRACK_ARTWORK = booleanPreferencesKey("show_album_track_artwork")
    val SAF_TRACKS = stringSetPreferencesKey("saf_tracks")
    val GROUP_BY_FOLDERS = booleanPreferencesKey("GROUP_BY_FOLDERS")
    val CAROUSEL = booleanPreferencesKey("CAROUSEL")
    val MEDIA_INDEX_TO_MEDIA_ID = stringPreferencesKey("MEDIA_INDEX_TO_MEDIA_ID")
    val NUMBER_OF_ALBUM_GRIDS = intPreferencesKey("NUMBER_OF_ALBUM_GRIDS")
    val HIDDEN_FOLDERS = stringSetPreferencesKey("HIDDEN_FOLDERS")
    val ART_AS_BACKGROUND = booleanPreferencesKey("ART_AS_BACKGROUND")
    val ANIMATED_ART_BACKGROUND = booleanPreferencesKey("ANIMATED_ART_BACKGROUND")
    val USE_TURNTABLE = booleanPreferencesKey("USE_TURNTABLE")
    val ALBUM_SORT = intPreferencesKey("ALBUM_SORT")
    val TRACK_SORT = intPreferencesKey("TRACK_SORT")
    val ARTIST_SORT = intPreferencesKey("ARTIST_SORT")

    val REGEX_FILTER = booleanPreferencesKey("REGEX_FILTER")
    val MATCH_CASE_FILTER = booleanPreferencesKey("MATCH_CASE_FILTER")

    val PAUSE_ON_MUTE = booleanPreferencesKey("PAUSE_ON_MUTE")
    val MIN_TRACK_DURATION = intPreferencesKey("MIN_TRACK_DURATION")
    val PLAYLIST_SORT = intPreferencesKey("PLAYLIST_SORT")
    val ARTWORK_SHAPE = stringPreferencesKey("ARTWORK_SHAPE")
    val HAS_BEEN_THROUGH_SETUP = booleanPreferencesKey("HAS_BEEN_THROUGH_SETUP")
    val SORT_TRACKS_ASCENDING = booleanPreferencesKey("SORT_TRACKS_ASCENDING")
    val PLAYLIST_TRACK_SORT = intPreferencesKey("PLAYLIST_TRACK_SORT")
    val SORT_PLAYLIST_TRACKS_ASCENDING = booleanPreferencesKey("SORT_PLAYLIST_TRACKS_ASCENDING")
    val LAST_MUSIC_STATE = stringPreferencesKey("LAST_MUSIC_STATE")
    val LAST_POSITION = longPreferencesKey("LAST_POSITION")
    val HIDDEN_TRACKS = stringSetPreferencesKey("HIDDEN_TRACKS")
    val SHOW_ALBUM_NAME = booleanPreferencesKey("SHOW_ALBUM_NAME")
    val LYRICS_ALIGNMENT = stringPreferencesKey("LYRICS_ALIGNMENT")
    val LYRICS_FONT_SIZE = intPreferencesKey("LYRICS_FONT_SIZE")
    val LYRICS_FADING_EDGES = booleanPreferencesKey("LYRICS_FADING_EDGES")

    val SORT_ARTISTS_ASCENDING = booleanPreferencesKey("SORT_ARTISTS_ASCENDING")
    val SORT_ALBUMS_ASCENDING = booleanPreferencesKey("SORT_ALBUMS_ASCENDING")
    val SORT_PLAYLISTS_ASCENDING = booleanPreferencesKey("SORT_PLAYLISTS_ASCENDING")
    val PALETTE_STYLE = stringPreferencesKey("PALETTE_STYLE")
    val SEEK_BUTTONS_DURATION = intPreferencesKey("SEEK_BUTTONS_DURATION")
    val CENTER_TITLE = booleanPreferencesKey("CENTER_TITLE")
    val EQUALIZER_ENABLED = booleanPreferencesKey("EQUALIZER_ENABLED")
    val THUMB_STYLE = stringPreferencesKey("THUMB_STYLE")
    val TRACK_STYLE = stringPreferencesKey("TRACK_STYLE")
    val USE_WAVEFORM = booleanPreferencesKey("USE_WAVEFORM")

    val ART_LYRICS = booleanPreferencesKey("ART_LYRICS")
    val INITIAL_SCREEN = stringPreferencesKey("INITIAL_SCREEN")
    val EQUALIZER_GAINS = stringPreferencesKey("EQUALIZER_GAINS")
    val EQUALIZER_CUSTOM_PRESETS = stringPreferencesKey("EQUALIZER_CUSTOM_PRESETS")

    val DYNAMIC_DURATION = booleanPreferencesKey("DYNAMIC_DURATION")

    val NOW_PLAYING_SHAPE_MORPH = booleanPreferencesKey("NOW_PLAYING_SHAPE_MORPH")
    val KEEP_ALIVE = booleanPreferencesKey("KEEP_ALIVE")
    val REPLAY_GAIN = booleanPreferencesKey("REPLAY_GAIN")
    val AOD_ENABLE_GESTURES = booleanPreferencesKey("AOD_ENABLE_GESTURES")
    val AOD_SHOW_CONTROLS = booleanPreferencesKey("AOD_SHOW_CONTROLS")
    val AUTO_ADD_SUBFOLDERS = booleanPreferencesKey("AUTO_ADD_SUBFOLDERS")
    val NEW_FOLDER_POLICY = stringPreferencesKey("NEW_FOLDER_POLICY")

    // names of NowPlayingButton entries the user chose to hide
    val NOW_PLAYING_HIDDEN_BUTTONS = stringSetPreferencesKey("NOW_PLAYING_HIDDEN_BUTTONS")
    val HIDE_SINGLE_ALBUM = booleanPreferencesKey("HIDE_SINGLE_ALBUM")

}


private object CleanupEqualizerSettingsMigration : DataMigration<Preferences> {
    override suspend fun cleanUp() = Unit

    override suspend fun migrate(currentData: Preferences): Preferences {
        return currentData.toMutablePreferences().apply {
            remove(EQUALIZER_PRESETS)
            remove(EQUALIZER_BANDS)
            println("Keys were removed!")
        }
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.contains(EQUALIZER_PRESETS) && currentData.contains(EQUALIZER_BANDS)
}

private object ExtractPositionFromMusicStateMigration : DataMigration<Preferences> {
    override suspend fun cleanUp() = Unit

    override suspend fun migrate(currentData: Preferences): Preferences {
        val musicState = currentData.lastMusicStateJson() ?: return currentData
        return currentData.toMutablePreferences().apply {
            this[LAST_POSITION] = musicState["position"]?.jsonPrimitive?.longOrNull ?: 0L
            this[LAST_MUSIC_STATE] = JsonObject(musicState - "position").toString()
        }
    }

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        currentData.lastMusicStateJson()?.containsKey("position") == true

    private fun Preferences.lastMusicStateJson(): JsonObject? =
        this[LAST_MUSIC_STATE]?.let { runCatching { Json.parseToJsonElement(it).jsonObject }.getOrNull() }
}
