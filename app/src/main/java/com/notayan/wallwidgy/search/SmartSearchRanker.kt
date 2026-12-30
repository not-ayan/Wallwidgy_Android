package com.notayan.wallwidgy.search

import android.graphics.Color
import com.notayan.wallwidgy.data.Wallpaper
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Zero-download local search ranker with cached, pre-normalized metadata docs
 * for fast keystroke scoring across large catalogs (both normal and F-Droid builds).
 */
object SmartSearchRanker {

    private class CachedDoc(
        val dataHash: Int,
        val title: String,
        val series: String,
        val category: String,
        val artStyle: String,
        val mood: String,
        val paletteText: String,
        val technique: String,
        val environment: String,
        val lighting: String,
        val composition: String,
        val type: String,
        val desc: String,
        val fileName: String,
        val orientation: String,
        val tags: List<String>,
        val chars: List<String>,
        val objects: List<String>,
        val textures: List<String>,
        val styleInfluences: List<String>,
        val primaryColors: List<String>,
        val secondaryColors: List<String>,
        val charDetailsText: String,
        val hexColors: List<String>,
        val primaryWords: List<String>
    )

    private val docCache = ConcurrentHashMap<String, CachedDoc>()

    private data class ColorSpec(
        val r: Int,
        val g: Int,
        val b: Int,
        val maxDistance: Int = 110
    )

    private val COLOR_MAP: Map<String, ColorSpec> = mapOf(
        "black" to ColorSpec(12, 12, 12, 65),
        "amoled" to ColorSpec(5, 5, 5, 45),
        "oled" to ColorSpec(5, 5, 5, 45),
        "white" to ColorSpec(245, 245, 245, 70),
        "grey" to ColorSpec(128, 128, 128, 70),
        "gray" to ColorSpec(128, 128, 128, 70),
        "silver" to ColorSpec(192, 192, 200, 75),
        "red" to ColorSpec(210, 45, 45, 105),
        "crimson" to ColorSpec(165, 22, 42, 95),
        "maroon" to ColorSpec(120, 20, 32, 95),
        "burgundy" to ColorSpec(118, 22, 48, 95),
        "pink" to ColorSpec(238, 120, 165, 105),
        "rose" to ColorSpec(225, 95, 130, 100),
        "magenta" to ColorSpec(215, 45, 190, 110),
        "peach" to ColorSpec(245, 175, 135, 95),
        "coral" to ColorSpec(240, 125, 100, 100),
        "orange" to ColorSpec(235, 130, 35, 105),
        "amber" to ColorSpec(235, 170, 35, 95),
        "yellow" to ColorSpec(240, 215, 55, 105),
        "gold" to ColorSpec(215, 175, 55, 95),
        "green" to ColorSpec(55, 175, 75, 110),
        "emerald" to ColorSpec(25, 155, 105, 95),
        "mint" to ColorSpec(125, 225, 185, 95),
        "sage" to ColorSpec(145, 170, 140, 85),
        "lime" to ColorSpec(165, 230, 55, 100),
        "teal" to ColorSpec(25, 145, 145, 95),
        "cyan" to ColorSpec(40, 200, 220, 105),
        "aqua" to ColorSpec(65, 215, 215, 100),
        "blue" to ColorSpec(45, 110, 220, 115),
        "navy" to ColorSpec(22, 40, 95, 85),
        "sky" to ColorSpec(110, 185, 240, 95),
        "indigo" to ColorSpec(70, 60, 175, 100),
        "purple" to ColorSpec(140, 70, 200, 110),
        "violet" to ColorSpec(135, 80, 220, 105),
        "lavender" to ColorSpec(185, 160, 230, 95),
        "brown" to ColorSpec(115, 72, 45, 90),
        "beige" to ColorSpec(220, 205, 175, 80),
        "cream" to ColorSpec(242, 234, 210, 75),
        "warm" to ColorSpec(225, 135, 75, 140),
        "cool" to ColorSpec(75, 145, 215, 140)
    )

    private val NAMED_COLOR_FAMILIES: Map<String, List<String>> = mapOf(
        "blue" to listOf("azure", "navy", "sky", "indigo", "cyan"),
        "red" to listOf("crimson", "maroon", "burgundy", "coral"),
        "green" to listOf("emerald", "lime", "forest", "sage", "mint"),
        "purple" to listOf("violet", "lavender", "magenta", "indigo"),
        "dark" to listOf("black", "charcoal", "navy"),
        "amoled" to listOf("black", "charcoal"),
        "oled" to listOf("black", "charcoal"),
        "warm" to listOf("orange", "red", "yellow", "gold", "amber", "peach", "coral"),
        "cool" to listOf("blue", "cyan", "teal", "azure", "navy", "indigo", "purple"),
        "pastel" to listOf("pink", "lavender", "mint", "peach", "cream", "beige"),
        "monochrome" to listOf("black", "white", "gray", "silver", "charcoal"),
        "grayscale" to listOf("black", "white", "gray", "silver", "charcoal"),
        "bw" to listOf("black", "white", "gray", "silver", "charcoal")
    )

