package com.apkscode.neongalery.data

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class GalleryItem(
    val id: Long,
    val uri: Uri,
    val name: String,
    val bucketId: String,
    val bucketName: String,
    val relativePath: String,
    val dateAddedSeconds: Long,
    val sizeBytes: Long,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val durationMs: Long,
    val isVideo: Boolean,
) {
    val key: String get() = uri.toString()
    val dateAddedMs: Long get() = dateAddedSeconds * 1000L
    val title: String get() = name.substringBeforeLast('.', name).ifBlank { name }
    val extension: String get() = name.substringAfterLast('.', "").uppercase()
    val aspect: Float
        get() = if (width > 0 && height > 0) width.toFloat() / height.toFloat() else 1f
    val resolution: String
        get() = if (width > 0 && height > 0) "${width} × ${height}" else "—"
}

@Immutable
data class GalleryBucket(
    val id: String,
    val name: String,
    val cover: GalleryItem,
    val count: Int,
    val videoCount: Int,
    val sizeBytes: Long,
) {
    val key: String get() = id.ifBlank { name }
}

enum class GalleryTab(val label: String) {
    ALL("TODO"),
    PHOTOS("FOTOS"),
    VIDEOS("VIDEOS"),
}

enum class GallerySort(val label: String) {
    NEWEST("MÁS RECIENTES"),
    OLDEST("MÁS ANTIGUOS"),
    NAME("NOMBRE"),
    SIZE("TAMAÑO"),
    FOLDER("CARPETA"),
}

enum class PhotoAspect(val label: String, val ratio: Float?) {
    ORIGINAL("ORIGINAL", null),
    SQUARE("1:1", 1f),
    PORTRAIT("4:5", 4f / 5f),
    STORY("9:16", 9f / 16f),
    WIDE("16:9", 16f / 9f),
}
