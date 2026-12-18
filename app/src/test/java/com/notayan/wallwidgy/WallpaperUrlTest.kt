package com.notayan.wallwidgy

import com.notayan.wallwidgy.data.Wallpaper
import com.notayan.wallwidgy.data.cacheUrl
import com.notayan.wallwidgy.data.mainUrl
import com.notayan.wallwidgy.network.WallpaperApi
import org.junit.Assert.assertEquals
import org.junit.Test

class WallpaperUrlTest {
    @Test
    fun wallpaperUrlsEncodeSpacesAndEmojiWhilePreservingStandardNames() {
        val clean = Wallpaper(
            fileName = "samurai",
            fileCacheName = "samurai.webp",
            fileMainName = "samurai.png"
        )
        assertEquals("${WallpaperApi.BASE_URL}cache/samurai.webp", clean.cacheUrl)
        assertEquals("${WallpaperApi.BASE_URL}main/samurai.png", clean.mainUrl)

        val odd = Wallpaper(
            fileName = "odd",
            fileCacheName = "photo_2026 (4).webp",
            fileMainName = "🍃.png",
            baseUrl = "https://cdn.jsdelivr.net/gh/not-ayan/storage@main"
        )
        assertEquals("https://cdn.jsdelivr.net/gh/not-ayan/storage@main/cache/photo_2026%20%284%29.webp", odd.cacheUrl)
        assertEquals("https://cdn.jsdelivr.net/gh/not-ayan/storage@main/main/%F0%9F%8D%83.png", odd.mainUrl)
    }
}
