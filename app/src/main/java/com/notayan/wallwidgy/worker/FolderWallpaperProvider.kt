package com.notayan.wallwidgy.worker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.DocumentsContract
import java.net.URLDecoder
import kotlin.random.Random

internal data class FolderImageEntry(
    val uriString: String,
    val displayName: String
)

private val SupportedImageExtensions = setOf("jpg", "jpeg", "png", "webp", "heic", "bmp")

internal fun isSupportedImageDocument(mimeType: String?, displayName: String?): Boolean {
    if (!mimeType.isNullOrBlank() && mimeType.startsWith("image/", ignoreCase = true)) {
        return true
    }
    val ext = displayName?.substringAfterLast('.', "")?.lowercase().orEmpty()
    return ext in SupportedImageExtensions
}

internal fun extractFolderDisplayName(uriString: String?): String {
    val raw = uriString?.trim().orEmpty()
    if (raw.isEmpty()) return "No folder selected"
    val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    val afterTree = decoded.substringAfter("/tree/", decoded)
    val lastDoc = afterTree.substringAfter("/document/", afterTree)
    val cleaned = lastDoc.substringAfter(':', lastDoc).trim('/')
    return cleaned.ifEmpty { "Selected folder" }
}

internal fun pickFolderImage(
    entries: List<FolderImageEntry>,
    lastUri: String?,
    sequential: Boolean,
    excludeUri: String? = null,
    random: Random = Random
): FolderImageEntry? = orderedFolderImages(
    entries = entries,
    lastUri = lastUri,
    sequential = sequential,
    excludeUri = excludeUri,
    random = random
).firstOrNull()

internal fun orderedFolderImages(
    entries: List<FolderImageEntry>,
    lastUri: String?,
    sequential: Boolean,
    excludeUri: String? = null,
    random: Random = Random
): List<FolderImageEntry> {
    if (entries.isEmpty()) return emptyList()
    val withoutExcluded = if (!excludeUri.isNullOrBlank()) {
        entries.filter { it.uriString != excludeUri }.ifEmpty { entries }
    } else {
        entries
    }
    if (sequential) {
        if (lastUri.isNullOrBlank()) return withoutExcluded
        val lastIdx = withoutExcluded.indexOfFirst { it.uriString == lastUri }
        return if (lastIdx >= 0) {
            val start = (lastIdx + 1) % withoutExcluded.size
            withoutExcluded.drop(start) + withoutExcluded.take(start)
        } else {
            withoutExcluded
        }
    }
    val preferredPool = if (withoutExcluded.size > 1 && !lastUri.isNullOrBlank()) {
        withoutExcluded.filter { it.uriString != lastUri }.ifEmpty { withoutExcluded }
    } else {
        withoutExcluded
    }
    val shuffled = preferredPool.shuffled(random)
    return if (shuffled.size < withoutExcluded.size) {
        shuffled + withoutExcluded.filter { it !in shuffled }
    } else {
        shuffled
    }
}

internal fun hasPersistedFolderPermission(
    context: Context,
    treeUriString: String
): Boolean {
    val trimmed = treeUriString.trim()
    if (trimmed.isEmpty()) return false
    val target = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    return runCatching {
        context.contentResolver.persistedUriPermissions.any { perm ->
            perm.isReadPermission && perm.uri == target
        }
    }.getOrDefault(false)
}

internal fun listFolderImages(
    context: Context,
    treeUriString: String,
    maxImages: Int = 1500
): List<FolderImageEntry> {
    val trimmed = treeUriString.trim()
    if (trimmed.isEmpty()) return emptyList()

    val treeUri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return emptyList()
    val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        ?: return emptyList()

    val resolver = context.contentResolver
    val results = ArrayList<FolderImageEntry>(64)
    val queue = ArrayDeque<Pair<String, Int>>()
    queue.add(rootDocId to 0)

    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE
    )

    while (queue.isNotEmpty() && results.size < maxImages) {
        val (docId, depth) = queue.removeFirst()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        runCatching {
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                while (cursor.moveToNext() && results.size < maxImages) {
                    val childId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (depth < 2) {
                            queue.add(childId to (depth + 1))
                        }
                    } else if (isSupportedImageDocument(mime, name)) {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        results.add(FolderImageEntry(uriString = docUri.toString(), displayName = name))
                    }
                }
            }
        }
    }

    return results.sortedWith(
        compareBy<FolderImageEntry> { it.displayName.lowercase() }.thenBy { it.uriString }
    )
}

internal fun decodeScaledBitmapFromUri(
    context: Context,
    uriString: String,
    reqWidth: Int,
    reqHeight: Int
): Bitmap? {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return null
    val resolver = context.contentResolver

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= reqWidth &&
        bounds.outHeight / (sampleSize * 2) >= reqHeight
    ) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    return runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        }
    }.getOrNull()
}