    private val SYNONYMS: Map<String, List<String>> = mapOf(
        "cozy" to listOf("warm", "autumn", "cabin", "coffee", "lamp", "sunset", "soft", "home"),
        "sad" to listOf("rain", "rainy", "moody", "lonely", "melancholic", "night", "dark", "fog", "gloomy"),
        "lonely" to listOf("alone", "solitude", "minimal", "mist", "fog", "empty", "quiet", "night"),
        "calm" to listOf("peaceful", "serene", "quiet", "pastel", "mist", "lake", "soft", "minimal"),
        "chill" to listOf("calm", "lofi", "relax", "sunset", "pastel", "evening", "soft"),
        "clean" to listOf("minimal", "minimalist", "simple", "modern", "sleek", "flat"),
        "minimal" to listOf("minimalist", "simple", "clean", "subtle", "geometric"),
        "minimalist" to listOf("minimal", "simple", "clean", "subtle"),
        "scifi" to listOf("cyberpunk", "futuristic", "neon", "space", "sci fi", "robot", "mech", "tech"),
        "futuristic" to listOf("cyberpunk", "scifi", "sci fi", "neon", "space", "tech"),
        "cyberpunk" to listOf("neon", "futuristic", "scifi", "night", "city", "synthwave"),
        "retro" to listOf("vintage", "synthwave", "vaporwave", "80s", "90s", "classic", "pixel"),
        "vintage" to listOf("retro", "classic", "film", "grain", "sepia", "nostalgic"),
        "space" to listOf("galaxy", "nebula", "cosmos", "stars", "planet", "moon", "astronaut", "universe"),
        "cosmos" to listOf("space", "galaxy", "nebula", "stars", "planet"),
        "nature" to listOf("forest", "mountain", "lake", "river", "ocean", "tree", "sky", "landscape", "field"),
        "forest" to listOf("woods", "trees", "nature", "pine", "jungle", "moss", "green"),
        "mountain" to listOf("peak", "alps", "ridge", "cliff", "snow", "landscape", "nature"),
        "ocean" to listOf("sea", "wave", "beach", "coast", "water", "horizon"),
        "sea" to listOf("ocean", "wave", "beach", "coast", "water"),
        "sunset" to listOf("dusk", "evening", "twilight", "golden", "horizon", "orange"),
        "sunrise" to listOf("dawn", "morning", "golden", "horizon"),
        "night" to listOf("moon", "stars", "dark", "midnight", "evening", "nocturne"),
        "city" to listOf("urban", "street", "skyline", "building", "architecture", "tokyo", "neon"),
        "urban" to listOf("city", "street", "building", "architecture", "alley"),
        "car" to listOf("cars", "supercar", "automotive", "vehicle", "sports", "jdm", "racing", "porsche", "bmw"),
        "cars" to listOf("car", "supercar", "automotive", "vehicle", "sports", "jdm"),
        "anime" to listOf("manga", "japanese", "illustration", "otaku", "ghibli"),
        "manga" to listOf("anime", "monochrome", "ink", "panel", "comic", "japanese"),
        "fantasy" to listOf("magic", "dragon", "castle", "mystical", "sword", "myth", "ethereal"),
        "cute" to listOf("kawaii", "adorable", "pastel", "chibi", "cat", "kitty", "soft"),
        "cat" to listOf("kitten", "kitty", "feline", "neko"),
        "flower" to listOf("floral", "blossom", "sakura", "rose", "petal", "botanical"),
        "floral" to listOf("flower", "blossom", "sakura", "botanical", "petal"),
        "autumn" to listOf("fall", "maple", "leaves", "orange", "warm"),
        "winter" to listOf("snow", "ice", "frost", "cold", "mountain", "blizzard"),
        "rain" to listOf("rainy", "storm", "wet", "umbrella", "puddle", "droplet", "moody"),
        "dark" to listOf("amoled", "oled", "black", "moody", "shadow", "night", "noir"),
        "amoled" to listOf("oled", "black", "dark", "pitch"),
        "oled" to listOf("amoled", "black", "dark", "pitch"),
        "abstract" to listOf("geometric", "gradient", "fluid", "3d", "shapes", "surreal"),
        "samurai" to listOf("katana", "sword", "ronin", "japan", "warrior", "ninja"),
        "japan" to listOf("japanese", "tokyo", "kyoto", "sakura", "torii", "samurai", "anime"),
        "pastel" to listOf("soft", "light", "pink", "lavender", "mint", "cream"),
        "monochrome" to listOf("bw", "grayscale", "black", "white", "noir", "ink")
    )

