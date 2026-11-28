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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberTopBar
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryGrid
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.components.SelectionBar
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.asBytes

@Composable
fun SecureScreen(vm: GalleryViewModel) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val deleteHandler = LocalDeleteHandler.current
    val pinSet by vm.store.securePinSet.collectAsState()
    val items by vm.secureItems.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val selected by vm.selected.collectAsState()
    val selectedItems by vm.selectedItems.collectAsState()
    val columns by vm.store.columns.collectAsState()
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var deleteTargets by remember { mutableStateOf<List<GalleryItem>?>(null) }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (!unlocked) {
            CyberTopBar(
                title = "CARPETA SEGURA",
                subtitle = "ACCESO CON PIN",
                accent = palette.accent,
                onBack = { vm.back() },
            )
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                NeonPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    accent = palette.accent,
                    corner = 16.dp,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(46.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = if (pinSet) "INTRODUCE TU PIN" else "CREA UN PIN DE 4 DÍGITOS O MÁS",
                            style = MaterialTheme.typography.titleMedium,
                            color = Neon.Text,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "El PIN se guarda como hash con sal. Los archivos no se mueven ni se borran.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neon.Dim,
                        )
                        Spacer(Modifier.height(18.dp))
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { pin = it.filter { char -> char.isDigit() }.take(12) },
                            label = { Text("PIN") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!pinSet) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = confirm,
                                onValueChange = { confirm = it.filter { char -> char.isDigit() }.take(12) },
                                label = { Text("REPETIR PIN") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = KeyboardType.NumberPassword,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        NeonButton(
                            text = if (pinSet) "DESBLOQUEAR" else "CREAR PIN",
                            icon = Icons.Rounded.Lock,
                            modifier = Modifier.fillMaxWidth(),
                            accent = palette.accent2,
                            onClick = {
                                if (!pinSet) {
                                    if (pin.length >= 4 && pin == confirm && vm.setSecurePin(pin)) {
                                        unlocked = true
                                        pin = ""
                                        confirm = ""
                                    } else {
                                        vm.showMessage("LOS PINES NO COINCIDEN O SON DEMASIADO CORTOS")
                                    }
                                } else if (vm.unlockSecure(pin)) {
                                    unlocked = true
                                    pin = ""
                                }
                            },
                        )
                    }
                }
            }
        } else {
            if (selected.isNotEmpty()) {
                SelectionBar(
                    count = selected.size,
                    onClose = { vm.clearSelection() },
                    onSelectAll = { vm.selectAll(items.map { it.key }) },
                    onShare = { MediaActions.shareAll(context, selectedItems) },
                    onFavorite = { vm.favoriteSelection(true) },
                    onWallpaper = { vm.setWallpaperSelection() },
                    onHide = {},
                    onTrash = { vm.moveToTrash(selectedItems) },
                    onDelete = { deleteTargets = selectedItems },
                    onAlbum = {},
                    onSecure = { vm.removeFromSecure(selectedItems.map { it.key }) },
                    onZip = { vm.exportZipSelection() },
                )
            } else {
                CyberTopBar(
                    title = "CARPETA SEGURA",
                    subtitle = "${items.size} ARCHIVOS OCULTOS • ${items.sumOf { it.sizeBytes }.asBytes()}",
                    accent = palette.accent,
                    onBack = { vm.back() },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    NeonButton(
                        text = "BLOQUEAR",
                        icon = Icons.Rounded.Lock,
                        modifier = Modifier.weight(1f),
                        accent = palette.accent,
                        onClick = { unlocked = false },
                    )
                    Spacer(Modifier.padding(8.dp))
                    NeonButton(
                        text = "SACAR TODO",
                        modifier = Modifier.weight(1f),
                        accent = Neon.Lime,
                        enabled = items.isNotEmpty(),
                        onClick = { vm.removeFromSecure(items.map { it.key }) },
                    )
                }
            }
            Box(Modifier.weight(1f)) {
                if (items.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.Lock,
                        title = "CARPETA SEGURA VACÍA",
                        subtitle = "Selecciona fotos o videos en la galería y pulsa SEGURO. Los originales no se borran.",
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
