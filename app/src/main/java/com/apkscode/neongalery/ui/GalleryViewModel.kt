package com.apkscode.neongalery.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apkscode.neongalery.data.GalleryBucket
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.data.GallerySort
import com.apkscode.neongalery.data.GalleryStore
import com.apkscode.neongalery.data.GalleryTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface Screen {
    data object Library : Screen
    data object Folders : Screen
    data object Favorites : Screen
    data object Trash : Screen
    data object Settings : Screen
    data object Viewer : Screen
    data object Editor : Screen
    data class Folder(val bucketId: String, val name: String) : Screen
}

data class ViewerState(
    val items: List<GalleryItem> = emptyList(),
    val index: Int = 0,
) {
    val current: GalleryItem? get() = items.getOrNull(index)
}

class GalleryViewModel(app: Application) : AndroidViewModel(app) {

    val store = GalleryStore(app)

    private val _items = MutableStateFlow<List<GalleryItem>>(emptyList())
    val items: StateFlow<List<GalleryItem>> = _items.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _tab = MutableStateFlow(GalleryTab.ALL)
    val tab: StateFlow<GalleryTab> = _tab.asStateFlow()

    private val _sort = MutableStateFlow(GallerySort.NEWEST)
    val sort: StateFlow<GallerySort> = _sort.asStateFlow()

