package com.notayan.wallwidgy

import com.notayan.wallwidgy.community.CommunitySubmission
import com.notayan.wallwidgy.community.aspectRatioForSubmission
import com.notayan.wallwidgy.community.communityRowAspectRatios
import com.notayan.wallwidgy.community.cleanTitleFromFilename
import com.notayan.wallwidgy.community.deriveResolutionLabel
import com.notayan.wallwidgy.community.extractDominantHexColorsFromPixels
import com.notayan.wallwidgy.community.needsAuthHeaderForUrl
import com.notayan.wallwidgy.community.parseHexColorOrNull
import com.notayan.wallwidgy.community.resolveMediaUrl
import com.notayan.wallwidgy.community.splitCommaList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityModelsTest {

    @Test
    fun cleanTitleFromFilenameFormatsHumanReadableTitle() {
        assertEquals("Kyoto Night Shrine", cleanTitleFromFilename("kyoto-night_shrine.webp"))
        assertEquals("", cleanTitleFromFilename("   "))
    }

    @Test
    fun deriveResolutionLabelClassifiesCommonTiers() {
        assertEquals("4K UHD", deriveResolutionLabel(2160, 3840))
        assertEquals("2K QHD", deriveResolutionLabel(1440, 2560))
        assertEquals("Full HD", deriveResolutionLabel(1080, 1920))
        assertEquals("800×600", deriveResolutionLabel(800, 600))
    }

    @Test
    fun extractDominantHexColorsReturnsDistinctColorsAndPaletteName() {
        val pixels = IntArray(100) { idx ->
            when {
                idx < 60 -> 0xFF103070.toInt() // dominant deep blue
                idx < 85 -> 0xFFE86A30.toInt() // warm accent
                else -> 0xFF101010.toInt() // dark neutral
            }
        }
        val (hexes, paletteName) = extractDominantHexColorsFromPixels(pixels, maxColors = 5)
        assertTrue(hexes.size >= 2)
        assertTrue(hexes.all { it.matches(Regex("^#[0-9A-F]{6}$")) })
        assertEquals("Midnight Blue", paletteName)
    }

    @Test
    fun splitCommaListDeduplicatesAndCaps() {
        val result = splitCommaList("neon, Rain, neon , cyber, minimal", maxItems = 3)
        assertEquals(listOf("neon", "Rain", "cyber"), result)
    }

    @Test
    fun mediaUrlHelpersHandleRelativeAndAuthenticatedUrls() {
        val resolved = resolveMediaUrl("/api/v1/app/community/abc/media?variant=thumb", "https://wallwidgy.app/")
        assertEquals("https://wallwidgy.app/api/v1/app/community/abc/media?variant=thumb", resolved)
        assertTrue(needsAuthHeaderForUrl(resolved))
        assertFalse(needsAuthHeaderForUrl("https://pub-73f5ec1652b74ed9a983e54b1917e9f0.r2.dev/public/abc/thumb.webp"))
    }

    @Test
    fun galleryRowsShareHeightAndPreserveTheLastUnpairedThumbnail() {
        val first = CommunitySubmission(
            id = "1", title = "Portrait", category = "Nature",
            width = 1080, height = 1920, fullUrl = "u", thumbUrl = "t"
        )
        val second = first.copy(id = "2", height = 1919)
        val last = first.copy(id = "3", width = 1600, height = 1000)
        val rows = communityRowAspectRatios(listOf(first, second, last), 2)
        assertEquals(2, rows.size)
        assertTrue(rows.first() in aspectRatioForSubmission(first)..aspectRatioForSubmission(second))
        assertEquals(1.6f, rows.last(), 0.001f)
    }

    @Test
    fun hexParsingAndAspectRatioStaySafe() {
        assertNotNull(parseHexColorOrNull("#AABBCC"))
        assertNull(parseHexColorOrNull("invalid"))

        val tall = CommunitySubmission(
            id = "1",
            title = "Tall",
            category = "Nature",
            width = 1000,
            height = 4000,
            fullUrl = "u",
            thumbUrl = "t"
        )
        assertEquals(0.55f, aspectRatioForSubmission(tall), 0.001f)
    }
}
