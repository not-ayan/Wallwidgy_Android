package com.notayan.wallwidgy

import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.WallpaperMetadata
import com.notayan.wallwidgy.ui.components.filterInteractiveWallpapers
import org.junit.Assert.assertEquals
import org.junit.Test

class InteractiveSearchTest {
    private val sample = listOf(
        Wallpaper(
            fileName = "sakura-sky",
            fileCacheName = "sakura-sky.webp",
            fileMainName = "sakura-sky.png",
            resolution = "4K",
            orientation = "Mobile",
            category = "#anime",
            data = WallpaperMetadata(
                title = "Sakura Sunset",
                tags = listOf("cherry-blossom", "sky", "pink"),
                mood = "calm"
            )
        ),
        Wallpaper(
            fileName = "minimal-grid",
            fileCacheName = "minimal-grid.webp",
            fileMainName = "minimal-grid.png",
            resolution = "4K",
            orientation = "Desktop",
            category = "#minimal",
            data = WallpaperMetadata(
                title = "Minimalist Grid",
                tags = listOf("amoled", "dark", "clean"),
                mood = "minimal"
            )
        )
    )

    @Test
    fun filtersByPlatformTagAndMultiTermQuery() {
        val mobileAnime = filterInteractiveWallpapers(sample, query = "sakura pink", platformFilter = "Mobile", activeTag = "Anime")
        assertEquals(listOf("sakura-sky"), mobileAnime.map { it.fileName })

        val desktopMinimal = filterInteractiveWallpapers(sample, query = "", platformFilter = "Desktop", activeTag = "AMOLED")
        assertEquals(listOf("minimal-grid"), desktopMinimal.map { it.fileName })

        val all = filterInteractiveWallpapers(sample, query = "", platformFilter = null, activeTag = null)
        assertEquals(2, all.size)
    }
}