    private val NON_ALNUM = Regex("[^a-z0-9]+")
    private val WHITESPACE = Regex("\\s+")

    private fun normalize(text: String): String =
        text.lowercase(Locale.US).replace('-', ' ').replace('_', ' ').trim()

    private fun stemWord(word: String): String = when {
        word.length > 4 && word.endsWith("ies") -> word.dropLast(3) + "y"
        word.length > 4 && word.endsWith("es") -> word.dropLast(2)
        word.length > 3 && word.endsWith("s") && !word.endsWith("ss") -> word.dropLast(1)
        else -> word
    }

    private fun getOrBuildDoc(wp: Wallpaper): CachedDoc {
        val hash = wp.data.hashCode()
        val cached = docCache[wp.fileName]
        if (cached != null && cached.dataHash == hash) return cached

        val meta = wp.data
        val title = normalize(meta?.title.orEmpty())
        val series = normalize(meta?.series.orEmpty())
        val category = normalize(wp.category.removePrefix("#"))
        val artStyle = normalize(meta?.artStyle.orEmpty())
        val mood = normalize(meta?.mood.orEmpty())
        val paletteText = normalize(meta?.colorPalette.orEmpty())
        val technique = normalize(meta?.technique.orEmpty())
        val environment = normalize(meta?.environment.orEmpty())
        val lighting = normalize(meta?.lighting.orEmpty())
        val composition = normalize(meta?.composition.orEmpty())
        val type = normalize(meta?.type.orEmpty())
        val desc = normalize(meta?.sceneDescription.orEmpty())
        val fileName = normalize(wp.fileName)
        val orientation = wp.orientation.lowercase(Locale.US)
        val tags = meta?.tags?.map { normalize(it) }.orEmpty()
        val chars = meta?.characterNames?.map { normalize(it) }.orEmpty()
        val objects = meta?.objects?.map { normalize(it) }.orEmpty()
        val textures = meta?.textures?.map { normalize(it) }.orEmpty()
        val styleInfluences = meta?.styleInfluences?.map { normalize(it) }.orEmpty()
        val primaryColors = meta?.primaryColors?.map { it.trim().lowercase(Locale.US) }.orEmpty()
        val secondaryColors = meta?.secondaryColors?.map { it.trim().lowercase(Locale.US) }.orEmpty()
        val charDetailsText = meta?.characterDetails?.let { cd ->
            listOfNotNull(cd.hairColor, cd.eyeColor, cd.clothingStyle, cd.pose, cd.facialExpression)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .joinToString(" ") { normalize(it) }
        }.orEmpty()
        val hexColors = primaryColors.filter { it.startsWith("#") } +
            secondaryColors.filter { it.startsWith("#") }

        val words = LinkedHashSet<String>()
        fun addWords(src: String) {
            if (src.isEmpty()) return
            for (part in src.split(NON_ALNUM)) {
                if (part.length >= 3) words.add(part)
            }
        }
        addWords(title)
        addWords(series)
        addWords(category)
        addWords(artStyle)
        addWords(mood)
        for (c in chars) addWords(c)
        for (t in tags) addWords(t)
        for (o in objects) addWords(o)

        val built = CachedDoc(
            dataHash = hash,
            title = title,
            series = series,
            category = category,
            artStyle = artStyle,
            mood = mood,
            paletteText = paletteText,
            technique = technique,
            environment = environment,
            lighting = lighting,
            composition = composition,
            type = type,
            desc = desc,
            fileName = fileName,
            orientation = orientation,
            tags = tags,
            chars = chars,
            objects = objects,
            textures = textures,
            styleInfluences = styleInfluences,
            primaryColors = primaryColors,
            secondaryColors = secondaryColors,
            charDetailsText = charDetailsText,
            hexColors = hexColors,
            primaryWords = words.toList()
        )
        docCache[wp.fileName] = built
        return built
    }

