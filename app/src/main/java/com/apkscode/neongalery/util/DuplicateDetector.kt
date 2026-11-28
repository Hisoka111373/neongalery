package com.apkscode.neongalery.util

import android.content.Context
import com.apkscode.neongalery.data.DuplicateGroup
import com.apkscode.neongalery.data.GalleryItem
import java.security.MessageDigest

object DuplicateDetector {

    private const val CHUNK = 64 * 1024

    fun findGroups(context: Context, items: List<GalleryItem>): List<DuplicateGroup> {
        val candidates = items.groupBy { it.sizeBytes }.filter { it.value.size > 1 }
        if (candidates.isEmpty()) return emptyList()
        val byHash = LinkedHashMap<String, MutableList<GalleryItem>>()
        candidates.values.flatten().forEach { item ->
            val hash = sampleHash(context, item) ?: return@forEach
            byHash.getOrPut(hash) { mutableListOf() }.add(item)
        }
        return byHash.values
            .filter { it.size > 1 }
            .map { DuplicateGroup(it.first().key + it.first().sizeBytes, it.sortedByDescending { item -> item.dateAddedSeconds }) }
            .sortedByDescending { it.wastedBytes }
    }

    private fun sampleHash(context: Context, item: GalleryItem): String? = runCatching {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(item.sizeBytes.toString().toByteArray(Charsets.UTF_8))
        context.contentResolver.openInputStream(item.uri)?.use { input ->
            val head = ByteArray(CHUNK)
            var read = 0
            while (read < head.size) {
                val count = input.read(head, read, head.size - read)
                if (count < 0) break
                read += count
            }
            digest.update(head, 0, read)
            val tailSize = minOf(CHUNK.toLong(), maxOf(0L, item.sizeBytes - read)).toInt()
            if (tailSize > 0) {
                skipTo(input, item.sizeBytes - tailSize)
                val tail = ByteArray(tailSize)
                var tailRead = 0
                while (tailRead < tail.size) {
                    val count = input.read(tail, tailRead, tail.size - tailRead)
                    if (count < 0) break
                    tailRead += count
                }
                digest.update(tail, 0, tailRead)
            }
        } ?: return null
        digest.digest().joinToString("") { "%02x".format(it) }
    }.getOrNull()

    private fun skipTo(input: java.io.InputStream, position: Long) {
        if (position <= 0L) return
        try {
            if (input is java.io.FileInputStream) {
                val channel = input.channel
                if (channel.position() < position) channel.position(position)
                return
            }
        } catch (_: Exception) {
        }
        var remaining = position
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped <= 0L) break
            remaining -= skipped
        }
    }
}
