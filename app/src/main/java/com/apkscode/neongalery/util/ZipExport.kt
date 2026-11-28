package com.apkscode.neongalery.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.apkscode.neongalery.data.GalleryItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ZipExport {

    suspend fun export(context: Context, items: List<GalleryItem>): Uri? = withContext(Dispatchers.IO) {
        if (items.isEmpty()) return@withContext null
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val name = "NEONGALERY_$stamp.zip"
        val resolver = context.contentResolver
        val pending = Build.VERSION.SDK_INT >= 29
        var uri: Uri? = null
        try {
            if (pending) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, name)
                    put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/NEONGALERY",
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "NEONGALERY",
                ).apply { mkdirs() }
                val values = ContentValues().apply {
                    put(MediaStore.Files.FileColumns.DISPLAY_NAME, name)
                    put(MediaStore.Files.FileColumns.MIME_TYPE, "application/zip")
                    put(MediaStore.Files.FileColumns.DATA, File(dir, name).absolutePath)
                }
                uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
                    ?: return@withContext null
            }
            val target = uri ?: return@withContext null
            val output = resolver.openOutputStream(target) ?: throw IllegalStateException("Sin salida")
            val used = HashSet<String>()
            output.use { stream ->
                ZipOutputStream(stream).use { zip ->
                    items.forEachIndexed { index, item ->
                        val base = item.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
                            .take(80).ifBlank { "archivo_${index + 1}" }
                        var entry = "${index + 1}_$base"
                        var suffix = 2
                        while (!used.add(entry)) entry = "${index + 1}_${suffix++}_$base"
                        zip.putNextEntry(ZipEntry(entry))
                        runCatching {
                            resolver.openInputStream(item.uri)?.use { input ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    zip.write(buffer, 0, count)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }
            if (pending) {
                val values = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(target, values, null, null)
            }
            target
        } catch (_: Exception) {
            uri?.let { runCatching { resolver.delete(it, null, null) } }
            null
        }
    }
}
