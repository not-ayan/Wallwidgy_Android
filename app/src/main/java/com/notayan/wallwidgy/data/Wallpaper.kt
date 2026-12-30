package com.notayan.wallwidgy.data

import androidx.compose.runtime.Immutable
import com.notayan.wallwidgy.network.WallpaperApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class Wallpaper(
    @SerialName("file_name") val fileName: String,
    @SerialName("file_cache_name") val fileCacheName: String,
    @SerialName("file_main_name") val fileMainName: String,
    val width: Int = 0,
    val height: Int = 0,
    val resolution: String = "",
    val orientation: String = "",
    val timestamp: String = "",
    val category: String = "",
    val data: WallpaperMetadata? = null,
    val baseUrl: String? = null
)

private val HEX_CHARS = "0123456789ABCDEF".toCharArray()

internal fun encodeUrlPathSegment(segment: String): String {
    var needsEncoding = false
    for (i in segment.indices) {
        val c = segment[i]
        val safe = (c in 'a'..'z') || (c in 'A'..'Z') || (c in '0'..'9') ||
            c == '-' || c == '_' || c == '.' || c == '~' || c == '%'
        if (!safe) {
            needsEncoding = true
            break
        }
    }
    if (!needsEncoding) return segment

    val bytes = segment.toByteArray(Charsets.UTF_8)
    val sb = StringBuilder(bytes.size + 8)
    for (b in bytes) {
        val v = b.toInt() and 0xFF
        val safe = (v in 'a'.code..'z'.code) || (v in 'A'.code..'Z'.code) || (v in '0'.code..'9'.code) ||
            v == '-'.code || v == '_'.code || v == '.'.code || v == '~'.code || v == '%'.code
        if (safe) {
            sb.append(v.toChar())
        } else {
            sb.append('%')
            sb.append(HEX_CHARS[v ushr 4])
            sb.append(HEX_CHARS[v and 0x0F])
        }
    }
    return sb.toString()
}

private fun resolvedBaseUrl(baseUrl: String?): String {
    if (baseUrl.isNullOrBlank()) return WallpaperApi.BASE_URL
    return if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
}

val Wallpaper.cacheUrl: String
    get() = "${resolvedBaseUrl(baseUrl)}cache/${encodeUrlPathSegment(fileCacheName)}"

val Wallpaper.mainUrl: String
    get() = "${resolvedBaseUrl(baseUrl)}main/${encodeUrlPathSegment(fileMainName)}"

@Immutable
@Serializable
data class WallpaperCharacterDetails(
    @SerialName("hair_color") val hairColor: String? = null,
    @SerialName("eye_color") val eyeColor: String? = null,
    @SerialName("clothing_style") val clothingStyle: String? = null,
    val pose: String? = null,
    @SerialName("facial_expression") val facialExpression: String? = null
)

@Immutable
@Serializable
data class WallpaperMetadata(
    val title: String? = null,
    val author: String? = null,
    @SerialName("art_style") val artStyle: String? = null,
    val series: String? = null,
    @SerialName("character_names") val characterNames: List<String>? = null,
    @SerialName("primary_colors") val primaryColors: List<String>? = null,
    @SerialName("secondary_colors") val secondaryColors: List<String>? = null,
    @SerialName("color_palette") val colorPalette: String? = null,
    val mood: String? = null,
    val category: String? = null,
    val technique: String? = null,
    val environment: String? = null,
    val lighting: String? = null,
    val composition: String? = null,
    @SerialName("art_quality") val artQuality: String? = null,
    @SerialName("style_influences") val styleInfluences: List<String>? = null,
    val objects: List<String>? = null,
    val textures: List<String>? = null,
    val type: String? = null,
    @SerialName("character_details") val characterDetails: WallpaperCharacterDetails? = null,
    val tags: List<String>? = null,
    @SerialName("scene_description") val sceneDescription: String? = null
)
