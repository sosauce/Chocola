package com.sosauce.chocola.core.domain.library

import android.icu.text.Collator
import android.icu.text.RuleBasedCollator
import androidx.compose.ui.util.fastFilter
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
import java.text.Normalizer
import java.util.Locale
import java.util.regex.PatternSyntaxException

private val accentsRegex = Regex("\\p{InCombiningDiacriticalMarks}+")

private fun String.unaccent() =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(accentsRegex, "")

private fun matcher(query: String, regex: Boolean, matchCase: Boolean): (String) -> Boolean {
    val cleanQuery = query.unaccent()
    if (!regex) return { it.unaccent().contains(cleanQuery, ignoreCase = !matchCase) }

    val pattern = try {
        cleanQuery.regex(matchCase)
    } catch (_: PatternSyntaxException) {
        return { false }
    }
    return { pattern.containsMatchIn(it.unaccent()) }
}

fun List<CuteTrack>.search(
    query: String,
    searchSettings: SearchSettings,
): List<CuteTrack> {
    val matches = matcher(query, searchSettings.regex, searchSettings.matchCase)
    return fastFilter { matches(it.title) || matches(it.artist) }
}


fun List<Album>.ordered(
    sort: AlbumSort,
    regex: Boolean,
    matchCase: Boolean,
    ascending: Boolean,
    query: String
): List<Album> {
    val matches = matcher(query, regex, matchCase)

    return filter { matches(it.name) || matches(it.artist) }
        .sortedBy {
            when (sort) {
                AlbumSort.NAME -> it.name.unaccent()
                AlbumSort.ARTIST -> it.artist.unaccent()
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
    val matches = matcher(query, regex, matchCase)
    val filtered = filter { matches(it.name) }

    return when (sort) {
        ArtistSort.NAME -> filtered.sortedBy { it.name.unaccent() }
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
