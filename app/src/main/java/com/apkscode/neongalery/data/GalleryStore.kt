package com.apkscode.neongalery.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class GalleryStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private val _favorites = MutableStateFlow(
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet(),
    )
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _hiddenBuckets = MutableStateFlow(
        prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet(),
    )
    val hiddenBuckets: StateFlow<Set<String>> = _hiddenBuckets.asStateFlow()

    private val _trash = MutableStateFlow(
        prefs.getStringSet(KEY_TRASH, emptySet())?.toSet() ?: emptySet(),
    )
    val trash: StateFlow<Set<String>> = _trash.asStateFlow()

    private val _accentIndex = MutableStateFlow(prefs.getInt(KEY_ACCENT, 0))
    val accentIndex: StateFlow<Int> = _accentIndex.asStateFlow()

    private val _scanlines = MutableStateFlow(prefs.getBoolean(KEY_SCANLINES, true))
    val scanlines: StateFlow<Boolean> = _scanlines.asStateFlow()

    private val _grid = MutableStateFlow(prefs.getBoolean(KEY_GRID, true))
    val grid: StateFlow<Boolean> = _grid.asStateFlow()

    private val _columns = MutableStateFlow(prefs.getInt(KEY_COLUMNS, 3).coerceIn(2, 6))
    val columns: StateFlow<Int> = _columns.asStateFlow()

    private val _slideshowSeconds = MutableStateFlow(prefs.getInt(KEY_SLIDESHOW, 5))
    val slideshowSeconds: StateFlow<Int> = _slideshowSeconds.asStateFlow()

    fun isFavorite(key: String): Boolean = key in _favorites.value

    fun toggleFavorite(key: String) {
        val next = _favorites.value.toMutableSet()
        if (!next.add(key)) next.remove(key)
        _favorites.value = next
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    }

    fun setFavorite(keys: Collection<String>, favorite: Boolean) {
        val next = _favorites.value.toMutableSet()
        if (favorite) next.addAll(keys) else next.removeAll(keys.toSet())
        _favorites.value = next
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    }

    fun hideBuckets(keys: Collection<String>) {
        val next = _hiddenBuckets.value + keys
        _hiddenBuckets.value = next
        prefs.edit().putStringSet(KEY_HIDDEN, next).apply()
    }

    fun unhideBuckets(keys: Collection<String>) {
        val next = _hiddenBuckets.value - keys.toSet()
        _hiddenBuckets.value = next
        prefs.edit().putStringSet(KEY_HIDDEN, next).apply()
    }

    fun unhideAll() {
        _hiddenBuckets.value = emptySet()
        prefs.edit().remove(KEY_HIDDEN).apply()
    }

    fun moveToTrash(keys: Collection<String>) {
        val next = _trash.value + keys
        _trash.value = next
        prefs.edit().putStringSet(KEY_TRASH, next).apply()
    }

    fun restoreFromTrash(keys: Collection<String>) {
        val next = _trash.value - keys.toSet()
        _trash.value = next
        prefs.edit().putStringSet(KEY_TRASH, next).apply()
    }

    fun clearTrash() {
        _trash.value = emptySet()
        prefs.edit().remove(KEY_TRASH).apply()
    }

    fun setAccent(index: Int) {
        _accentIndex.value = index.coerceIn(0, 5)
        prefs.edit().putInt(KEY_ACCENT, _accentIndex.value).apply()
    }

    fun setScanlines(enabled: Boolean) {
        _scanlines.value = enabled
        prefs.edit().putBoolean(KEY_SCANLINES, enabled).apply()
    }

    fun setGrid(enabled: Boolean) {
        _grid.value = enabled
        prefs.edit().putBoolean(KEY_GRID, enabled).apply()
    }

    fun setColumns(columns: Int) {
        _columns.value = columns.coerceIn(2, 6)
        prefs.edit().putInt(KEY_COLUMNS, _columns.value).apply()
    }

    fun setSlideshowSeconds(seconds: Int) {
        _slideshowSeconds.value = seconds.coerceIn(2, 30)
        prefs.edit().putInt(KEY_SLIDESHOW, _slideshowSeconds.value).apply()
    }

    private companion object {
        const val PREFS = "neongalery_store"
        const val KEY_FAVORITES = "favorites"
        const val KEY_HIDDEN = "hidden_buckets"
        const val KEY_TRASH = "trash"
        const val KEY_ACCENT = "accent"
        const val KEY_SCANLINES = "scanlines"
        const val KEY_GRID = "grid"
        const val KEY_COLUMNS = "columns"
        const val KEY_SLIDESHOW = "slideshow"
    }
}