    fun rank(
        wallpapers: List<Wallpaper>,
        query: String,
        minScore: Double = 0.01
    ): List<Wallpaper> {
        val clean = normalize(query)
        if (clean.isEmpty() || wallpapers.isEmpty()) return wallpapers
        val terms = clean.split(WHITESPACE).filter { it.isNotBlank() }
        if (terms.isEmpty()) return wallpapers

        val scored = ArrayList<Pair<Wallpaper, Double>>(wallpapers.size / 4 + 8)
        for (wp in wallpapers) {
            val s = scoreWallpaper(wp, clean, terms)
            if (s >= minScore) {
                scored.add(wp to s)
            }
        }
        scored.sortByDescending { it.second }
        return scored.map { it.first }
    }

    fun scoreWallpaper(
        wallpaper: Wallpaper,
        cleanQuery: String,
        queryTerms: List<String>
    ): Double {
        val doc = getOrBuildDoc(wallpaper)
        var total = 0.0
        var matchedTerms = 0

        if (queryTerms.size > 1) {
            if (doc.title.contains(cleanQuery)) total += 2.2
            if (doc.series.contains(cleanQuery)) total += 1.8
            if (doc.chars.any { it.contains(cleanQuery) }) total += 1.8
            if (doc.tags.any { it.contains(cleanQuery) }) total += 1.5
            if (doc.desc.contains(cleanQuery)) total += 1.15
        }

        for (rawTerm in queryTerms) {
            val term = normalize(rawTerm)
            val stem = stemWord(term)
            val colorAlias = if (term == "grey") "gray" else term
            var termScore = 0.0

            fun matches(field: String): Boolean =
                field.isNotEmpty() && (field.contains(term) || (stem != term && field.contains(stem)))

            if (matches(doc.title)) termScore = max(termScore, if (doc.title == term || doc.title == stem) 2.5 else 1.7)
            if (doc.chars.any { matches(it) }) termScore = max(termScore, 1.7)
            if (matches(doc.series)) termScore = max(termScore, 1.55)
            if (doc.tags.any { it == term || it == stem }) termScore = max(termScore, 1.45)
            else if (doc.tags.any { matches(it) }) termScore = max(termScore, 1.15)
            if (doc.category == term || doc.category == stem) termScore = max(termScore, 1.4)
            else if (matches(doc.category)) termScore = max(termScore, 1.1)
            if (doc.objects.any { it == term || it == stem }) termScore = max(termScore, 1.35)
            else if (doc.objects.any { matches(it) }) termScore = max(termScore, 1.1)
            if (doc.primaryColors.any { it == colorAlias || it == term }) termScore = max(termScore, 1.25)
            else if (doc.primaryColors.any { !it.startsWith("#") && it.contains(colorAlias) }) termScore = max(termScore, 1.0)
            if (doc.secondaryColors.any { it == colorAlias || it == term }) termScore = max(termScore, 0.92)
            else if (doc.secondaryColors.any { !it.startsWith("#") && it.contains(colorAlias) }) termScore = max(termScore, 0.78)
            if (matches(doc.artStyle)) termScore = max(termScore, 1.05)
            if (doc.styleInfluences.any { matches(it) }) termScore = max(termScore, 0.95)
            if (matches(doc.mood)) termScore = max(termScore, 1.05)
            if (matches(doc.environment)) termScore = max(termScore, 0.95)
            if (matches(doc.lighting)) termScore = max(termScore, 0.95)
            if (matches(doc.composition)) termScore = max(termScore, 0.85)
            if (matches(doc.technique)) termScore = max(termScore, 0.85)
            if (matches(doc.type)) termScore = max(termScore, 0.9)
            if (doc.textures.any { matches(it) }) termScore = max(termScore, 0.9)
            if (matches(doc.charDetailsText)) termScore = max(termScore, 0.92)
            if (matches(doc.paletteText)) termScore = max(termScore, 0.9)
            if (doc.orientation == term) termScore = max(termScore, 0.85)
            if (matches(doc.desc)) termScore = max(termScore, 0.85)
            if (matches(doc.fileName)) termScore = max(termScore, 0.55)

            if (termScore < 0.75 && doc.hexColors.isNotEmpty()) {
                val colorSpec = COLOR_MAP[term]
                if (colorSpec != null) {
                    val colorScore = matchHexPalette(doc.hexColors, colorSpec)
                    if (colorScore > 0.0) termScore = max(termScore, colorScore)
                }
            }

            if (termScore < 0.75 && doc.primaryColors.isNotEmpty()) {
                val family = NAMED_COLOR_FAMILIES[term] ?: NAMED_COLOR_FAMILIES[stem]
                if (family != null) {
                    if (doc.primaryColors.any { c -> family.any { c.contains(it) } }) {
                        termScore = max(termScore, 0.76)
                    } else if (doc.secondaryColors.any { c -> family.any { c.contains(it) } }) {
                        termScore = max(termScore, 0.55)
                    }
                }
            }

            if (termScore < 0.75 && doc.hexColors.isNotEmpty()) {
                when (term) {
                    "pastel" -> if (hasPastelHex(doc.hexColors)) termScore = max(termScore, 0.82)
                    "neon" -> if (hasNeonHex(doc.hexColors)) termScore = max(termScore, 0.85)
                    "monochrome", "grayscale", "bw" -> if (isMonochromePalette(doc.hexColors)) termScore = max(termScore, 0.85)
                }
            }

            if (termScore < 0.9) {
                val syns = SYNONYMS[term] ?: SYNONYMS[stem]
                if (syns != null) {
                    var bestSyn = 0.0
                    for (syn in syns) {
                        if (doc.title.contains(syn) || doc.category.contains(syn) || doc.tags.any { it.contains(syn) } ||
                            doc.objects.any { it.contains(syn) } || doc.mood.contains(syn) || doc.artStyle.contains(syn) ||
                            doc.series.contains(syn) || doc.environment.contains(syn) || doc.lighting.contains(syn)
                        ) {
                            bestSyn = max(bestSyn, 0.78)
                            break
                        } else if (doc.desc.contains(syn) || doc.paletteText.contains(syn) || doc.textures.any { it.contains(syn) }) {
                            bestSyn = max(bestSyn, 0.52)
                        }
                    }
                    termScore = max(termScore, bestSyn)
                }
            }

            if (termScore == 0.0 && term.length >= 4) {
                val maxDist = if (term.length >= 7) 2 else 1
                for (w in doc.primaryWords) {
                    if (abs(w.length - term.length) <= maxDist && editDistanceWithin(term, w, maxDist)) {
                        termScore = 0.62
                        break
                    }
                }
            }

            if (termScore > 0.0) {
                matchedTerms++
                total += termScore
            }
        }

        if (matchedTerms == 0) return 0.0
        val coverage = matchedTerms.toDouble() / queryTerms.size.toDouble()
        return if (queryTerms.size > 1 && matchedTerms < queryTerms.size) {
            total * coverage * 0.65
        } else {
            total * (0.85 + 0.15 * coverage)
        }
    }

