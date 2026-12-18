package com.notayan.wallwidgy.network

object WallpaperApi {
    const val BASE_URL = "https://raw.githubusercontent.com/not-ayan/storage/main/"
    const val MIRROR_BASE_URL = "https://cdn.jsdelivr.net/gh/not-ayan/storage@main/"
    val MIRROR_BASE_URLS = listOf(
        MIRROR_BASE_URL,
        "https://fastly.jsdelivr.net/gh/not-ayan/storage@main/",
        "https://gcore.jsdelivr.net/gh/not-ayan/storage@main/"
    )
}
