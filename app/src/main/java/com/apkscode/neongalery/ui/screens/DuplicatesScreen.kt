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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.DuplicateGroup
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.components.CyberTopBar
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryThumb
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.components.SectionLabel
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.asBytes
import com.apkscode.neongalery.util.asDateTime

@Composable
fun DuplicatesScreen(vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val groups by vm.duplicateGroups.collectAsState()
    val busy by vm.duplicatesBusy.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        CyberTopBar(
            title = "DUPLICADOS",
            subtitle = "${groups.size} GRUPOS • ${groups.sumOf { it.wastedBytes }.asBytes()} RECUPERABLES",
            accent = palette.accent,
            onBack = { vm.back() },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            NeonButton(
                text = if (busy) "ANALIZANDO..." else "BUSCAR DUPLICADOS",
                icon = Icons.Rounded.ContentCopy,
                modifier = Modifier.fillMaxWidth(),
                accent = palette.accent2,
                enabled = !busy,
                onClick = { vm.computeDuplicates() },
            )
        }
        Box(Modifier.weight(1f)) {
            when {
                busy && groups.isEmpty() -> CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .size(34.dp)
                        .align(Alignment.Center),
                )
                groups.isEmpty() -> EmptyState(
                    icon = Icons.Rounded.ContentCopy,
                    title = "SIN GRUPOS DUPLICADOS",
                    subtitle = "Pulsa BUSCAR DUPLICADOS para comparar tamaño y una muestra del contenido. Los videos no se leen completos.",
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(groups, key = { it.key }) { group -> DuplicateCard(group, vm) }
                }
            }
        }
    }
}

@Composable
private fun DuplicateCard(group: DuplicateGroup, vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val keys = group.items.map { it.key }
    Column(Modifier.fillMaxWidth()) {
        SectionLabel("${group.items.size} IGUALES • ${group.wastedBytes.asBytes()} RECUPERABLES")
        Spacer(Modifier.height(6.dp))
        NeonPanel(
            modifier = Modifier.fillMaxWidth(),
            accent = palette.accent,
            corner = 12.dp,
        ) {
            Column(Modifier.padding(10.dp)) {
                group.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GalleryThumb(
                            item = item,
                            modifier = Modifier.size(48.dp),
                            showDuration = false,
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = Neon.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${item.sizeBytes.asBytes()} • ${item.dateAddedMs.asDateTime()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                maxLines = 1,
                            )
                        }
                        NeonIconButton(
                            Icons.Rounded.Restore,
                            "Restaurar",
                            tint = Neon.Lime,
                            size = 32.dp,
                            onClick = { vm.restoreFromTrash(listOf(item.key)) },
                        )
                        Spacer(Modifier.width(3.dp))
                        NeonIconButton(
                            Icons.Rounded.Delete,
                            "A la papelera",
                            tint = Neon.Yellow,
                            size = 32.dp,
                            onClick = { vm.moveToTrash(listOf(item)) },
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = "MANTENER 1",
                        modifier = Modifier.weight(1f),
                        accent = Neon.Yellow,
                        onClick = { vm.moveToTrash(group.items.drop(1)) },
                    )
                    NeonButton(
                        text = "RESTAURAR TODO",
                        modifier = Modifier.weight(1f),
                        accent = Neon.Lime,
                        onClick = { vm.restoreFromTrash(keys) },
                    )
                }
            }
        }
    }
}
