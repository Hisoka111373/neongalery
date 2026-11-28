package com.apkscode.neongalery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Warning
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
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberTopBar
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryThumb
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.asBytes

@Composable
fun TrashScreen(vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val items by vm.trashItems.collectAsState()
    val deleteHandler = LocalDeleteHandler.current
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            title = "PAPELERA",
            subtitle = "${items.size} ARCHIVOS • ${items.sumOf { it.sizeBytes }.asBytes()}",
            accent = palette.accent,
            onBack = { vm.back() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            NeonButton(
                text = "RESTAURAR TODO",
                icon = Icons.Rounded.Restore,
                modifier = Modifier.weight(1f),
                accent = Neon.Lime,
                enabled = items.isNotEmpty(),
                onClick = { vm.restoreFromTrash(items.map { it.key }) },
            )
            Spacer(Modifier.width(8.dp))
            NeonButton(
                text = "VACIAR",
                icon = Icons.Rounded.Delete,
                modifier = Modifier.weight(1f),
                accent = Neon.Danger,
                enabled = items.isNotEmpty(),
                onClick = { confirmEmpty = true },
            )
        }
        Box(Modifier.weight(1f)) {
            if (items.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Delete,
                    title = "PAPELERA VACÍA",
                    subtitle = "Al borrar una foto o un video, aparece aquí para poder recuperarlo.",
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items, key = { it.key }) { item ->
                        TrashRow(item, vm, deleteHandler)
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        CyberDialog(
            title = "VACIAR PAPELERA",
            onDismiss = { confirmEmpty = false },
            accent = Neon.Danger,
        ) {
            Text(
                text = "Los ${items.size} archivos se borrarán del dispositivo de forma definitiva.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.size(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { confirmEmpty = false },
                )
                NeonButton(
                    text = "BORRAR TODO",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Danger,
                    onClick = {
                        deleteHandler(items.map { it.uri })
                        confirmEmpty = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TrashRow(
    item: GalleryItem,
    vm: GalleryViewModel,
    deleteHandler: (List<android.net.Uri>) -> Unit,
) {
    val palette = LocalCyber.current
    NeonPanel(
        modifier = Modifier.fillMaxWidth(),
        accent = palette.accent,
        corner = 12.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryThumb(
                item = item,
                modifier = Modifier.size(52.dp),
                showDuration = false,
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Neon.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${item.extension} • ${item.sizeBytes.asBytes()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
            }
            NeonIconButton(
                Icons.Rounded.Restore,
                "Restaurar",
                tint = Neon.Lime,
                size = 34.dp,
                onClick = { vm.restoreFromTrash(listOf(item.key)) },
            )
            Spacer(Modifier.width(4.dp))
            NeonIconButton(
                Icons.Rounded.Warning,
                "Borrar definitivamente",
                tint = Neon.Danger,
                size = 34.dp,
                onClick = { deleteHandler(listOf(item.uri)) },
            )
        }
    }
}
