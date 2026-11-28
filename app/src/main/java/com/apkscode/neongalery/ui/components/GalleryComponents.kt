package com.apkscode.neongalery.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.asBytes
import com.apkscode.neongalery.util.asClock
import com.apkscode.neongalery.util.asDateTime
import com.apkscode.neongalery.util.asDayHeader
import com.apkscode.neongalery.util.asDayTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

@Composable
fun GalleryThumb(
    item: GalleryItem,
    modifier: Modifier = Modifier,
    corner: Int = 10,
    showDuration: Boolean = true,
    showFavorite: Boolean = false,
    favorite: Boolean = false,
    contentScale: ContentScale = ContentScale.Crop,
    showMeta: Boolean = false,
) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val bitmap by produceState<BitmapHolder?>(null, item.key) {
        value = withContext(Dispatchers.IO) {
            GalleryRepository.loadThumbnail(context, item, 512)?.let { BitmapHolder(it) }
        }
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(corner.dp))
            .background(
                Brush.linearGradient(
                    listOf(Neon.Surface2, Neon.Surface3, Neon.Surface2),
                ),
            ),
    ) {
        val image = bitmap?.bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (item.isVideo) Icons.Rounded.Movie else Icons.Rounded.Image,
                    contentDescription = null,
                    tint = palette.accent.copy(alpha = 0.35f),
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        if (item.isVideo && contentScale == ContentScale.Crop) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .border(1.dp, palette.accent.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        if (item.isVideo && showDuration && item.durationMs > 0) {
            Text(
                text = item.durationMs.asClock(),
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Text,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        if (showFavorite && favorite) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Favorite,
                    contentDescription = "Favorito",
                    tint = palette.accent2,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        if (showMeta) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f)),
                        ),
                    )
                    .padding(horizontal = 5.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "${item.sizeBytes.asBytes()} • ${item.resolution}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Text,
                    fontSize = 8.sp,
                    maxLines = 1,
                )
                Text(
                    text = "${item.dateAddedMs.asDateTime()} • ${item.extension}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    fontSize = 7.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

data class BitmapHolder(val bitmap: android.graphics.Bitmap)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GalleryTile(
    item: GalleryItem,
    favorite: Boolean,
    selected: Boolean,
    selecting: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = LocalCyber.current
    val tileShape = if (palette.roundTiles) CircleShape else RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(tileShape)
            .background(Neon.Surface2)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        GalleryThumb(
            item = item,
            modifier = Modifier.fillMaxSize(),
            corner = if (palette.roundTiles) 500 else 0,
            showFavorite = !selecting,
            favorite = favorite,
            showDuration = true,
            showMeta = palette.showMeta,
        )
        if (selected) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(palette.accent.copy(alpha = 0.20f))
                    .border(2.dp, palette.accent, tileShape),
            )
        }
        if (selecting) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) palette.accent else Color.Black.copy(alpha = 0.55f),
                    )
                    .border(
                        1.dp,
                        if (selected) palette.accent else Color.White.copy(alpha = 0.55f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Neon.Bg,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        if (!selecting && !favorite && item.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Icon(
                    Icons.Rounded.Movie,
                    contentDescription = "Video",
                    tint = palette.accent,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
fun GalleryGrid(
    items: List<GalleryItem>,
    columns: Int,
    favorites: Set<String>,
    selected: Set<String>,
    headerDates: Boolean,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    timeline: Boolean = false,
    onOpen: (index: Int) -> Unit,
    onLongPress: (GalleryItem) -> Unit,
) {
    val groups = remember(items, headerDates, timeline) {
        if (headerDates) {
            items.groupBy {
                if (timeline) it.dateAddedMs.asDayHeader() else it.dateAddedMs.asDayTitle()
            }.toList()
        } else {
            listOf(null to items)
        }
    }
    val indexByKey = remember(items) {
        items.withIndex().associate { it.value.key to it.index }
    }
    val selecting = selected.isNotEmpty()
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns.coerceIn(2, 6)),
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        groups.forEachIndexed { groupIndex, (header, list) ->
            if (header != null) {
                item(
                    key = "header_${groupIndex}_$header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier
                                .size(width = 3.dp, height = 13.dp)
                                .background(LocalCyber.current.accent),
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = header,
                            style = MaterialTheme.typography.labelLarge,
                            color = Neon.Dim,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${list.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Neon.Dim2,
                        )
                    }
                }
            }
            gridItems(
                items = list,
                key = { it.key },
            ) { item ->
                val index = indexByKey[item.key] ?: 0
                GalleryTile(
                    item = item,
                    favorite = item.key in favorites,
                    selected = item.key in selected,
                    selecting = selecting,
                    onClick = {
                        if (selecting) onLongPress(item) else onOpen(index)
                    },
                    onLongClick = { onLongPress(item) },
                )
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(88.dp))
        }
    }
}

@Composable
fun DayHeader(text: String, count: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(width = 3.dp, height = 14.dp)
                .background(LocalCyber.current.accent),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = Neon.Dim,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim2,
        )
    }
}

