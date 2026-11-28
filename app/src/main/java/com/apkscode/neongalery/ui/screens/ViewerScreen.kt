package com.apkscode.neongalery.ui.screens

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.apkscode.neongalery.data.GalleryItem
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.components.CyberDialog
import com.apkscode.neongalery.ui.components.FullImage
import com.apkscode.neongalery.ui.components.GalleryThumb
import com.apkscode.neongalery.ui.components.MissingMedia
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.NeonSeekBar
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.asBytes
import com.apkscode.neongalery.util.asClock
import com.apkscode.neongalery.util.asDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ViewerScreen(vm: GalleryViewModel) {
    val viewer by vm.viewer.collectAsState()
    val state = viewer
    if (state == null || state.items.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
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
            Spacer(Modifier.height(12.dp))
            Text(
                text = "ARCHIVO NO DISPONIBLE",
                style = MaterialTheme.typography.labelMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(20.dp))
            NeonButton(text = "VOLVER", onClick = { vm.back() })
        }
        return
    }
    val items = state.items
    val context = LocalContext.current
    val palette = LocalCyber.current
    val favorites by vm.store.favorites.collectAsState()
    val slideshowSeconds by vm.store.slideshowSeconds.collectAsState()
    val deleteHandler = LocalDeleteHandler.current
    val view = LocalView.current

    val player = remember { ExoPlayer.Builder(context).build() }
    val scope = rememberCoroutineScope()
    DisposableEffect(player) {
        onDispose { player.release() }
    }

    val itemsRef = remember { mutableStateOf(items) }
    itemsRef.value = items
    val pagerState = rememberPagerState(
        initialPage = state.index.coerceIn(0, items.lastIndex.coerceAtLeast(0)),
        pageCount = { itemsRef.value.size },
    )
    val currentPage = pagerState.currentPage.coerceIn(0, items.lastIndex.coerceAtLeast(0))
    val current = items.getOrNull(currentPage)

    var zoomed by remember { mutableStateOf(false) }
    var slideshow by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    DisposableEffect(slideshow) {
        view.keepScreenOn = slideshow
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(pagerState.currentPage) {
        vm.setViewerIndex(pagerState.currentPage)
        zoomed = false
        val item = itemsRef.value.getOrNull(pagerState.currentPage)
        if (item?.isVideo != true) player.pause()
    }

    LaunchedEffect(slideshow, pagerState.currentPage) {
        if (!slideshow) return@LaunchedEffect
        if (itemsRef.value.isEmpty()) return@LaunchedEffect
        val item = itemsRef.value.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
        if (item.isVideo) return@LaunchedEffect
        delay(slideshowSeconds * 1000L)
        if (itemsRef.value.isEmpty()) return@LaunchedEffect
        val next = (pagerState.currentPage + 1) % itemsRef.value.size
        pagerState.animateScrollToPage(next)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !zoomed,
        ) { page ->
            val item = items.getOrNull(page)
            if (item == null) {
                MissingMedia()
            } else if (item.isVideo) {
                VideoPage(
                    item = item,
                    player = player,
                    isCurrent = page == pagerState.currentPage,
                )
            } else {
                FullImage(
                    item = item,
                    resetKey = item.key,
                    onZoomChanged = { value ->
                        if (page == pagerState.currentPage) zoomed = value
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.82f), Color.Transparent),
                    ),
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NeonIconButton(
                    Icons.Rounded.ArrowBack,
                    "Volver",
                    tint = palette.accent,
                    size = 38.dp,
                    onClick = { vm.back() },
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = current?.title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Neon.Text,
                        maxLines = 1,
                    )
                    Text(
                        text = "${currentPage + 1} / ${items.size} • ${current?.extension.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                }
                if (current != null) {
                    NeonIconButton(
                        if (current.key in favorites) Icons.Rounded.Favorite
                        else Icons.Rounded.FavoriteBorder,
                        "Favorito",
                        tint = palette.accent2,
                        size = 38.dp,
                        selected = current.key in favorites,
                        onClick = { vm.toggleFavorite(current) },
                    )
                    Spacer(Modifier.width(6.dp))
                    NeonIconButton(
                        Icons.Rounded.Slideshow,
                        "Presentación",
                        tint = if (slideshow) Neon.Lime else palette.accent,
                        size = 38.dp,
                        selected = slideshow,
                        onClick = { slideshow = !slideshow },
                    )
                    Spacer(Modifier.width(6.dp))
                    Box {
                        NeonIconButton(
                            Icons.Rounded.MoreVert,
                            "Más opciones",
                            tint = Neon.Dim,
                            size = 38.dp,
                            onClick = { menuOpen = true },
                        )
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            ViewerMenuItem("COMPARTIR", Icons.Rounded.Share) {
                                menuOpen = false
                                MediaActions.share(context, current)
                            }
                            if (!current.isVideo) {
                                ViewerMenuItem("EDITAR", Icons.Rounded.Edit) {
                                    menuOpen = false
                                    vm.openEditor(current)
                                }
                                ViewerMenuItem("FONDO DE PANTALLA", Icons.Rounded.Wallpaper) {
                                    menuOpen = false
                                    vm.setWallpaper(current)
                                }
                            }
                            ViewerMenuItem("INFORMACIÓN", Icons.Rounded.Info) {
                                menuOpen = false
                                showInfo = true
                            }
                            ViewerMenuItem("ABRIR CON", Icons.Rounded.OpenInNew) {
                                menuOpen = false
                                MediaActions.openWith(context, current)
                            }
                            ViewerMenuItem("A PAPELERA", Icons.Rounded.Delete, Neon.Yellow) {
                                menuOpen = false
                                showDelete = true
                            }
                        }
                    }
                }
            }
        }

        if (current != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f)),
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(top = 24.dp, bottom = 8.dp),
            ) {
                if (current.isVideo) {
                    VideoControls(player = player, modifier = Modifier.padding(horizontal = 16.dp))
                }
                Filmstrip(
                    items = items,
                    currentPage = currentPage,
                    onSelect = { index ->
                        slideshow = false
                        scope.launch { pagerState.animateScrollToPage(index) }
                    },
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerAction(
                        Icons.Rounded.Share,
                        "COMPARTIR",
                        palette.accent,
                    ) { MediaActions.share(context, current) }
                    ViewerAction(
                        if (current.key in favorites) Icons.Rounded.Favorite
                        else Icons.Rounded.FavoriteBorder,
                        "FAVORITO",
                        palette.accent2,
                    ) { vm.toggleFavorite(current) }
                    if (!current.isVideo) {
                        ViewerAction(
                            Icons.Rounded.Edit,
                            "EDITAR",
                            Neon.Lime,
                        ) { vm.openEditor(current) }
                        ViewerAction(
                            Icons.Rounded.Wallpaper,
                            "FONDO",
                            Neon.Yellow,
                        ) { vm.setWallpaper(current) }
                    }
                    ViewerAction(
                        Icons.Rounded.Info,
                        "INFO",
                        Neon.Purple,
                    ) { showInfo = true }
                    ViewerAction(
                        Icons.Rounded.Delete,
                        "PAPELERA",
                        Neon.Yellow,
                    ) { showDelete = true }
                }
            }
        }
    }

    if (showInfo && current != null) {
        CyberDialog(title = "INFORMACIÓN", onDismiss = { showInfo = false }) {
            InfoRow("NOMBRE", current.name)
            InfoRow("CARPETA", current.bucketName)
            InfoRow("RUTA", current.relativePath)
            InfoRow("TIPO", current.mimeType.ifBlank { if (current.isVideo) "VIDEO" else "IMAGEN" })
            InfoRow("RESOLUCIÓN", if (current.isVideo) "—" else current.resolution)
            if (current.isVideo) InfoRow("DURACIÓN", current.durationMs.asClock())
            InfoRow("TAMAÑO", current.sizeBytes.asBytes())
            InfoRow("FECHA", current.dateAddedMs.asDateTime())
            Spacer(Modifier.height(14.dp))
            NeonButton(
                text = "CERRAR",
                modifier = Modifier.fillMaxWidth(),
                onClick = { showInfo = false },
            )
        }
    }

    if (showDelete && current != null) {
        CyberDialog(
            title = "PAPELERA / BORRAR",
            onDismiss = { showDelete = false },
            accent = Neon.Danger,
        ) {
            Text(
                text = "\"${current.name}\" puede ir a la papelera (recuperable) o borrarse del dispositivo (definitivo).",
                style = MaterialTheme.typography.bodyMedium,
                color = Neon.Dim,
            )
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeonButton(
                    text = "CANCELAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Dim,
                    onClick = { showDelete = false },
                )
                NeonButton(
                    text = "PAPELERA",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Yellow,
                    onClick = {
                        showDelete = false
                        vm.moveToTrash(listOf(current))
                    },
                )
                NeonButton(
                    text = "BORRAR",
                    modifier = Modifier.weight(1f),
                    accent = Neon.Danger,
                    onClick = {
                        showDelete = false
                        deleteHandler(listOf(current.uri))
                    },
                )
            }
        }
    }
}

