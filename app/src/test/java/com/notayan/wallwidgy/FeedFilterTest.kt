package com.notayan.wallwidgy

import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.ui.viewmodel.buildFeedFilterKey
import com.notayan.wallwidgy.ui.viewmodel.pickRandomHeroWallpapers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FeedFilterTest {

    @Test
    fun buildFeedFilterKeyChangesAcrossCategoryOrientationQueryAndRandomSort() {
        val allKey = buildFeedFilterKey(orientation = null, categories = emptySet(), query = "")
        val animeKey = buildFeedFilterKey(orientation = null, categories = setOf("#Anime"), query = "")
        val multiCategoryOrderA = buildFeedFilterKey("Mobile", setOf("#Nature", "#Anime"), "")
        val multiCategoryOrderB = buildFeedFilterKey("Mobile", setOf("#Anime", "#Nature"), "")
        val queryKey = buildFeedFilterKey(null, emptySet(), "neon")
        val randKeyA = buildFeedFilterKey(null, emptySet(), "", isRandomSort = true, randomSeed = 101L)
        val randKeyB = buildFeedFilterKey(null, emptySet(), "", isRandomSort = true, randomSeed = 202L)

        assertEquals("all___ordered", allKey)
        assertNotEquals(allKey, animeKey)
        assertEquals(multiCategoryOrderA, multiCategoryOrderB)
        assertNotEquals(allKey, queryKey)
        assertNotEquals(allKey, randKeyA)
        assertNotEquals(randKeyA, randKeyB)
    }

    @Test
    fun pickRandomHeroWallpapersPicksDistinctRandomSubset() {
        val all = (1..50).map { i ->
            Wallpaper(
                fileName = "wall_$i.jpg",
                fileCacheName = "wall_$i.jpg",
                fileMainName = "wall_$i.jpg"
            )
        }
        val sampleA = pickRandomHeroWallpapers(all, count = 6, random = Random(11L))
        val sampleB = pickRandomHeroWallpapers(all, count = 6, random = Random(99L))

        assertEquals(6, sampleA.size)
        assertEquals(6, sampleA.map { it.fileName }.toSet().size)
        assertEquals(6, sampleB.size)
        assertTrue(sampleA.map { it.fileName } != sampleB.map { it.fileName })
    }
}
