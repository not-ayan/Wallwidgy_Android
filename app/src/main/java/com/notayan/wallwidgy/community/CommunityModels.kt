package com.notayan.wallwidgy.community

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

val COMMUNITY_CATEGORIES = listOf(
    "Abstract",
    "Amoled",
    "Anime",
    "Architecture",
    "Art",
    "Cyberpunk",
    "Dark",
    "Gaming",
    "Minimal",
    "Nature",
    "Portrait",
    "Scenery",
    "Sci-Fi",
    "Vehicles",
    "Other"
)

val COMMUNITY_MOODS = listOf(
    "Calm", "Dark", "Moody", "Vibrant", "Warm", "Minimal", "Dreamy", "Dramatic"
)

val COMMUNITY_ART_STYLES = listOf(
    "Illustration", "Photography", "3D Render", "Digital Art", "Minimal Vector", "Painting", "Pixel Art"
)

val COMMUNITY_REJECT_REASONS = listOf(
    "Low resolution",
    "Watermark or signature",
    "Duplicate upload",
    "NSFW or off-topic",
    "Missing creator credit"
)

val COMMUNITY_REPORT_REASONS = listOf(
    "copyright" to "Copyright / wrong credit",
    "nsfw" to "NSFW content",
    "spam" to "Spam or duplicate",
    "other" to "Other issue"
)

@Immutable
@Serializable
data class CommunityAuthor(
    val id: String = "",
    val name: String = "Curator",
    val handle: String? = null,
    val avatarUrl: String? = null
)