@Composable
fun CyberSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Buscar por nombre o carpeta",
) {
    val palette = LocalCyber.current
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(
            color = Neon.Text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        ),
        cursorBrush = SolidColor(palette.accent),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(Neon.Surface.copy(alpha = 0.78f))
                    .border(
                        1.dp,
                        if (value.isBlank()) Neon.Dim2.copy(alpha = 0.45f)
                        else palette.accent.copy(alpha = 0.65f),
                        RoundedCornerShape(11.dp),
                    )
                    .padding(horizontal = 12.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Search,
                    contentDescription = null,
                    tint = if (value.isBlank()) Neon.Dim else palette.accent,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(9.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Neon.Dim2,
                        )
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Limpiar",
                        tint = Neon.Dim,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable { onValueChange("") },
                    )
                }
            }
        },
    )
}

@Composable
fun FullImage(
    item: GalleryItem,
    resetKey: String,
    modifier: Modifier = Modifier,
    onZoomChanged: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val bitmap by produceState<BitmapHolder?>(null, item.key) {
        value = withContext(Dispatchers.IO) {
            GalleryRepository.loadFullImage(context, item, 2048)?.let { BitmapHolder(it) }
        }
    }
    var scale by remember(resetKey) { mutableFloatStateOf(1f) }
    var offset by remember(resetKey) { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var lastTap by remember { mutableStateOf(0L) }
    LaunchedEffect(scale) { onZoomChanged(scale > 1.01f) }
    LaunchedEffect(resetKey) {
        scale = 1f
        offset = Offset.Zero
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { boxSize = it }
            .pointerInput(resetKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var multi = false
                    var moved = 0f
                    var active = true
                    while (active) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            multi = true
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            if ((zoom != 1f || pan != Offset.Zero) && boxSize.width > 0) {
                                val oldScale = scale
                                val newScale = (scale * zoom).coerceIn(1f, 5f)
                                val ratio = newScale / oldScale
                                val center = Offset(
                                    boxSize.width / 2f,
                                    boxSize.height / 2f,
                                )
                                offset = offset * ratio +
                                    (centroid - center) * (1f - ratio) + pan
                                scale = newScale
                                offset = if (scale <= 1.01f) Offset.Zero
                                else clampOffset(offset, boxSize, scale)
                                event.changes.forEach { it.consume() }
                            }
                        } else if (pressed.size == 1 && scale > 1.01f) {
                            val change = pressed.first()
                            val pan = change.position - change.previousPosition
                            if (pan != Offset.Zero) {
                                offset = clampOffset(offset + pan, boxSize, scale)
                                change.consume()
                            }
                        }
                        if (pressed.size == 1 && !multi) {
                            moved = max(
                                moved,
                                (pressed.first().position - down.position).getDistance(),
                            )
                        }
                        active = event.changes.any { it.pressed }
                    }
                    if (!multi && moved < viewConfiguration.touchSlop * 1.6f) {
                        val now = System.currentTimeMillis()
                        if (now - lastTap < 320L) {
                            if (scale > 1.01f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                            lastTap = 0L
                        } else {
                            lastTap = now
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap?.bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = item.title,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                        transformOrigin = TransformOrigin.Center
                    },
                contentScale = ContentScale.Fit,
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "DECODIFICANDO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
            }
        }
    }
}

private fun clampOffset(offset: Offset, size: IntSize, scale: Float): Offset {
    val maxX = size.width * (scale - 1f) / 2f
    val maxY = size.height * (scale - 1f) / 2f
    return Offset(
        offset.x.coerceIn(-maxX, maxX),
        offset.y.coerceIn(-maxY, maxY),
    )
}

@Composable
fun MissingMedia() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Rounded.BrokenImage,
            contentDescription = null,
            tint = Neon.Dim2,
            modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "ARCHIVO NO DISPONIBLE",
            style = MaterialTheme.typography.labelMedium,
            color = Neon.Dim,
        )
    }
}
