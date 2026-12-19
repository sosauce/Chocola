package com.sosauce.chocola.core.domain.player

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

/** Inserts a track immediately after the current item without changing the current track. */
fun Player.playNextSafely(item: MediaItem) {
    shuffleModeEnabled = false
    if (currentMediaItem?.mediaId == item.mediaId) return

    val existingIndex = (0 until mediaItemCount).firstOrNull {
        getMediaItemAt(it).mediaId == item.mediaId
    }
    if (existingIndex != null) removeMediaItem(existingIndex)

    val insertionIndex = (currentMediaItemIndex + 1).coerceIn(0, mediaItemCount)
    addMediaItem(insertionIndex, item)
}
