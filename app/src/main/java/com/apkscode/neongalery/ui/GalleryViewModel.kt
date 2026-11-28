package com.apkscode.neongalery.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.apkscode.neongalery.data.Album
import com.apkscode.neongalery.data.DuplicateGroup
import com.apkscode.neongalery.data.GalleryBucket
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.data.GallerySort
import com.apkscode.neongalery.data.GalleryStore
import com.apkscode.neongalery.data.GalleryTab
import com.apkscode.neongalery.util.DuplicateDetector
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.ZipExport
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
    data object Albums : Screen
    data object Duplicates : Screen
    data object Secure : Screen
    data object Settings : Screen
    data object Viewer : Screen
    data object Editor : Screen
    data class Folder(val bucketId: String, val name: String) : Screen
    data class Album(val albumId: String) : Screen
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
        combine(store.trash, store.secureKeys) { trash, secure -> trash + secure },
    ) { items, excluded -> items.filterNot { it.key in excluded } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteItems: StateFlow<List<GalleryItem>> = combine(
        _items,
        store.favorites,
        combine(store.trash, store.secureKeys) { trash, secure -> trash + secure },
        _sort,
    ) { items, favorites, excluded, sort ->
        items
            .filter { it.key in favorites && it.key !in excluded }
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
        combine(store.trash, store.secureKeys) { trash, secure -> trash + secure },
        _sort,
    ) { items, hidden, excluded, _ ->
        GalleryRepository.buckets(
            items
                .filterNot { it.key in excluded }
                .filter { it.bucketId !in hidden && it.bucketName !in hidden },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val albums: StateFlow<List<Album>> = store.albums

    val secureItems: StateFlow<List<GalleryItem>> = combine(
        _items,
        store.secureKeys,
        store.trash,
        _sort,
    ) { items, secure, trash, sort ->
        items
            .filter { it.key in secure && it.key !in trash }
            .sortedWith(comparator(sort))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _duplicateGroups = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicateGroups: StateFlow<List<DuplicateGroup>> = _duplicateGroups.asStateFlow()

    private val _duplicatesBusy = MutableStateFlow(false)
    val duplicatesBusy: StateFlow<Boolean> = _duplicatesBusy.asStateFlow()

    fun bucketItemsFlow(bucketId: String): StateFlow<List<GalleryItem>> = combine(
        _items,
        store.hiddenBuckets,
        combine(store.trash, store.secureKeys) { trash, secure -> trash + secure },
        _sort,
    ) { items, hidden, excluded, sort ->
        items
            .filter { it.bucketId.ifBlank { it.bucketName } == bucketId }
            .filterNot { it.key in excluded }
            .filter { it.bucketId !in hidden && it.bucketName !in hidden }
            .sortedWith(comparator(sort))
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

    fun itemsForBucket(bucketId: String): List<GalleryItem> = bucketItemsFlow(bucketId).value

    fun albumItemsFlow(albumId: String): StateFlow<List<GalleryItem>> = combine(
        _items,
        store.albums,
        combine(store.trash, store.secureKeys) { trash, secure -> trash + secure },
        _sort,
    ) { items, allAlbums, excluded, sort ->
        val keys = allAlbums.firstOrNull { it.id == albumId }?.keys.orEmpty()
        items
            .filter { it.key in keys && it.key !in excluded }
            .sortedWith(comparator(sort))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun createAlbum(name: String, keys: Collection<String>): String? {
        if (keys.isEmpty()) {
            _message.value = "SELECCIONA AL MENOS UN ARCHIVO"
            return null
        }
        val id = store.createAlbum(name, keys)
        _message.value = "ÁLBUM CREADO"
        _selected.value = emptySet()
        return id
    }

    fun renameAlbum(id: String, name: String) {
        store.renameAlbum(id, name)
        _message.value = "ÁLBUM RENOMBRADO"
    }

    fun deleteAlbum(id: String) {
        store.deleteAlbum(id)
        back()
        _message.value = "ÁLBUM ELIMINADO (LOS ARCHIVOS SIGUEN EN LA GALERÍA)"
    }

    fun addToAlbum(id: String, keys: Collection<String>) {
        if (keys.isEmpty()) return
        store.addToAlbum(id, keys)
        _message.value = "${keys.size} ARCHIVOS AÑADIDOS AL ÁLBUM"
        _selected.value = emptySet()
    }

    fun removeFromAlbum(id: String, keys: Collection<String>) {
        if (keys.isEmpty()) return
        store.removeFromAlbum(id, keys)
        _message.value = "${keys.size} ARCHIVOS QUITADOS DEL ÁLBUM"
        _selected.value = emptySet()
    }

    fun computeDuplicates() {
        if (_duplicatesBusy.value) return
        viewModelScope.launch {
            _duplicatesBusy.value = true
            _duplicateGroups.value = withContext(Dispatchers.IO) {
                DuplicateDetector.findGroups(getApplication(), visibleItems.value)
            }
            _duplicatesBusy.value = false
            _message.value = if (_duplicateGroups.value.isEmpty()) {
                "NO HAY ARCHIVOS DUPLICADOS"
            } else {
                "${_duplicateGroups.value.size} GRUPOS DUPLICADOS"
            }
        }
    }

    fun clearDuplicates() {
        _duplicateGroups.value = emptyList()
    }

    fun isSecurePinSet(): Boolean = store.securePinSet.value

    fun setSecurePin(pin: String): Boolean {
        if (pin.length < 4) {
            _message.value = "EL PIN DEBE TENER AL MENOS 4 DÍGITOS"
            return false
        }
        store.setSecurePin(pin)
        _message.value = "PIN DE SEGURIDAD CREADO"
        return true
    }

    fun unlockSecure(pin: String): Boolean {
        val ok = store.verifyPin(pin)
        if (!ok) _message.value = "PIN INCORRECTO"
        return ok
    }

    fun addToSecure(keys: Collection<String>) {
        if (keys.isEmpty()) return
        if (!store.securePinSet.value) {
            _message.value = "CREA UN PIN EN LA CARPETA SEGURA PRIMERO"
            return
        }
        store.addSecure(keys)
        _message.value = "${keys.size} ARCHIVOS EN LA CARPETA SEGURA"
        _selected.value = emptySet()
    }

    fun removeFromSecure(keys: Collection<String>) {
        if (keys.isEmpty()) return
        store.removeSecure(keys)
        _message.value = "${keys.size} ARCHIVOS DEVUELTOS A LA GALERÍA"
        _selected.value = emptySet()
    }

    fun exportZipSelection() {
        val items = selectedItems.value
        if (items.isEmpty()) return
        viewModelScope.launch {
            val uri = ZipExport.export(getApplication(), items)
            if (uri == null) {
                _message.value = "NO SE PUDO CREAR EL ZIP"
            } else {
                MediaActions.shareUris(getApplication(), listOf(uri), "application/zip")
                _message.value = "ZIP CREADO EN DESCARGAS/NEONGALERY"
                _selected.value = emptySet()
            }
        }
    }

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
            val failed = withContext(Dispatchers.IO) {
                GalleryRepository.failedDeletes(getApplication(), uris)
            }
            applyDeleted(uris, failed)
        }
    }

    fun onDeleteApproved(uris: List<Uri>) {
        viewModelScope.launch {
            val failed = withContext(Dispatchers.IO) {
                GalleryRepository.failedDeletes(getApplication(), uris)
            }
            applyDeleted(uris, failed)
        }
    }

    private fun applyDeleted(uris: List<Uri>, failed: List<Uri>) {
        val failedSet = failed.toSet()
        val keys = uris.filterNot { it in failedSet }.map { it.toString() }.toSet()
        if (keys.isNotEmpty()) {
            store.restoreFromTrash(keys)
            _items.value = _items.value.filter { it.key !in keys }
            _viewer.value = _viewer.value?.let { state ->
                val remaining = state.items.filter { it.key !in keys }
                if (remaining.isEmpty()) null else state.copy(
                    items = remaining,
                    index = state.index.coerceIn(0, remaining.lastIndex),
                )
            }
        }
        _selected.value = emptySet()
        _message.value = when {
            failed.isEmpty() -> "${keys.size} ARCHIVOS ELIMINADOS"
            keys.isEmpty() -> "NO SE PUDIERON BORRAR ${failed.size} ARCHIVOS"
            else -> "${keys.size} ELIMINADOS, ${failed.size} NO SE PUDIERON BORRAR"
        }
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
        GallerySort.TIMELINE -> compareByDescending<GalleryItem> { it.dateAddedSeconds }
            .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
    }
}