    private fun parseHex(hex: String): Int? =
        runCatching { Color.parseColor(hex.trim()) }.getOrNull()

    private fun matchHexPalette(hexColors: List<String>, spec: ColorSpec): Double {
        var bestDist = Int.MAX_VALUE
        for (raw in hexColors) {
            val c = parseHex(raw) ?: continue
            val dr = Color.red(c) - spec.r
            val dg = Color.green(c) - spec.g
            val db = Color.blue(c) - spec.b
            val dist = kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble()).toInt()
            if (dist < bestDist) bestDist = dist
        }
        if (bestDist > spec.maxDistance) return 0.0
        val closeness = 1.0 - (bestDist.toDouble() / spec.maxDistance.toDouble())
        return 0.48 + closeness * 0.52
    }

    private fun hasPastelHex(hexColors: List<String>): Boolean {
        val hsv = FloatArray(3)
        return hexColors.any { raw ->
            val c = parseHex(raw) ?: return@any false
            Color.colorToHSV(c, hsv)
            hsv[2] >= 0.72f && hsv[1] in 0.14f..0.48f
        }
    }

    private fun hasNeonHex(hexColors: List<String>): Boolean {
        val hsv = FloatArray(3)
        return hexColors.any { raw ->
            val c = parseHex(raw) ?: return@any false
            Color.colorToHSV(c, hsv)
            hsv[1] >= 0.78f && hsv[2] >= 0.80f
        }
    }

    private fun isMonochromePalette(hexColors: List<String>): Boolean {
        val hsv = FloatArray(3)
        var parsed = 0
        var lowSat = 0
        for (raw in hexColors) {
            val c = parseHex(raw) ?: continue
            parsed++
            Color.colorToHSV(c, hsv)
            if (hsv[1] <= 0.14f) lowSat++
        }
        return parsed > 0 && lowSat == parsed
    }

    private fun editDistanceWithin(a: String, b: String, maxDist: Int): Boolean {
        val m = a.length
        val n = b.length
        if (abs(m - n) > maxDist) return false
        var prev = IntArray(n + 1) { it }
        var curr = IntArray(n + 1)
        for (i in 1..m) {
            curr[0] = i
            var rowMin = curr[0]
            val ca = a[i - 1]
            for (j in 1..n) {
                val cost = if (ca == b[j - 1]) 0 else 1
                val v = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                curr[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist) return false
            val tmp = prev
            prev = curr
            curr = tmp
        }
        return prev[n] <= maxDist
    }
}
