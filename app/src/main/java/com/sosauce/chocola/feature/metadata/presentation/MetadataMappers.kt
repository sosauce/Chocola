package com.sosauce.chocola.feature.metadata.presentation

import com.kyant.taglib.PropertyMap

fun PropertyMap.toModifiableMap(separator: String = ", "): MutableMap<String, String?> {
    return mutableMapOf(
        "TITLE" to this["TITLE"]?.getOrNull(0),
        "ARTIST" to this["ARTIST"]?.joinToString(separator),
        "ALBUM" to this["ALBUM"]?.getOrNull(0),
        "TRACKNUMBER" to this["TRACKNUMBER"]?.getOrNull(0),
        "DISCNUMBER" to this["DISCNUMBER"]?.getOrNull(0),
        "DATE" to this["DATE"]?.getOrNull(0),
        "GENRE" to this["GENRE"]?.joinToString(separator),
        "LYRICS" to this["LYRICS"]?.getOrNull(0),
        "DATE" to this["DATE"]?.getOrNull(0),
        "REPLAYGAIN_TRACK_GAIN" to this["REPLAYGAIN_TRACK_GAIN"]?.getOrNull(0),
        "REPLAYGAIN_TRACK_PEAK" to this["REPLAYGAIN_TRACK_PEAK"]?.getOrNull(0),
    )
}

fun String?.formatForField(separator: String = ","): Array<String> {
    return this?.split(separator)?.map { it.trim() }?.toTypedArray() ?: arrayOf(this ?: "")
}

data class AudioFileMetadata(
    val title: String?,
    val artist: String?,
    val album: String?,
    val trackNumber: String?,
    val discNumber: String?,
    val date: String?,
    val genre: String?,
    val lyrics: String?,
    val replayGainTrackGain: String?,
    val replayGainTrackPeak: String?
)

fun Map<String, String?>.toAudioFileMetadata(): AudioFileMetadata {
    return AudioFileMetadata(
        title = this["TITLE"],
        artist = this["ARTIST"],
        album = this["ALBUM"],
        trackNumber = this["TRACKNUMBER"],
        discNumber = this["DISCNUMBER"],
        date = this["DATE"],
        genre = this["GENRE"],
        lyrics = this["LYRICS"],
        replayGainTrackGain = this["REPLAYGAIN_TRACK_GAIN"],
        replayGainTrackPeak = this["REPLAYGAIN_TRACK_PEAK"]
    )
}

fun AudioFileMetadata.toPropertyMap(): PropertyMap {
    return hashMapOf(
        "TITLE" to arrayOf(title ?: ""),
        "ARTIST" to arrayOf(artist ?: ""),
        "ALBUM" to arrayOf(album ?: ""),
        "TRACKNUMBER" to arrayOf(trackNumber ?: ""),
        "DISCNUMBER" to arrayOf(discNumber ?: ""),
        "DATE" to arrayOf(date ?: ""),
        "GENRE" to genre.formatForField(),
        "LYRICS" to arrayOf(lyrics ?: ""),
        "REPLAYGAIN_TRACK_GAIN" to arrayOf(replayGainTrackGain ?: ""),
        "REPLAYGAIN_TRACK_PEAK" to arrayOf(replayGainTrackPeak ?: "")
    )
}

fun PropertyMap?.mergedWith(edited: PropertyMap): PropertyMap =
    HashMap(this.orEmpty()).apply {
        edited.forEach { (key, values) ->
            if (values.all { it.isBlank() }) remove(key) else put(key, values)
        }
    }
