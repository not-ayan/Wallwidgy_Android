package com.notayan.wallwidgy

import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.WallpaperMetadata
import com.notayan.wallwidgy.network.WallpaperApi
import com.notayan.wallwidgy.network.buildIndexTargets
import com.notayan.wallwidgy.worker.FolderImageEntry
import com.notayan.wallwidgy.worker.extractFolderDisplayName
import com.notayan.wallwidgy.worker.filterRotationCandidates
import com.notayan.wallwidgy.worker.isSupportedImageDocument
import com.notayan.wallwidgy.worker.orderedFolderImages
import com.notayan.wallwidgy.worker.orderedWallpaperCandidates
import com.notayan.wallwidgy.worker.pickFolderImage
import com.notayan.wallwidgy.worker.pickNextWallpaper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class AutoWallpaperSelectorTest {

    private fun wp(
        fileName: String,
        orientation: String = "Mobile",
        category: String = "#nature",
        primaryColors: List<String>? = null,
        colorPalette: String? = null
    ) = Wallpaper(
        fileName = fileName,
        fileCacheName = fileName,
        fileMainName = fileName,
        orientation = orientation,
        category = category,
        data = WallpaperMetadata(
            primaryColors = primaryColors,
            colorPalette = colorPalette
        )
    )

    @Test
    fun buildIndexTargetsNormalizesUrlsAndFiltersDisabled() {
        val targets = buildIndexTargets(
            defaultEnabled = true,
            custom = setOf(
                "https://example.com/repo",
                "https://example.com/slash/",
                "https://example.com/full/index.json",
                "https://example.com/disabled"
            ),
            enabledCustom = setOf(
                "https://example.com/repo",
                "https://example.com/slash/",
                "https://example.com/full/index.json"
            )
        )

        assertEquals(
            listOf(
                "${WallpaperApi.BASE_URL}index.json" to null,
                "https://example.com/repo/index.json" to "https://example.com/repo/",
                "https://example.com/slash/index.json" to "https://example.com/slash/",
                "https://example.com/full/index.json" to "https://example.com/full/"
            ),
            targets
        )
    }

    @Test
    fun filterRotationCandidatesExcludesDesktopAndAppliesModesWithFallback() {
        val desktop = wp("desk.jpg", orientation = "Desktop", category = "Anime")
        val animeFav = wp("a.jpg", category = "#Anime", primaryColors = listOf("#Blue"))
        val natureColor = wp("b.jpg", category = "Nature", colorPalette = "Red")
        val all = listOf(desktop, animeFav, natureColor)

        assertEquals(listOf(animeFav), filterRotationCandidates(all, "favorites", "", setOf("a.jpg")))
        assertEquals(listOf(animeFav), filterRotationCandidates(all, "favorites", "", setOf("A.PNG")))
        assertEquals(listOf(desktop), filterRotationCandidates(all, "favorites", "", setOf("desk.jpg")))
        assertEquals(emptyList<Wallpaper>(), filterRotationCandidates(all, "favorites", "", emptySet()))
        assertEquals(emptyList<Wallpaper>(), filterRotationCandidates(all, "favorites", "", setOf("missing.jpg")))
        assertEquals(listOf(animeFav), filterRotationCandidates(all, "category", "anime", emptySet()))
        assertEquals(listOf(natureColor), filterRotationCandidates(all, "color", "#red", emptySet()))
        assertEquals(listOf(animeFav, natureColor), filterRotationCandidates(all, "category", "missing", emptySet()))
        assertEquals(emptyList<Wallpaper>(), filterRotationCandidates(listOf(desktop), "random", "", emptySet()))
    }

    @Test
    fun pickNextWallpaperAvoidsImmediateRepeatWhenPoolHasMultiple() {
        val first = wp("one.jpg")
        val second = wp("two.jpg")
        val rng = Random(0)

        repeat(20) {
            val picked = pickNextWallpaper(listOf(first, second), lastFileName = "one.jpg", random = rng)
            assertNotEquals("one.jpg", picked?.fileName)
            assertEquals("two.jpg", picked?.fileName)
        }

        assertEquals("one.jpg", pickNextWallpaper(listOf(first), lastFileName = "one.jpg", random = rng)?.fileName)
        assertNull(pickNextWallpaper(emptyList(), lastFileName = "one.jpg", random = rng))
    }

    @Test
    fun pickNextWallpaperExcludesHomeWallpaperForLockScreen() {
        val home = wp("home.jpg", category = "#Anime")
        val lock = wp("lock.jpg", category = "#Nature")
        val rng = Random(0)

        repeat(20) {
            val picked = pickNextWallpaper(
                candidates = listOf(home, lock),
                lastFileName = "lock.jpg",
                excludeFileName = "home.jpg",
                random = rng
            )
            assertEquals("lock.jpg", picked?.fileName)
        }
    }

    @Test
    fun pickNextWallpaperAdvancesInOrderWhenSequential() {
        val a = wp("a.jpg")
        val b = wp("b.jpg")
        val c = wp("c.jpg")
        val pool = listOf(a, b, c)

        assertEquals(a, pickNextWallpaper(pool, lastFileName = null, sequential = true))
        assertEquals(b, pickNextWallpaper(pool, lastFileName = "a.jpg", sequential = true))
        assertEquals(c, pickNextWallpaper(pool, lastFileName = "b.jpg", sequential = true))
        assertEquals(a, pickNextWallpaper(pool, lastFileName = "c.jpg", sequential = true))
    }

    @Test
    fun folderHelpersParseTreeUriAndPickImagesReliably() {
        assertEquals(
            "Pictures/Wallpapers",
            extractFolderDisplayName("content://com.android.externalstorage.documents/tree/primary%3APictures%2FWallpapers")
        )
        assertEquals("No folder selected", extractFolderDisplayName(""))

        assertEquals(true, isSupportedImageDocument("image/webp", "photo"))
        assertEquals(true, isSupportedImageDocument("application/octet-stream", "sunset.PNG"))
        assertEquals(false, isSupportedImageDocument("text/plain", "notes.txt"))

        val e1 = FolderImageEntry("content://tree/doc/1", "01.png")
        val e2 = FolderImageEntry("content://tree/doc/2", "02.png")
        val entries = listOf(e1, e2)

        assertEquals(e2, pickFolderImage(entries, lastUri = e1.uriString, sequential = true))
        assertEquals(e1, pickFolderImage(entries, lastUri = e2.uriString, sequential = true))
        assertEquals(e2, pickFolderImage(entries, lastUri = null, sequential = false, excludeUri = e1.uriString))
    }

    @Test
    fun orderedCandidatesProvideSequentialWrapAroundAndFallbackChain() {
        val a = wp("a.jpg")
        val b = wp("b.jpg")
        val c = wp("c.jpg")
        val ordered = orderedWallpaperCandidates(
            candidates = listOf(a, b, c),
            lastFileName = "a.jpg",
            sequential = true
        )
        assertEquals(listOf(b, c, a), ordered)

        val e1 = FolderImageEntry("content://tree/doc/1", "01.png")
        val e2 = FolderImageEntry("content://tree/doc/2", "02.png")
        val e3 = FolderImageEntry("content://tree/doc/3", "03.png")
        assertEquals(
            listOf(e3, e1, e2),
            orderedFolderImages(
                entries = listOf(e1, e2, e3),
                lastUri = e2.uriString,
                sequential = true
            )
        )
    }
}
