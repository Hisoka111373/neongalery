package com.apkscode.neongalery.util

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.apkscode.neongalery.data.GalleryItem

object MediaActions {

    fun mimeFor(item: GalleryItem): String {
        val mime = item.mimeType.trim()
        if (mime.isNotEmpty() && mime != "application/octet-stream") return mime
        return when (item.extension) {
            "JPG", "JPEG" -> "image/jpeg"
            "PNG" -> "image/png"
            "WEBP" -> "image/webp"
            "GIF" -> "image/gif"
            "HEIC", "HEIF" -> "image/heic"
            "MP4", "M4V" -> "video/mp4"
            "MKV" -> "video/x-matroska"
            "WEBM" -> "video/webm"
            "AVI" -> "video/x-msvideo"
            "3GP" -> "video/3gpp"
            "MOV" -> "video/quicktime"
            else -> if (item.isVideo) "video/*" else "image/*"
        }
    }

    fun share(context: Context, item: GalleryItem) = shareAll(context, listOf(item))

    fun shareAll(context: Context, items: List<GalleryItem>) {
        if (items.isEmpty()) return
        val uris = items.map { it.uri }
        val mime = if (items.size == 1) mimeFor(items.first()) else {
            if (items.all { it.isVideo }) "video/*"
            else if (items.none { it.isVideo }) "image/*"
            else "*/*"
        }
        val intent = if (items.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                putExtra(Intent.EXTRA_TITLE, items.first().name)
                putExtra(Intent.EXTRA_SUBJECT, items.first().name)
                putExtra(Intent.EXTRA_TEXT, "${items.first().title}\nCompartido desde NEONGALERY")
                clipData = ClipData.newRawUri(items.first().name, uris.first())
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                putExtra(Intent.EXTRA_SUBJECT, "${items.size} archivos desde NEONGALERY")
                putExtra(Intent.EXTRA_TEXT, "${items.size} archivos compartidos desde NEONGALERY")
                val clip = ClipData.newRawUri("NEONGALERY", uris.first())
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                clipData = clip
            }
        }
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val chooser = Intent.createChooser(intent, "Compartir con...")
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }

    fun openWith(context: Context, item: GalleryItem) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(item.uri, mimeFor(item))
            clipData = ClipData.newRawUri(item.name, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (context !is Activity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun shareUris(context: Context, uris: List<Uri>, mime: String = "*/*") {
        if (uris.isEmpty()) return
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = ClipData.newRawUri("NEONGALERY", uris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = mime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                val clip = ClipData.newRawUri("NEONGALERY", uris.first())
                uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
                clipData = clip
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        val chooser = Intent.createChooser(intent, "Compartir con...")
        if (context !is Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
        }
    }
}
