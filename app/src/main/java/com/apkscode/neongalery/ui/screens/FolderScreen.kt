package com.apkscode.neongalery.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.Screen
import com.apkscode.neongalery.ui.components.AlbumPickerDialog
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberSearchField
import com.apkscode.neongalery.ui.components.CyberTopBar
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryGrid
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.SelectionBar
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.asBytes

@Composable
fun FolderScreen(vm: GalleryViewModel, screen: Screen.Folder) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val bucketItems by vm.bucketItemsFlow(screen.bucketId).collectAsState()
    val albums by vm.albums.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val selected by vm.selected.collectAsState()
    val selectedItems by vm.selectedItems.collectAsState()
    val columns by vm.store.columns.collectAsState()
    val deleteHandler = LocalDeleteHandler.current
    var query by remember { mutableStateOf("") }
    var albumPicker by remember { mutableStateOf(false) }
    var deleteTargets by remember { mutableStateOf<List<GalleryItem>?>(null) }

    val items = remember(bucketItems, query) {
        bucketItems.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true)
        }
    }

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
            CyberTopBar(
                title = screen.name,
                subtitle = "${items.size} ARCHIVOS • ${items.sumOf { it.sizeBytes }.asBytes()}",
                accent = palette.accent,
                onBack = { vm.back() },
            )
            CyberSearchField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.padding(horizontal = 16.dp),
                placeholder = "Buscar en esta carpeta",
            )
            Spacer(Modifier.height(8.dp))
        }

        Box(Modifier.weight(1f)) {
            if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.FolderOpen,
                    title = "CARPETA VACÍA",
                    subtitle = if (query.isBlank()) {
                        "Los archivos de esta carpeta ya no están disponibles."
                    } else {
                        "No hay resultados para \"$query\"."
                    },
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                GalleryGrid(
                    items = items,
                    columns = columns,
                    favorites = favorites,
                    selected = selected,
                    headerDates = true,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 24.dp,
                    ),
                    onOpen = { index -> vm.openViewer(items, index) },
                    onLongPress = { item -> vm.toggleSelected(item.key) },
                )
            }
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