@Composable
private fun ViewerMenuItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color = Neon.Text,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = color,
            )
        },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
        },
        onClick = onClick,
    )
}

@Composable
private fun ViewerAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(Modifier.padding(vertical = 5.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim2,
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = Neon.Text,
        )
    }
}

@Composable
private fun Filmstrip(
    items: List<GalleryItem>,
    currentPage: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = LocalCyber.current
    val listState = rememberLazyListState()
    LaunchedEffect(currentPage) {
        if (items.isNotEmpty()) {
            listState.animateScrollToItem(currentPage.coerceIn(0, items.lastIndex))
        }
    }
    LazyRow(
        state = listState,
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .padding(top = 4.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        itemsIndexed(items, key = { _, item -> item.key }) { index, item ->
            val active = index == currentPage
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .border(
                        if (active) 2.dp else 1.dp,
                        if (active) palette.accent else Color.White.copy(alpha = 0.16f),
                        RoundedCornerShape(7.dp),
                    )
                    .clickable { onSelect(index) },
            ) {
                GalleryThumb(
                    item = item,
                    modifier = Modifier.fillMaxSize(),
                    corner = 0,
                    showDuration = false,
                    showFavorite = false,
                )
            }
        }
    }
}

@Composable
private fun VideoControls(player: ExoPlayer, modifier: Modifier = Modifier) {
    var position by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var buffered by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    val palette = LocalCyber.current
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(playing) {
        while (true) {
            position = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            buffered = player.bufferedPosition.coerceAtLeast(0L)
            delay(400)
        }
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NeonIconButton(
            icon = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pausar" else "Reproducir",
            tint = palette.accent,
            size = 38.dp,
            onClick = {
                if (player.isPlaying) player.pause() else player.play()
            },
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = position.asClock(),
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
        )
        Spacer(Modifier.width(8.dp))
        NeonSeekBar(
            positionMs = position,
            durationMs = duration,
            bufferedMs = buffered,
            modifier = Modifier.weight(1f),
            onSeek = { player.seekTo(it) },
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = duration.asClock(),
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
        )
    }
}

