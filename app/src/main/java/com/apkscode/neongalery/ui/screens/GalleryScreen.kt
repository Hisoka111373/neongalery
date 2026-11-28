package com.apkscode.neongalery.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.data.GallerySort
import com.apkscode.neongalery.data.GalleryTab
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.Screen
import com.apkscode.neongalery.ui.components.AlbumPickerDialog
import com.apkscode.neongalery.ui.components.CyberChip
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberSearchField
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryGrid
import com.apkscode.neongalery.ui.components.GlitchText
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.SelectionBar
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.asBytes

@Composable
fun GalleryScreen(vm: GalleryViewModel, favoritesMode: Boolean = false) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val raw by (if (favoritesMode) vm.favoriteItems else vm.visibleItems).collectAsState()
    val tab by vm.tab.collectAsState()
    val query by vm.query.collectAsState()
    val sort by vm.sort.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val hidden by vm.store.hiddenBuckets.collectAsState()
    val selected by vm.selected.collectAsState()
    val selectedItems by vm.selectedItems.collectAsState()
    val columns by vm.store.columns.collectAsState()
    val loading by vm.loading.collectAsState()
    val albums by vm.albums.collectAsState()
    val deleteHandler = LocalDeleteHandler.current

    val items = remember(raw, favoritesMode, tab, query, hidden) {
        if (!favoritesMode) {
            raw
        } else {
            raw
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
        }
    }

    var sortOpen by remember { mutableStateOf(false) }
    var albumPicker by remember { mutableStateOf(false) }
    var deleteTargets by remember { mutableStateOf<List<GalleryItem>?>(null) }

    Column(Modifier.fillMaxSize()) {
        if (selected.isNotEmpty()) {
            SelectionBar(
                count = selected.size,
                onClose = { vm.clearSelection() },
                onSelectAll = { vm.selectAll(items.map { it.key }) },
                onShare = { MediaActions.shareAll(context, selectedItems) },
                onFavorite = { vm.favoriteSelection(true) },
                onWallpaper = { vm.setWallpaperSelection() },
                onHide = { vm.hideSelectionBuckets() },
                onTrash = { vm.moveToTrash(selectedItems) },
                onDelete = { deleteTargets = selectedItems },
                onAlbum = { albumPicker = true },
                onSecure = { vm.addToSecure(selectedItems.map { it.key }) },
                onZip = { vm.exportZipSelection() },
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    GlitchText(
                        text = if (favoritesMode) "FAVORITOS" else "NEONGALERY",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Neon.Text,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "${items.size} ARCHIVOS • ${items.sumOf { it.sizeBytes }.asBytes()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (favoritesMode) Icons.Rounded.FavoriteBorder
                        else Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.accent.copy(alpha = 0.85f),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            CyberSearchField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GalleryTab.entries.forEach { entry ->
                        CyberChip(
                            text = entry.label,
                            selected = tab == entry,
                            onClick = { vm.setTab(entry) },
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                NeonIconButton(
                    icon = Icons.Rounded.Sort,
                    contentDescription = "Ordenar",
                    size = 34.dp,
                    tint = palette.accent2,
                    onClick = { sortOpen = true },
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        Box(Modifier.weight(1f)) {
            when {
                loading && items.isEmpty() -> {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(34.dp),
                    )
                }
                items.isEmpty() -> {
                    EmptyState(
                        icon = if (favoritesMode) Icons.Rounded.FavoriteBorder
                        else Icons.Rounded.PhotoLibrary,
                        title = if (favoritesMode) "SIN FAVORITOS" else "SIN ARCHIVOS",
                        subtitle = if (query.isNotBlank()) {
                            "No hay resultados para \"$query\"."
                        } else if (favoritesMode) {
                            "Toca el corazón en una foto o video para guardarlo aquí."
                        } else {
                            "No se encontraron fotos ni videos en este dispositivo."
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    GalleryGrid(
                        items = items,
                        columns = columns,
                        favorites = favorites,
                        selected = selected,
                        headerDates = sort == GallerySort.NEWEST ||
                            sort == GallerySort.OLDEST ||
                            sort == GallerySort.TIMELINE,
                        timeline = sort == GallerySort.TIMELINE,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 108.dp,
                        ),
                        onOpen = { index -> vm.openViewer(items, index) },
                        onLongPress = { item -> vm.toggleSelected(item.key) },
                    )
                }
            }
        }
    }

    if (sortOpen) {
        CyberDialog(title = "ORDENAR POR", onDismiss = { sortOpen = false }) {
            GallerySort.entries.forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            vm.setSort(entry)
                            sortOpen = false
                        }
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (sort == entry) palette.accent else Neon.Dim,
                        modifier = Modifier.weight(1f),
                    )
                    if (sort == entry) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            NeonButton(
                text = "CERRAR",
                modifier = Modifier.fillMaxWidth(),
                onClick = { sortOpen = false },
            )
        }
    }

    if (albumPicker) {
        AlbumPickerDialog(
            albums = albums,
            count = selectedItems.size,
            onDismiss = { albumPicker = false },
            onPick = { id ->
                vm.addToAlbum(id, selectedItems.map { it.key })
                albumPicker = false
            },
            onCreate = { name ->
                val id = vm.createAlbum(name, selectedItems.map { it.key })
                albumPicker = false
                if (id != null) vm.navigate(Screen.Album(id))
            },
        )
    }

    deleteTargets?.let { targets ->
        CyberDialog(
            title = "PAPELERA / BORRAR",
            onDismiss = { deleteTargets = null },
            accent = Neon.Danger,
        ) {
            Text(
                text = "${targets.size} archivos: a la papelera para recuperarlos, o borrarlos del dispositivo de forma definitiva.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { deleteTargets = null },
                )
                NeonButton(
                    text = "PAPELERA",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Yellow,
                    onClick = {
                        vm.moveToTrash(targets)
                        deleteTargets = null
                    },
                )
                NeonButton(
                    text = "BORRAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Danger,
                    onClick = {
                        deleteHandler(targets.map { it.uri })
                        deleteTargets = null
                    },
                )
            }
        }
    }
}