@Immutable
@Serializable
data class CommunitySubmission(
    val id: String,
    val author: CommunityAuthor = CommunityAuthor(),
    val title: String,
    val category: String,
    val orientation: String = "Mobile",
    val resolution: String = "",
    val series: String? = null,
    val characterNames: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val artStyle: String? = null,
    val mood: String? = null,
    val description: String? = null,
    val sourceUrl: String? = null,
    val primaryColors: List<String> = emptyList(),
    val colorPalette: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "image/jpeg",
    val fileSize: Long = 0L,
    val fullUrl: String,
    val thumbUrl: String,
    val status: String = "pending",
    val rejectReason: String? = null,
    val likeCount: Int = 0,
    val downloadCount: Int = 0,
    val reportCount: Int = 0,
    val likedByMe: Boolean = false,
    val isOwner: Boolean = false,
    val reviewedAt: Long? = null,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
data class CommunityListResponse(
    val items: List<CommunitySubmission> = emptyList(),
    val total: Int = 0,
    val isAdmin: Boolean = false
)

@Immutable
@Serializable
data class CommunityConfig(
    val notice: String = "",
    val rules: List<String> = emptyList(),
    val updatedAt: Long = 0L
)

/**
 * Unwraps accidentally double-encoded JSON array strings in tags/characters
 * (e.g. `["hashira"` and `"anime"]` -> `hashira`, `anime`).
 */
fun List<String>.cleanedMetadataItems(): List<String> {
    val out = mutableListOf<String>()
    for (raw in this) {
        val cleaned = raw
            .trim()
            .trim('[', ']', '"', '\'')
            .trim()
            .removePrefix("#")
            .trim()
        if (cleaned.isNotEmpty() && cleaned !in out) {
            out.add(cleaned)
        }
    }
    return out
}

@Serializable
data class CommunityMineResponse(
    val items: List<CommunitySubmission> = emptyList(),
    val isAdmin: Boolean = false
)

@Serializable
data class CommunityUploadResponse(
    val submission: CommunitySubmission
)

@Serializable
data class CommunityLikeResponse(
    val liked: Boolean,
    val likeCount: Int
)

@Serializable
data class CommunityReportRequest(
    val reason: String,
    val details: String? = null
)

@Serializable
data class CommunityReportResponse(
    val reportCount: Int = 0,
    val autoHidden: Boolean = false
)

@Immutable
@Serializable
data class CommunityAdminCounts(
    val pending: Int = 0,
    val reported: Int = 0,
    val approved: Int = 0,
    val rejected: Int = 0
)

@Serializable
data class CommunityAdminQueueResponse(
    val items: List<CommunitySubmission> = emptyList(),
    val counts: CommunityAdminCounts = CommunityAdminCounts()
)

@Serializable
data class CommunityMetadataPatch(
    val title: String? = null,
    val category: String? = null,
    val series: String? = null,
    val characterNames: List<String>? = null,
    val tags: List<String>? = null,
    val artStyle: String? = null,
    val mood: String? = null,
    val description: String? = null
)

@Serializable
data class CommunityReviewRequest(
    val id: String,
    val action: String,
    val rejectReason: String? = null,
    val metadata: CommunityMetadataPatch? = null
)

@Serializable
data class CommunityReviewResponse(
    val item: CommunitySubmission
)

@Immutable
@Serializable
data class CommunityBan(
    val userId: String,
    val authorName: String? = null,
    val authorHandle: String? = null,
    val reason: String? = null,
    val bannedBy: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class CommunityBansResponse(
    val items: List<CommunityBan> = emptyList()
)

@Serializable
data class CommunityBanRequest(
    val userId: String,
    val authorName: String? = null,
    val authorHandle: String? = null,
    val reason: String? = null
)

fun cleanTitleFromFilename(rawName: String?): String {
    if (rawName.isNullOrBlank()) return ""
    val withoutExt = rawName.replace(Regex("\\.[^/.]+$"), "")
    val spaced = withoutExt.replace(Regex("[-_]+"), " ").replace(Regex("\\s+"), " ").trim()
    if (spaced.isBlank()) return ""
    return spaced.take(60).split(" ").joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

fun deriveResolutionLabel(width: Int, height: Int): String {
    val maxDim = max(width, height)
    val minDim = min(width, height)
    return when {
        maxDim >= 3800 || minDim >= 2100 -> "4K UHD"
        maxDim >= 2500 || minDim >= 1400 -> "2K QHD"
        maxDim >= 1900 || minDim >= 1000 -> "Full HD"
        else -> "${width}×${height}"
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    if (bytes < 1024L * 1024L) return "${max(1L, bytes / 1024L)} KB"
    return String.format(java.util.Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
}

fun resolveMediaUrl(rawUrl: String, baseUrl: String): String {
    if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) return rawUrl
    return "${baseUrl.trimEnd('/')}/${rawUrl.trimStart('/')}"
}

fun needsAuthHeaderForUrl(url: String): Boolean {
    return url.contains("/api/v1/app/community/") && url.contains("/media")
}

private data class ColorBucket(var count: Int = 0, var r: Long = 0, var g: Long = 0, var b: Long = 0)

fun extractDominantHexColorsFromPixels(argbPixels: IntArray, maxColors: Int = 5): Pair<List<String>, String> {
    if (argbPixels.isEmpty()) return emptyList<String>() to "Neutral"
    val buckets = HashMap<Int, ColorBucket>()
    val step = max(1, argbPixels.size / 4000)

    var i = 0
    while (i < argbPixels.size) {
        val px = argbPixels[i]
        val alpha = (px ushr 24) and 0xFF
        if (alpha >= 200) {
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF
            val key = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
            val bucket = buckets.getOrPut(key) { ColorBucket() }
            bucket.count++
            bucket.r += r
            bucket.g += g
            bucket.b += b
        }
        i += step
    }

    val sorted = buckets.values.sortedByDescending { it.count }
    val picked = mutableListOf<Triple<Double, Double, Double>>()
    for (bucket in sorted) {
        val avg = Triple(
            bucket.r.toDouble() / bucket.count,
            bucket.g.toDouble() / bucket.count,
            bucket.b.toDouble() / bucket.count
        )
        val distinct = picked.all { existing ->
            val dr = existing.first - avg.first
            val dg = existing.second - avg.second
            val db = existing.third - avg.third
            sqrt(dr * dr + dg * dg + db * db) >= 42.0
        }
        if (distinct) {
            picked.add(avg)
            if (picked.size >= maxColors) break
        }
    }
    if (picked.isEmpty() && sorted.isNotEmpty()) {
        val first = sorted.first()
        picked.add(
            Triple(
                first.r.toDouble() / first.count,
                first.g.toDouble() / first.count,
                first.b.toDouble() / first.count
            )
        )
    }

    val hexes = picked.map { (r, g, b) ->
        String.format(
            java.util.Locale.US,
            "#%02X%02X%02X",
            r.roundToInt().coerceIn(0, 255),
            g.roundToInt().coerceIn(0, 255),
            b.roundToInt().coerceIn(0, 255)
        )
    }
    return hexes to inferPaletteName(picked)
}

private fun inferPaletteName(colors: List<Triple<Double, Double, Double>>): String {
    if (colors.isEmpty()) return "Neutral"
    val avgLum = colors.map { (r, g, b) -> 0.2126 * r + 0.7152 * g + 0.0722 * b }.average()
    val (r, g, b) = colors.first()
    val spread = maxOf(r, g, b) - minOf(r, g, b)
    if (spread < 24.0) {
        return when {
            avgLum < 70.0 -> "Obsidian Monochrome"
            avgLum > 190.0 -> "Soft Neutral"
            else -> "Graphite"
        }
    }
    return when {
        r > g && r > b -> if (avgLum < 90.0) "Deep Crimson" else "Warm Terracotta"
        b > r && b > g -> if (avgLum < 90.0) "Midnight Blue" else "Cool Azure"
        g > r && g > b -> if (avgLum < 90.0) "Forest Shadow" else "Botanical Green"
        r > b && g > b -> "Warm Amber"
        else -> "Dusk Violet"
    }
}

fun splitCommaList(raw: String, maxItems: Int): List<String> =
    raw.split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinctBy { it.lowercase() }
        .take(maxItems)

fun parseHexColorOrNull(hex: String): Long? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return 0xFF000000L or rgb
}

internal fun communityRowAspectRatios(items: List<CommunitySubmission>, columns: Int): List<Float> =
    items.chunked(columns) { row ->
        // Balance the crop between the widest and tallest thumbnails in a mixed row.
        val narrow = row.minOf(::aspectRatioForSubmission)
        val wide = row.maxOf(::aspectRatioForSubmission)
        sqrt(narrow * wide)
    }

fun aspectRatioForSubmission(item: CommunitySubmission): Float {
    if (item.width > 0 && item.height > 0) {
        val raw = item.width.toFloat() / item.height.toFloat()
        return raw.coerceIn(0.55f, 1.75f)
    }
    return if (abs(1) == 1 && item.orientation == "Desktop") 1.5f else 0.62f
}