    private val _screen = MutableStateFlow<Screen>(Screen.Library)
    val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _backStack = MutableStateFlow<List<Screen>>(emptyList())
    val canGoBack: StateFlow<Boolean> = combine(_screen, _backStack) { screen, stack ->
        screen != Screen.Library || stack.isNotEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _selected = MutableStateFlow<Set<String>>(emptySet())
    val selected: StateFlow<Set<String>> = _selected.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _viewer = MutableStateFlow<ViewerState?>(null)
    val viewer: StateFlow<ViewerState?> = _viewer.asStateFlow()

    private val _editing = MutableStateFlow<GalleryItem?>(null)
    val editing: StateFlow<GalleryItem?> = _editing.asStateFlow()

    val visibleItems: StateFlow<List<GalleryItem>> = combine(
        combine(_items, _query, _tab, _sort, store.hiddenBuckets) { items, query, tab, sort, hidden ->
            items
                .asSequence()
                .filter { it.bucketId !in hidden && it.bucketName !in hidden }
                .filter {
                    when (tab) {
                        GalleryTab.ALL -> true
                        GalleryTab.PHOTOS -> !it.isVideo
                        GalleryTab.VIDEOS -> it.isVideo
                    }
                }
                .filter {
                    query.isBlank() ||
                        it.name.contains(query, ignoreCase = true) ||
                        it.bucketName.contains(query, ignoreCase = true)
                }
                .sortedWith(comparator(sort))
                .toList()
        },
        store.trash,
    ) { items, trash -> items.filter { it.key !in trash } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteItems: StateFlow<List<GalleryItem>> = combine(
        _items,
        store.favorites,
        store.trash,
        _sort,
    ) { items, favorites, trash, sort ->
        items
            .filter { it.key in favorites && it.key !in trash }
            .sortedWith(comparator(sort))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashItems: StateFlow<List<GalleryItem>> = combine(
        _items,
        store.trash,
        _sort,
    ) { items, trash, sort ->
        items
            .filter { it.key in trash }
            .sortedWith(comparator(sort))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val buckets: StateFlow<List<GalleryBucket>> = combine(
        _items,
        store.hiddenBuckets,
        store.trash,
        _sort,
    ) { items, hidden, trash, _ ->
        GalleryRepository.buckets(
            items
                .filter { it.key !in trash }
                .filter { it.bucketId !in hidden && it.bucketName !in hidden },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedItems: StateFlow<List<GalleryItem>> = combine(_items, _selected) { items, keys ->
        items.filter { it.key in keys }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalBytes: Long get() = _items.value.sumOf { it.sizeBytes }
    val photoCount: Int get() = _items.value.count { !it.isVideo }
    val videoCount: Int get() = _items.value.count { it.isVideo }

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _loading.value = true
            val fresh = GalleryRepository.loadAll(getApplication())
            _items.value = fresh
            _viewer.value?.let { current ->
                val byKey = fresh.associateBy { it.key }
                val remaining = current.items.mapNotNull { byKey[it.key] }
                _viewer.value = current.copy(
                    items = remaining,
                    index = current.index.coerceIn(0, remaining.lastIndex.coerceAtLeast(0)),
                )
            }
            _loading.value = false
        }
    }

    fun setQuery(value: String) {
        _query.value = value
    }

    fun setTab(value: GalleryTab) {
        _tab.value = value
    }

    fun setSort(value: GallerySort) {
        _sort.value = value
    }

    fun navigate(target: Screen) {
        if (_screen.value == target) return
        _backStack.value = _backStack.value + _screen.value
        _screen.value = target
        _selected.value = emptySet()
    }

    fun goRoot(target: Screen) {
        _backStack.value = emptyList()
        _screen.value = target
        _selected.value = emptySet()
    }

    fun back() {
        if (_selected.value.isNotEmpty()) {
            _selected.value = emptySet()
            return
        }
        val stack = _backStack.value
        if (stack.isNotEmpty()) {
            _screen.value = stack.last()
            _backStack.value = stack.dropLast(1)
        } else if (_screen.value != Screen.Library) {
            _screen.value = Screen.Library
        }
    }

    fun toggleSelected(key: String) {
        val next = _selected.value.toMutableSet()
        if (!next.add(key)) next.remove(key)
        _selected.value = next
    }

    fun selectAll(keys: Collection<String>) {
        _selected.value = keys.toSet()
    }

    fun clearSelection() {
        _selected.value = emptySet()
    }

    fun openFolder(bucketId: String, name: String) {
        navigate(Screen.Folder(bucketId, name))
    }

    fun itemsForBucket(bucketId: String): List<GalleryItem> = _items.value
        .filter { it.bucketId == bucketId && it.bucketId !in store.hiddenBuckets.value }
        .sortedWith(comparator(_sort.value))

    fun openViewer(items: List<GalleryItem>, index: Int) {
        if (items.isEmpty()) return
        _viewer.value = ViewerState(items = items, index = index.coerceIn(0, items.lastIndex))
        navigate(Screen.Viewer)
    }

    fun setViewerIndex(index: Int) {
        val value = _viewer.value ?: return
        if (index !in value.items.indices) return
        _viewer.value = value.copy(index = index)
    }

    fun openEditor(item: GalleryItem) {
        _editing.value = item
        navigate(Screen.Editor)
    }

    fun toggleFavorite(item: GalleryItem) {
        store.toggleFavorite(item.key)
        _message.value = if (store.isFavorite(item.key)) "AÑADIDO A FAVORITOS" else "QUITADO DE FAVORITOS"
    }

    fun favoriteSelection(favorite: Boolean) {
        val selected = selectedItems.value
        if (selected.isEmpty()) return
        store.setFavorite(selected.map { it.key }, favorite)
        _message.value = if (favorite) "${selected.size} A FAVORITOS" else "${selected.size} QUITADOS DE FAVORITOS"
        _selected.value = emptySet()
    }

    fun hideSelectionBuckets() {
        val selected = selectedItems.value
        if (selected.isEmpty()) return
        val buckets = selected.map { it.bucketId.ifBlank { it.bucketName } }.toSet()
        store.hideBuckets(buckets)
        _message.value = "${buckets.size} CARPETAS OCULTAS"
        _selected.value = emptySet()
        if (_screen.value is Screen.Folder) back()
    }

    fun hideBucket(bucketId: String, name: String) {
        store.hideBuckets(listOf(bucketId.ifBlank { name }))
        _message.value = "CARPETA $name OCULTA"
    }

    fun moveToTrash(items: Collection<GalleryItem>) {
        if (items.isEmpty()) return
        val keys = items.map { it.key }.toSet()
        store.moveToTrash(keys)
        _selected.value = emptySet()
        _viewer.value?.let { current ->
            val remaining = current.items.filterNot { it.key in keys }
            _viewer.value = current.copy(
                items = remaining,
                index = current.index.coerceIn(0, remaining.lastIndex.coerceAtLeast(0)),
            )
        }
        _message.value = "${keys.size} ARCHIVOS EN LA PAPELERA"
    }

    fun restoreFromTrash(keys: Collection<String>) {
        if (keys.isEmpty()) return
        store.restoreFromTrash(keys)
        _message.value = "${keys.size} ARCHIVOS RESTAURADOS"
    }

    fun setWallpaper(item: GalleryItem) {
        viewModelScope.launch {
            val ok = GalleryRepository.setWallpaper(getApplication(), item)
            _message.value = if (ok) "FONDO DE PANTALLA ACTUALIZADO" else "NO SE PUDO APLICAR EL FONDO"
        }
    }

    fun setWallpaperSelection() {
        val target = selectedItems.value.firstOrNull { !it.isVideo } ?: return
        setWallpaper(target)
        _selected.value = emptySet()
    }

    fun deleteDirect(uris: List<Uri>) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                GalleryRepository.deleteDirect(getApplication(), uris)
            }
            if (deleted > 0) {
                _selected.value = emptySet()
                store.restoreFromTrash(uris.map { it.toString() })
                refresh()
                _message.value = "$deleted ARCHIVOS ELIMINADOS"
            } else {
                _message.value = "NO SE PUDO ELIMINAR"
            }
        }
    }

    fun onDeleteApproved(uris: List<Uri>) {
        val keys = uris.map { it.toString() }.toSet()
        store.restoreFromTrash(keys)
        _items.value = _items.value.filter { it.key !in keys }
        _viewer.value = _viewer.value?.let { state ->
            val remaining = state.items.filter { it.key !in keys }
            if (remaining.isEmpty()) null else state.copy(
                items = remaining,
                index = state.index.coerceIn(0, remaining.lastIndex),
            )
        }
        _selected.value = emptySet()
        _message.value = "${keys.size} ARCHIVOS ELIMINADOS"
        refresh()
    }

    fun onDeleteRejected() {
        _message.value = "ELIMINACIÓN CANCELADA"
    }

    fun showMessage(text: String) {
        _message.value = text
    }

    fun onEditSaved() {
        refresh()
        _message.value = "COPIA GUARDADA EN PICTURES/NEONGALERY"
    }

    fun closeEditor() {
        _editing.value = null
        back()
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun sortItems(items: List<GalleryItem>): List<GalleryItem> = items.sortedWith(comparator(_sort.value))

    private fun comparator(sort: GallerySort): Comparator<GalleryItem> = when (sort) {
        GallerySort.NEWEST -> compareByDescending { it.dateAddedSeconds }
        GallerySort.OLDEST -> compareBy { it.dateAddedSeconds }
        GallerySort.NAME -> compareBy(String.CASE_INSENSITIVE_ORDER) { it.name }
        GallerySort.SIZE -> compareByDescending { it.sizeBytes }
        GallerySort.FOLDER -> compareBy<GalleryItem> { it.bucketName.lowercase() }
            .thenByDescending { it.dateAddedSeconds }
    }
}
