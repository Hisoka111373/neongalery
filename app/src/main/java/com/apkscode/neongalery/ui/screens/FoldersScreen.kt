package com.apkscode.neongalery.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.GalleryBucket
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.Screen
import com.apkscode.neongalery.ui.components.CyberChip
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.CyberSearchField
import com.apkscode.neongalery.ui.components.EmptyState
import com.apkscode.neongalery.ui.components.GalleryThumb
import com.apkscode.neongalery.ui.components.GlitchText
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.asBytes

@Composable
fun FoldersScreen(vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val buckets by vm.buckets.collectAsState()
    val hidden by vm.store.hiddenBuckets.collectAsState()
    var query by remember { mutableStateOf("") }
    var hideTarget by remember { mutableStateOf<GalleryBucket?>(null) }

    val filtered = remember(buckets, query) {
        if (query.isBlank()) buckets
        else buckets.filter { it.name.contains(query, ignoreCase = true) }
    }
    val totalSize = remember(filtered) { filtered.sumOf { it.sizeBytes } }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                GlitchText(
                    text = "CARPETAS",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Neon.Text,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${filtered.size} CARPETAS • ${totalSize.asBytes()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
            }
            Box(
                Modifier
                    .size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = palette.accent2,
                    modifier = Modifier.size(30.dp),
                )
            }
        }
        CyberSearchField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.padding(horizontal = 16.dp),
            placeholder = "Buscar carpeta",
        )
        if (hidden.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = Neon.Yellow,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${hidden.size} CARPETAS OCULTAS",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Yellow,
                    modifier = Modifier.weight(1f),
                )
                CyberChip(
                    text = "GESTIONAR",
                    selected = false,
                    accent = Neon.Yellow,
                    onClick = { vm.goRoot(Screen.Settings) },
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.weight(1f)) {
            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.Folder,
                    title = if (query.isBlank()) "SIN CARPETAS" else "SIN RESULTADOS",
                    subtitle = if (query.isBlank()) {
                        "Las carpetas aparecen cuando hay fotos o videos en el dispositivo."
                    } else {
                        "No hay carpetas que coincidan con \"$query\"."
                    },
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 108.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.key }) { bucket ->
                        BucketCard(
                            bucket = bucket,
                            onClick = { vm.openFolder(bucket.id, bucket.name) },
                            onLongClick = { hideTarget = bucket },
                        )
                    }
                }
            }
        }
    }

    hideTarget?.let { bucket ->
        CyberDialog(
            title = "OCULTAR CARPETA",
            onDismiss = { hideTarget = null },
            accent = Neon.Yellow,
        ) {
            Text(
                text = "\"${bucket.name}\" dejará de aparecer en la galería. Puedes recuperarla desde Ajustes.",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { hideTarget = null },
                )
                NeonButton(
                    text = "OCULTAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Yellow,
                    onClick = {
                        vm.hideBucket(bucket.id, bucket.name)
                        hideTarget = null
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BucketCard(
    bucket: GalleryBucket,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalCyber.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(13.dp))
            .background(Neon.Surface.copy(alpha = 0.85f))
            .border(1.dp, Neon.Dim2.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
        ) {
            GalleryThumb(
                item = bucket.cover,
                modifier = Modifier.fillMaxSize(),
                corner = 0,
                showFavorite = false,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    ),
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (bucket.videoCount > 0) {
                    Icon(
                        Icons.Rounded.Movie,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(10.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                Text(
                    text = "${bucket.count}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 9.dp, vertical = 7.dp),
            ) {
                Text(
                    text = bucket.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Neon.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${bucket.count} ARCHIVOS",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = Neon.Dim,
                modifier = Modifier.size(12.dp),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = bucket.cover.bucketName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = bucket.sizeBytes.asBytes(),
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim2,
            )
        }
    }
}
