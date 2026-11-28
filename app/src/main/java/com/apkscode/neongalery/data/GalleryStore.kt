package com.apkscode.neongalery.data

import android.content.Context
import android.content.res.Configuration
import android.net.Uri
import com.apkscode.neongalery.ui.theme.AccentPalettes
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class GalleryStore(context: Context) {

    companion object {
        private const val PREFS = "neongalery_store"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HIDDEN = "hidden_buckets"
        private const val KEY_TRASH = "trash"
        private const val KEY_ACCENT = "accent"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_CUSTOM_ACCENT = "custom_accent"
        private const val KEY_CUSTOM_HUE = "custom_hue"
        private const val KEY_GLOW = "glow"
        private const val KEY_SCANLINES = "scanlines"
        private const val KEY_GRID = "grid"
        private const val KEY_COLUMNS = "columns"
        private const val KEY_SLIDESHOW = "slideshow"
        private const val KEY_ALBUMS = "albums_v1"
        private const val KEY_SECURE = "secure_keys"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_SHOW_META = "show_meta"
        private const val KEY_ROUND_TILES = "round_tiles"
        private const val KEY_SAF_TREES = "saf_trees"

        fun preferredDark(context: Context): Boolean {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return when (prefs.getInt(KEY_THEME_MODE, 0)) {
                1 -> true
                2 -> false
                else -> context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                    Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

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

    private val _themeMode = MutableStateFlow(prefs.getInt(KEY_THEME_MODE, 0).coerceIn(0, 2))
    val themeMode: StateFlow<Int> = _themeMode.asStateFlow()

    private val _customAccent = MutableStateFlow(prefs.getBoolean(KEY_CUSTOM_ACCENT, false))
    val customAccent: StateFlow<Boolean> = _customAccent.asStateFlow()

    private val _customHue = MutableStateFlow(prefs.getInt(KEY_CUSTOM_HUE, 185).coerceIn(0, 360))
    val customHue: StateFlow<Int> = _customHue.asStateFlow()

    private val _glow = MutableStateFlow(prefs.getInt(KEY_GLOW, 100).coerceIn(30, 100))
    val glow: StateFlow<Int> = _glow.asStateFlow()

    private val _scanlines = MutableStateFlow(prefs.getBoolean(KEY_SCANLINES, true))
    val scanlines: StateFlow<Boolean> = _scanlines.asStateFlow()

    private val _grid = MutableStateFlow(prefs.getBoolean(KEY_GRID, true))
    val grid: StateFlow<Boolean> = _grid.asStateFlow()

    private val _columns = MutableStateFlow(prefs.getInt(KEY_COLUMNS, 3).coerceIn(2, 6))
    val columns: StateFlow<Int> = _columns.asStateFlow()

    private val _slideshowSeconds = MutableStateFlow(prefs.getInt(KEY_SLIDESHOW, 5))
    val slideshowSeconds: StateFlow<Int> = _slideshowSeconds.asStateFlow()

    private val _albums = MutableStateFlow(loadAlbums())
    val albums: StateFlow<List<Album>> = _albums.asStateFlow()

    private val _secureKeys = MutableStateFlow(
        prefs.getStringSet(KEY_SECURE, emptySet())?.toSet() ?: emptySet(),
    )
    val secureKeys: StateFlow<Set<String>> = _secureKeys.asStateFlow()

    private val _showMeta = MutableStateFlow(prefs.getBoolean(KEY_SHOW_META, true))
    val showMeta: StateFlow<Boolean> = _showMeta.asStateFlow()

    private val _roundTiles = MutableStateFlow(prefs.getBoolean(KEY_ROUND_TILES, false))
    val roundTiles: StateFlow<Boolean> = _roundTiles.asStateFlow()

    private val _safTrees = MutableStateFlow(
        prefs.getStringSet(KEY_SAF_TREES, emptySet())?.toSet() ?: emptySet(),
    )
    val safTrees: StateFlow<Set<String>> = _safTrees.asStateFlow()

    private val _securePinSet = MutableStateFlow(prefs.getString(KEY_PIN_HASH, "").orEmpty().isNotBlank())
    val securePinSet: StateFlow<Boolean> = _securePinSet.asStateFlow()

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

    fun createAlbum(name: String, keys: Collection<String>): String {
        val id = "album_${System.currentTimeMillis()}_${(SecureRandom().nextInt(0xFFFFFF) and 0xFFFFFF).toString(16)}"
        val album = Album(id, name.trim().ifBlank { "ÁLBUM ${_albums.value.size + 1}" }, keys.toSet())
        _albums.value = _albums.value + album
        saveAlbums(_albums.value)
        return id
    }

    fun renameAlbum(id: String, name: String) {
        val next = _albums.value.map {
            if (it.id == id && name.isNotBlank()) it.copy(name = name.trim()) else it
        }
        _albums.value = next
        saveAlbums(next)
    }

    fun deleteAlbum(id: String) {
        val next = _albums.value.filterNot { it.id == id }
        _albums.value = next
        saveAlbums(next)
    }

    fun addToAlbum(id: String, keys: Collection<String>) {
        if (keys.isEmpty()) return
        val next = _albums.value.map {
            if (it.id == id) it.copy(keys = it.keys + keys) else it
        }
        _albums.value = next
        saveAlbums(next)
    }

    fun removeFromAlbum(id: String, keys: Collection<String>) {
        if (keys.isEmpty()) return
        val target = keys.toSet()
        val next = _albums.value.map {
            if (it.id == id) it.copy(keys = it.keys - target) else it
        }
        _albums.value = next
        saveAlbums(next)
    }

    fun isSecure(key: String): Boolean = key in _secureKeys.value

    fun addSecure(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val next = _secureKeys.value + keys
        _secureKeys.value = next
        prefs.edit().putStringSet(KEY_SECURE, next).apply()
    }

    fun removeSecure(keys: Collection<String>) {
        if (keys.isEmpty()) return
        val next = _secureKeys.value - keys.toSet()
        _secureKeys.value = next
        prefs.edit().putStringSet(KEY_SECURE, next).apply()
    }

    fun setSecurePin(pin: String) {
        if (pin.length < 4) return
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_PIN_SALT, hex(salt))
            .putString(KEY_PIN_HASH, hex(pinHash(pin, salt)))
            .apply()
        _securePinSet.value = true
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, "").orEmpty()
        if (stored.isBlank()) return false
        val salt = decodeHex(prefs.getString(KEY_PIN_SALT, "").orEmpty())
        val expected = decodeHex(stored)
        val actual = pinHash(pin, salt)
        return expected.isNotEmpty() && MessageDigest.isEqual(expected, actual)
    }

    fun changeSecurePin(oldPin: String, newPin: String): Boolean {
        if (!verifyPin(oldPin) || newPin.length < 4) return false
        setSecurePin(newPin)
        return true
    }

    fun setShowMeta(enabled: Boolean) {
        _showMeta.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_META, enabled).apply()
    }

    fun setRoundTiles(enabled: Boolean) {
        _roundTiles.value = enabled
        prefs.edit().putBoolean(KEY_ROUND_TILES, enabled).apply()
    }

    fun addSafTree(uri: Uri) {
        val next = _safTrees.value + uri.toString()
        _safTrees.value = next
        prefs.edit().putStringSet(KEY_SAF_TREES, next).apply()
    }

    fun removeSafTree(uri: Uri) {
        val next = _safTrees.value - uri.toString()
        _safTrees.value = next
        prefs.edit().putStringSet(KEY_SAF_TREES, next).apply()
    }

    private fun pinHash(pin: String, salt: ByteArray): ByteArray = MessageDigest
        .getInstance("SHA-256")
        .digest(salt + pin.toByteArray(Charsets.UTF_8))

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private fun decodeHex(value: String): ByteArray = runCatching {
        if (value.length % 2 != 0) return@runCatching ByteArray(0)
        ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }
    }.getOrDefault(ByteArray(0))

    private fun loadAlbums(): List<Album> = runCatching {
        val stored = prefs.getString(KEY_ALBUMS, "").orEmpty()
        if (stored.isBlank()) return@runCatching emptyList()
        val array = JSONArray(stored)
        (0 until array.length()).map { index ->
            val entry = array.getJSONObject(index)
            val keys = entry.optJSONArray("keys")
            Album(
                id = entry.optString("id"),
                name = entry.optString("name"),
                keys = if (keys == null) emptySet() else (0 until keys.length())
                    .map { keys.optString(it) }.filter { it.isNotBlank() }.toSet(),
                createdAt = entry.optLong("createdAt"),
            )
        }.filter { it.id.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun saveAlbums(albums: List<Album>) {
        val array = JSONArray()
        albums.forEach { album ->
            val entry = JSONObject().apply {
                put("id", album.id)
                put("name", album.name)
                put("createdAt", album.createdAt)
                put("keys", JSONArray(album.keys.toList()))
            }
            array.put(entry)
        }
        prefs.edit().putString(KEY_ALBUMS, array.toString()).apply()
    }

    fun setAccent(index: Int) {
        _accentIndex.value = index.coerceIn(0, AccentPalettes.lastIndex)
        prefs.edit().putInt(KEY_ACCENT, _accentIndex.value).apply()
    }

    fun setThemeMode(mode: Int) {
        _themeMode.value = mode.coerceIn(0, 2)
        prefs.edit().putInt(KEY_THEME_MODE, _themeMode.value).apply()
    }

    fun setCustomAccent(enabled: Boolean) {
        _customAccent.value = enabled
        prefs.edit().putBoolean(KEY_CUSTOM_ACCENT, enabled).apply()
    }

    fun setCustomHue(hue: Int) {
        _customHue.value = hue.coerceIn(0, 360)
        prefs.edit().putInt(KEY_CUSTOM_HUE, _customHue.value).apply()
    }

    fun setGlow(percent: Int) {
        _glow.value = percent.coerceIn(30, 100)
        prefs.edit().putInt(KEY_GLOW, _glow.value).apply()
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

}
