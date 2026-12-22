package com.notayan.wallwidgy.search

import android.content.Context
import java.io.File
import kotlin.math.sqrt

/**
 * F-Droid flavor stub: excludes MediaPipe Tasks Text and its transitive
 * Google datatransport / firebase-encoders dependencies and native library.
 * Regular keyword/tag/category search remains unaffected.
 */
class SearchEngine private constructor() {
    fun embed(text: String): FloatArray? = null

    fun close() {}

    companion object {
        const val MODEL_DOWNLOAD_URL: String = ""

        fun create(context: Context, modelFile: File): SearchEngine? = null

        fun cosineSimilarity(vec1: FloatArray, vec2: FloatArray): Double {
            if (vec1.size != vec2.size) return 0.0
            var dotProduct = 0.0
            var normA = 0.0
            var normB = 0.0
            for (i in vec1.indices) {
                dotProduct += vec1[i] * vec2[i]
                normA += vec1[i] * vec1[i]
                normB += vec2[i] * vec2[i]
            }
            return if (normA == 0.0 || normB == 0.0) 0.0 else dotProduct / (sqrt(normA) * sqrt(normB))
        }
    }
}
