package com.shozaib.zoro.playback

import kotlin.random.Random

/**
 * Non-repeating shuffle ("shuffle bag") built on Fisher-Yates.
 *
 * One call = one full bag: every item exactly once, in uniformly random order.
 * The player draws bag after bag, so no song repeats until all songs have played,
 * and a fresh random sequence starts automatically afterwards.
 */
object ShuffleBag {
    /**
     * @param startWith key of the item that must come first (the rest is shuffled uniformly)
     * @param avoidFirst key that must NOT come first (used between bags so the last song of
     *                   one round is never the first of the next, when there is a choice)
     */
    fun <T, K> shuffled(
        items: List<T>,
        key: (T) -> K,
        startWith: K? = null,
        avoidFirst: K? = null,
        random: Random = Random.Default,
    ): List<T> {
        if (items.size <= 1) return items.toList()
        val pool = items.toMutableList()

        var head: T? = null
        if (startWith != null) {
            val i = pool.indexOfFirst { key(it) == startWith }
            if (i >= 0) head = pool.removeAt(i)
        }

        // Fisher-Yates
        for (i in pool.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = pool[i]; pool[i] = pool[j]; pool[j] = tmp
        }

        if (head != null) {
            pool.add(0, head)
            return pool
        }
        if (avoidFirst != null && pool.size > 1 && key(pool[0]) == avoidFirst) {
            val j = 1 + random.nextInt(pool.size - 1)
            val tmp = pool[0]; pool[0] = pool[j]; pool[j] = tmp
        }
        return pool
    }
}
