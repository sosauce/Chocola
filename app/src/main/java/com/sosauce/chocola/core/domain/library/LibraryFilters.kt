package com.sosauce.chocola.core.domain.library

import android.icu.text.Collator
import android.icu.text.RuleBasedCollator
import com.sosauce.chocola.core.domain.model.Album
import com.sosauce.chocola.core.domain.model.AlbumSort
import com.sosauce.chocola.core.domain.model.Artist
import com.sosauce.chocola.core.domain.model.ArtistSort
import com.sosauce.chocola.core.domain.model.CuteTrack
import com.sosauce.chocola.core.domain.model.SearchSettings
import com.sosauce.chocola.core.domain.model.TrackSort
import com.sosauce.chocola.core.domain.model.TracksSettings
import com.sosauce.chocola.core.domain.util.regex
import com.sosauce.chocola.core.domain.util.thenIf
import java.util.Locale
import java.util.regex.PatternSyntaxException

fun List<CuteTrack>.search(
    query: String,
    searchSettings: SearchSettings,
): List<CuteTrack> {
    val regexPattern = try {
        query.regex(searchSettings.matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }
    return filter { track ->
        if (searchSettings.regex) {
            regexPattern.containsMatchIn(track.title) || regexPattern.containsMatchIn(track.artist)
        } else {
            try {
                track.title.contains(query, !searchSettings.matchCase)
                        || track.artist.contains(query, !searchSettings.matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }
}


fun List<Album>.ordered(
    sort: AlbumSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Album> {
    val regexPattern = try {
        query.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }

    val filtered = this.filter { track ->
        if (regex) {
            regexPattern.containsMatchIn(track.name) || regexPattern.containsMatchIn(track.artist)
        } else {
            try {
                track.name.contains(query, !matchCase)
                        || track.artist.contains(query, !matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }

    return filtered
        .sortedBy {
            when (sort) {
                AlbumSort.NAME -> it.name
                AlbumSort.ARTIST -> it.artist
            }
        }.thenIf(!ascending) { asReversed() }
}

fun List<Artist>.ordered(
    sort: ArtistSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Artist> {
    val regexPattern = try {
        query.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        Regex("")
    }

    val filtered = this.filter { track ->
        if (regex) {
            regexPattern.containsMatchIn(track.name)
        } else {
            try {
                track.name.contains(query, !matchCase)
            } catch (_: PatternSyntaxException) {
                false
            }
        }
    }

    return when (sort) {
        ArtistSort.NAME -> filtered.sortedBy { it.name }
        ArtistSort.NB_ALBUMS -> filtered.sortedBy { it.numberAlbums }
        ArtistSort.NB_TRACKS -> filtered.sortedBy { it.tracks.size }
    }.thenIf(!ascending) { asReversed() }
}


fun List<CuteTrack>.orderAlbumTrackNumber(): List<CuteTrack> {
    return sortedWith(
        compareBy(
            { it.trackNumber == 0 },
            { it.trackNumber }
        )
    )
}

fun List<CuteTrack>.sortByAlbum(): List<CuteTrack> {
    return sortedWith(compareBy({ it.album }, { it.trackNumber }))
}

fun List<CuteTrack>.ordered(settings: TracksSettings): List<CuteTrack> {
    return when (settings.sort) {
        TrackSort.TITLE -> sortedWith(compareBy(getLocaleNaturalComparator()) { it.title })
        TrackSort.ARTIST -> sortedWith(compareBy(getLocaleNaturalComparator()) { it.artist })
        TrackSort.ALBUM -> sortByAlbum()
        TrackSort.YEAR -> sortedBy { it.year }
        TrackSort.DATE_MODIFIED -> sortedBy { it.dateModifiedSeconds }
        TrackSort.AS_ADDED -> this
    }.thenIf(!settings.ascending) { asReversed() }
}

/**
 * Returns a natural sort comparator, taking into account language specific sorting, and numeric, too! (2 before 10)
 */
private fun getLocaleNaturalComparator(locale: Locale = Locale.getDefault()): Comparator<String> {
    val collator = (Collator.getInstance(locale) as RuleBasedCollator).apply {
        numericCollation = true
        strength = Collator.SECONDARY
    }
    return Comparator { s1, s2 -> collator.compare(s1, s2) }
}
