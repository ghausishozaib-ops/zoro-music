@file:OptIn(UnstableApi::class)

package com.shozaib.zoro.playback

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.source.ShuffleOrder

/**
 * ExoPlayer's built-in shuffle can't guarantee "play everything once, then reshuffle", so ZORO
 * does the shuffling itself (see [ShuffleBag] / [PlaybackService]) and physically re-orders the
 * queue. ExoPlayer's own shuffle order is therefore just the identity: next = index + 1.
 * The shuffleModeEnabled flag is kept purely as the on/off state shared with every controller
 * (app UI, notification, lock screen, Bluetooth).
 */
class IdentityShuffleOrder(private val length: Int) : ShuffleOrder {
    override fun getLength() = length
    override fun getNextIndex(index: Int) = if (index + 1 < length) index + 1 else C.INDEX_UNSET
    override fun getPreviousIndex(index: Int) = if (index - 1 >= 0) index - 1 else C.INDEX_UNSET
    override fun getLastIndex() = if (length > 0) length - 1 else C.INDEX_UNSET
    override fun getFirstIndex() = if (length > 0) 0 else C.INDEX_UNSET
    override fun cloneAndInsert(insertionIndex: Int, insertionCount: Int): ShuffleOrder =
        IdentityShuffleOrder(length + insertionCount)
    override fun cloneAndRemove(indexFrom: Int, indexToExclusive: Int): ShuffleOrder =
        IdentityShuffleOrder(length - (indexToExclusive - indexFrom))
    override fun cloneAndClear(): ShuffleOrder = IdentityShuffleOrder(0)
}
