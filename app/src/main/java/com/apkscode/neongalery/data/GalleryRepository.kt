package com.apkscode.neongalery.data

import android.app.WallpaperManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object GalleryRepository {

    private val thumbCache = object : LruCache<String, Bitmap>(64 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    suspend fun loadAll(context: Context): List<GalleryItem> = withContext(Dispatchers.IO) {
        val images = runCatching { loadImages(context) }.getOrDefault(emptyList())
        val videos = runCatching { loadVideos(context) }.getOrDefault(emptyList())
        (images + videos).sortedByDescending { it.dateAddedSeconds }
    }

    private fun loadImages(context: Context): List<GalleryItem> {
        val projection = mutableListOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.BUCKET_ID,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
        )
        if (Build.VERSION.SDK_INT >= 29) {
            projection += MediaStore.Images.Media.RELATIVE_PATH
        }
        val result = ArrayList<GalleryItem>()
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection.toTypedArray(),
            "${MediaStore.Images.Media.MIME_TYPE} LIKE ? AND ${MediaStore.Images.Media.SIZE} > 0",
            arrayOf("image/%"),
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val widthCol = cursor.getColumnIndex(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Images.Media.HEIGHT)
            val pathCol = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val bucketName = bucketNameCol.takeIf { it >= 0 }
                    ?.let { cursor.getString(it) }
                    .orEmpty()
                    .ifBlank { "CÁMARA" }
                val bucketId = bucketIdCol.takeIf { it >= 0 }
                    ?.let { runCatching { cursor.getString(it) }.getOrNull() }
                    .orEmpty()
                    .ifBlank { bucketName }
                result += GalleryItem(
                    id = id,
                    uri = ContentUris.withAppendedId(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id,
                    ),
                    name = nameCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty(),
                    bucketId = bucketId,
                    bucketName = bucketName,
                    relativePath = pathCol.takeIf { it >= 0 }
                        ?.let { cursor.getString(it) }
                        .orEmpty()
                        .ifBlank { bucketName },
                    dateAddedSeconds = cursor.getLong(dateCol),
                    sizeBytes = cursor.getLong(sizeCol),
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                    width = widthCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0,
                    height = heightCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0,
                    durationMs = 0L,
                    isVideo = false,
                )
            }
        }
        return result
    }

    private fun loadVideos(context: Context): List<GalleryItem> {
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.DURATION,
        )
        if (Build.VERSION.SDK_INT >= 29) {
            projection += MediaStore.Video.Media.RELATIVE_PATH
        }
        val result = ArrayList<GalleryItem>()
        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection.toTypedArray(),
            "${MediaStore.Video.Media.DURATION} > 0 AND ${MediaStore.Video.Media.SIZE} > 0",
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC",
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val bucketIdCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_ID)
            val bucketNameCol = cursor.getColumnIndex(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
            val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
            val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val pathCol = cursor.getColumnIndex(MediaStore.Video.Media.RELATIVE_PATH)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val bucketName = bucketNameCol.takeIf { it >= 0 }
                    ?.let { cursor.getString(it) }
                    .orEmpty()
                    .ifBlank { "VIDEOS" }
                val bucketId = bucketIdCol.takeIf { it >= 0 }
                    ?.let { runCatching { cursor.getString(it) }.getOrNull() }
                    .orEmpty()
                    .ifBlank { bucketName }
                result += GalleryItem(
                    id = id,
                    uri = ContentUris.withAppendedId(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        id,
                    ),
                    name = nameCol.takeIf { it >= 0 }?.let { cursor.getString(it) }.orEmpty(),
                    bucketId = bucketId,
                    bucketName = bucketName,
                    relativePath = pathCol.takeIf { it >= 0 }
                        ?.let { cursor.getString(it) }
                        .orEmpty()
                        .ifBlank { bucketName },
                    dateAddedSeconds = cursor.getLong(dateCol),
                    sizeBytes = cursor.getLong(sizeCol),
                    mimeType = cursor.getString(mimeCol).orEmpty(),
                    width = widthCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0,
                    height = heightCol.takeIf { it >= 0 }?.let { cursor.getInt(it) } ?: 0,
                    durationMs = cursor.getLong(durationCol),
                    isVideo = true,
                )
            }
        }
        return result
    }

    fun buckets(items: List<GalleryItem>): List<GalleryBucket> = items
        .groupBy { it.bucketId.ifBlank { it.bucketName } }
        .map { (id, list) ->
            val cover = list.maxByOrNull { it.dateAddedSeconds } ?: list.first()
            GalleryBucket(
                id = id,
                name = cover.bucketName,
                cover = cover,
                count = list.size,
                videoCount = list.count { it.isVideo },
                sizeBytes = list.sumOf { it.sizeBytes },
            )
        }
        .sortedByDescending { it.cover.dateAddedSeconds }

    fun loadThumbnail(context: Context, item: GalleryItem, sizePx: Int = 512): Bitmap? {
        val key = "${item.key}@$sizePx"
        thumbCache.get(key)?.let { return it }
        val bitmap = try {
            if (item.isVideo) videoThumbnail(context, item, sizePx)
            else imageThumbnail(context, item, sizePx)
        } catch (_: Exception) {
            null
        }
        if (bitmap != null) thumbCache.put(key, bitmap)
        return bitmap
    }

    private fun imageThumbnail(context: Context, item: GalleryItem, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return context.contentResolver.loadThumbnail(
                    item.uri,
                    Size(sizePx, sizePx),
                    null,
                )
            } catch (_: Exception) {
            }
        }
        return decodeSampled(context, item.uri, sizePx)
    }

    private fun videoThumbnail(context: Context, item: GalleryItem, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                return context.contentResolver.loadThumbnail(
                    item.uri,
                    Size(sizePx, sizePx),
                    null,
                )
            } catch (_: Exception) {
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, item.uri)
            val timeUs = item.durationMs
                .takeIf { it > 0 }
                ?.div(10)
                ?.times(1_000L)
                ?.coerceIn(500_000L, 3_000_000L)
                ?: 1_000_000L
            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    fun loadFullImage(context: Context, item: GalleryItem, maxSize: Int = 2048): Bitmap? {
        if (item.isVideo) return loadThumbnail(context, item, maxSize)
        val decoded = decodeSampled(context, item.uri, maxSize) ?: return null
        val orientation = try {
            context.contentResolver.openInputStream(item.uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        return orient(decoded, orientation)
    }

    private fun decodeSampled(context: Context, uri: Uri, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
        } catch (_: Exception) {
            return null
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize || bounds.outHeight / sample > maxSize) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun orient(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    suspend fun saveBitmap(
        context: Context,
        bitmap: Bitmap,
        prefix: String = "NEONGALERY",
        mime: String = "image/jpeg",
    ): Uri? = withContext(Dispatchers.IO) {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val extension = if (mime == "image/png") "png" else "jpg"
        val name = "${prefix}_$stamp.$extension"
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= 29) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, mime)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/NEONGALERY",
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(
                        if (mime == "image/png") Bitmap.CompressFormat.PNG
                        else Bitmap.CompressFormat.JPEG,
                        96,
                        out,
                    )
                } ?: throw IOException("Sin salida")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (_: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                null
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "NEONGALERY",
            ).apply { mkdirs() }
            val file = File(dir, name)
            try {
                file.outputStream().use { out ->
                    bitmap.compress(
                        if (mime == "image/png") Bitmap.CompressFormat.PNG
                        else Bitmap.CompressFormat.JPEG,
                        96,
                        out,
                    )
                }
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, name)
                    put(MediaStore.Images.Media.MIME_TYPE, mime)
                    put(MediaStore.Images.Media.DATA, file.absolutePath)
                    put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000L)
                    put(MediaStore.Images.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
                }
                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: Uri.fromFile(file)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun deleteDirect(context: Context, uris: List<Uri>): Int =
        uris.size - failedDeletes(context, uris).size

    fun failedDeletes(context: Context, uris: List<Uri>): List<Uri> {
        val failed = mutableListOf<Uri>()
        val trees = GalleryStore(context).safTrees.value
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        uris.forEach { uri ->
            try {
                val exists = context.contentResolver
                    .query(uri, projection, null, null, null)
                    ?.use { it.count > 0 } ?: false
                if (!exists) return@forEach
                if (context.contentResolver.delete(uri, null, null) > 0) return@forEach
            } catch (_: Exception) {
            }
            if (!deleteWithSaf(context, uri, trees)) failed += uri
        }
        return failed
    }

    private fun deleteWithSaf(context: Context, mediaUri: Uri, trees: Set<String>): Boolean {
        if (trees.isEmpty()) return false
        val hasPermission = context.contentResolver.persistedUriPermissions.any { grant ->
            grant.uri.toString() in trees && grant.isReadPermission && grant.isWritePermission
        }
        if (!hasPermission) return false
        val documentUri = runCatching {
            MediaStore.getDocumentUri(context, mediaUri)
        }.getOrNull() ?: return false
        return try {
            DocumentsContract.deleteDocument(context.contentResolver, documentUri)
        } catch (_: Exception) {
            false
        }
    }

    fun createDeleteRequest(context: Context, uris: List<Uri>): IntentSender? {
        if (Build.VERSION.SDK_INT < 30 || uris.isEmpty() || uris.size > 2000) return null
        return runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
        }.getOrNull()
    }

    suspend fun setWallpaper(context: Context, item: GalleryItem): Boolean =
        withContext(Dispatchers.IO) {
            val bitmap = loadFullImage(context, item, 2560) ?: return@withContext false
            try {
                WallpaperManager.getInstance(context).setBitmap(bitmap)
                true
            } catch (_: Exception) {
                false
            }
        }

    fun clearCache() {
        thumbCache.evictAll()
    }

    fun cacheSizeBytes(): Int {
        var total = 0
        for (key in thumbCache.snapshot().keys) {
            total += thumbCache.get(key)?.byteCount ?: 0
        }
        return total
    }
}
