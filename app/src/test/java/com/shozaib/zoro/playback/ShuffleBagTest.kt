package com.shozaib.zoro.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShuffleBagTest {
    private val songs = (1..20).toList()

    @Test fun bagContainsEveryItemExactlyOnce() {
        repeat(200) { seed ->
            val bag = ShuffleBag.shuffled(songs, { it }, random = Random(seed))
            assertEquals(songs, bag.sorted())
        }
    }

    @Test fun startWithIsFirstAndRestIsComplete() {
        repeat(200) { seed ->
            val bag = ShuffleBag.shuffled(songs, { it }, startWith = 9, random = Random(seed))
            assertEquals(9, bag.first())
            assertEquals(songs, bag.sorted())
        }
    }

    @Test fun avoidFirstIsHonoured() {
        repeat(500) { seed ->
            val bag = ShuffleBag.shuffled(songs, { it }, avoidFirst = 7, random = Random(seed))
            assertNotEquals(7, bag.first())
            assertEquals(songs, bag.sorted())
        }
    }

    @Test fun consecutiveRoundsAreEachCompleteAndNeverRepeatAtBoundary() {
        val rnd = Random(42)
        var last: Int? = null
        repeat(300) {
            val bag = ShuffleBag.shuffled(songs, { it }, avoidFirst = last, random = rnd)
            assertEquals(songs, bag.sorted())          // no song twice before all have played
            if (last != null) assertNotEquals(last, bag.first())
            last = bag.last()
        }
    }

    @Test fun firstSongIsActuallyRandom() {
        val seen = HashSet<Int>()
        repeat(2000) { seed -> seen += ShuffleBag.shuffled(songs, { it }, random = Random(seed)).first() }
        assertEquals(songs.toSet(), seen)
    }

    @Test fun orderIsNotJustIdentityOrReverse() {
        val bag = ShuffleBag.shuffled(songs, { it }, random = Random(1))
        assertTrue(bag != songs && bag != songs.reversed())
    }

    @Test fun smallLists() {
        assertEquals(emptyList<Int>(), ShuffleBag.shuffled(emptyList<Int>(), { it }))
        assertEquals(listOf(5), ShuffleBag.shuffled(listOf(5), { it }, avoidFirst = 5))
        assertEquals(listOf(2, 1).sorted(), ShuffleBag.shuffled(listOf(1, 2), { it }, avoidFirst = 1).sorted())
        assertEquals(2, ShuffleBag.shuffled(listOf(1, 2), { it }, avoidFirst = 1).first())
    }
}