@Composable
private fun VideoPage(
    item: GalleryItem,
    player: ExoPlayer,
    isCurrent: Boolean,
) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val textureView = remember { TextureView(context) }
    var playing by remember { mutableStateOf(player.isPlaying) }
    var error by remember(item.key) { mutableStateOf(false) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }

            override fun onPlayerError(playbackException: androidx.media3.common.PlaybackException) {
                error = true
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    DisposableEffect(isCurrent, textureView) {
        if (isCurrent) player.setVideoTextureView(textureView)
        onDispose {
            if (isCurrent) player.clearVideoTextureView(textureView)
        }
    }

    LaunchedEffect(item.key, isCurrent) {
        if (isCurrent) {
            error = false
            player.pause()
            player.playWhenReady = false
            player.setMediaItem(MediaItem.fromUri(item.uri))
            player.prepare()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (!error) {
            AndroidView(
                factory = { textureView },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (!playing) {
            GalleryThumb(
                item = item,
                modifier = Modifier.fillMaxSize(),
                corner = 0,
                showDuration = false,
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            )
        }
        if (!playing && !error) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(1.5.dp, palette.accent.copy(alpha = 0.8f), CircleShape)
                    .clickable { player.play() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Reproducir video",
                    tint = palette.accent,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
        if (error) {
            MissingMedia()
        }
    }
}
