package com.apkscode.neongalery.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.Screen
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberSearchField
import com.apkscode.neongalery.ui.components.CyberTopBar
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryGrid
import com.apkscode.neongalery.ui.components.GalleryThumb
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.components.SelectionBar
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.asBytes

@Composable
fun AlbumsScreen(vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val albums by vm.albums.collectAsState()
    val all by vm.items.collectAsState()
    var createOpen by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            title = "ÁLBUMES",
            subtitle = "${albums.size} ÁLBUMES MANUALES",
            accent = palette.accent,
            onBack = { vm.back() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            NeonButton(
                text = "NUEVO ÁLBUM",
                icon = Icons.Rounded.Album,
                modifier = Modifier.fillMaxWidth(),
                accent = palette.accent2,
                onClick = { createOpen = true },
            )
        }
        Box(Modifier.weight(1f)) {
            if (albums.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Album,
                    title = "SIN ÁLBUMES",
                    subtitle = "Crea uno y añade fotos desde la selección múltiple de la galería.",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(albums, key = { it.id }) { album ->
                        val cover = album.keys.asSequence()
                            .mapNotNull { key -> all.firstOrNull { it.key == key } }
                            .firstOrNull()
                        NeonPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.navigate(Screen.Album(album.id)) },
                            accent = palette.accent,
                            corner = 12.dp,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (cover != null) {
                                    GalleryThumb(
                                        item = cover,
                                        modifier = Modifier.size(52.dp),
                                        showDuration = false,
                                    )
                                } else {
                                    Box(
                                        Modifier
                                            .size(52.dp)
                                            .padding(6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        androidx.compose.material3.Icon(
                                            Icons.Rounded.Album,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = album.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Neon.Text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${album.keys.size} ARCHIVOS • ${
                                            all.filter { it.key in album.keys }.sumOf { it.sizeBytes }.asBytes()
                                        }",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                    )
                                }
                                NeonIconButton(
                                    Icons.Rounded.Delete,
                                    "Eliminar álbum",
                                    tint = Neon.Danger,
                                    size = 34.dp,
                                    onClick = { pendingDelete = album.id },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (createOpen) {
        CyberDialog(title = "NUEVO ÁLBUM", onDismiss = { createOpen = false }) {
            Text(
                text = "Puedes añadir archivos después desde la opción ÁLBUM de la multiselección.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(10.dp))
            CyberSearchField(value = name, onValueChange = { name = it }, placeholder = "Nombre del álbum")
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { createOpen = false },
                )
                NeonButton(
                    text = "CREAR",
                    modifier = Modifier.weight(1f),
                    accent = palette.accent2,
                    onClick = {
                        val id = vm.store.createAlbum(name, emptyList())
                        name = ""
                        createOpen = false
                        vm.showMessage("ÁLBUM CREADO")
                        vm.navigate(Screen.Album(id))
                    },
                )
            }
        }
    }

    pendingDelete?.let { id ->
        CyberDialog(title = "ELIMINAR ÁLBUM", onDismiss = { pendingDelete = null }, accent = Neon.Danger) {
            Text(
                text = "Se borrará solo el álbum. Tus fotos y videos seguirán en la galería.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { pendingDelete = null },
                )
                NeonButton(
                    text = "ELIMINAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Danger,
                    onClick = {
                        vm.store.deleteAlbum(id)
                        pendingDelete = null
                        vm.showMessage("ÁLBUM ELIMINADO")
                    },
                )
            }
        }
    }
}

@Composable
fun AlbumScreen(vm: GalleryViewModel, screen: Screen.Album) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val palette = LocalCyber.current
    val deleteHandler = com.apkscode.neongalery.ui.LocalDeleteHandler.current
    val albums by vm.albums.collectAsState()
    val album = albums.firstOrNull { it.id == screen.albumId }
    val items by vm.albumItemsFlow(screen.albumId).collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val selected by vm.selected.collectAsState()
    val selectedItems by vm.selectedItems.collectAsState()
    val columns by vm.store.columns.collectAsState()
    var deleteTargets by remember { mutableStateOf<List<com.apkscode.neongalery.data.GalleryItem>?>(null) }

    Column(Modifier.fillMaxSize()) {
        if (selected.isNotEmpty()) {
            SelectionBar(
                count = selected.size,
                onClose = { vm.clearSelection() },
                onSelectAll = { vm.selectAll(items.map { it.key }) },
                onShare = { com.apkscode.neongalery.util.MediaActions.shareAll(context, selectedItems) },
                onFavorite = { vm.favoriteSelection(true) },
                onWallpaper = { vm.setWallpaperSelection() },
                onHide = {},
                onTrash = { vm.moveToTrash(selectedItems) },
                onDelete = { deleteTargets = selectedItems },
                onAlbum = { vm.removeFromAlbum(screen.albumId, selectedItems.map { it.key }) },
                onSecure = { vm.addToSecure(selectedItems.map { it.key }) },
                onZip = { vm.exportZipSelection() },
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                NeonButton(
                    text = "QUITAR DEL ÁLBUM",
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Yellow,
                    onClick = { vm.removeFromAlbum(screen.albumId, selectedItems.map { it.key }) },
                )
            }
        } else {
            CyberTopBar(
                title = album?.name ?: "ÁLBUM",
                subtitle = "${items.size} ARCHIVOS • ${items.sumOf { it.sizeBytes }.asBytes()}",
                accent = palette.accent,
                onBack = { vm.back() },
            )
        }
        Box(Modifier.weight(1f)) {
            if (album == null) {
                EmptyState(
                    icon = Icons.Rounded.Album,
                    title = "ÁLBUM NO DISPONIBLE",
                    subtitle = "Puede que se haya eliminado.",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Album,
                    title = "ÁLBUM VACÍO",
                    subtitle = "Selecciona archivos en la galería y pulsa ÁLBUM para añadirlos.",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                GalleryGrid(
                    items = items,
                    columns = columns,
                    favorites = favorites,
                    selected = selected,
                    headerDates = false,
                    contentPadding = PaddingValues(16.dp),
                    onOpen = { index -> vm.openViewer(items, index) },
                    onLongPress = { item -> vm.toggleSelected(item.key) },
                )
            }
        }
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
