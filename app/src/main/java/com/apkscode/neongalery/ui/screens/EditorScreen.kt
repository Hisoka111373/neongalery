package com.apkscode.neongalery.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateLeft
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.data.PhotoAspect
import com.apkscode.neongalery.data.PhotoFilter
import com.apkscode.neongalery.data.buildPhotoMatrix
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.components.CyberChip
import com.apkscode.neongalery.ui.components.CyberSlider
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.util.MediaActions
import com.apkscode.neongalery.util.applyColorMatrix
import com.apkscode.neongalery.util.transformBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class EditorTool(val label: String) {
    FILTERS("FILTROS"),
    ADJUST("AJUSTES"),
    CROP("RECORTE"),
    TRANSFORM("TRANSFORMAR"),
}

@Composable
fun EditorScreen(vm: GalleryViewModel) {
    val context = LocalContext.current
    val palette = LocalCyber.current
    val editing by vm.editing.collectAsState()
    val item = editing
    if (item == null) {
        LaunchedEffect(Unit) { vm.back() }
        return
    }

    val base by produceState<Bitmap?>(null, item.key) {
        value = withContext(Dispatchers.IO) {
            GalleryRepository.loadFullImage(context, item, 2048)
        }
    }
    var rotation by remember(item.key) { mutableIntStateOf(0) }
    var flipH by remember(item.key) { mutableStateOf(false) }
    var flipV by remember(item.key) { mutableStateOf(false) }
    var aspect by remember(item.key) { mutableStateOf(PhotoAspect.ORIGINAL) }
    var filter by remember(item.key) { mutableStateOf(PhotoFilter.ORIGINAL) }
    var brightness by remember(item.key) { mutableFloatStateOf(0f) }
    var contrast by remember(item.key) { mutableFloatStateOf(1f) }
    var saturation by remember(item.key) { mutableFloatStateOf(1f) }
    var tool by remember(item.key) { mutableStateOf(EditorTool.FILTERS) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val transformed by produceState<Bitmap?>(null, base, rotation, flipH, flipV, aspect) {
        val source = base
        value = if (source == null) {
            null
        } else {
            withContext(Dispatchers.Default) {
                runCatching {
                    transformBitmap(source, rotation, flipH, flipV, aspect)
                }.getOrNull()
            }
        }
    }
    val matrix = remember(filter, brightness, contrast, saturation) {
        buildPhotoMatrix(
            filter = filter,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
        )
    }
    val colorFilter = remember(matrix) { ColorFilter.colorMatrix(matrix) }

    fun export(share: Boolean) {
        val source = transformed ?: return
        if (busy) return
        scope.launch {
            busy = true
            val uri = withContext(Dispatchers.IO) {
                runCatching {
                    val filtered = applyColorMatrix(source, matrix)
                    GalleryRepository.saveBitmap(context, filtered)
                }.getOrNull()
            }
            busy = false
            if (uri == null) {
                vm.showMessage("NO SE PUDO GUARDAR LA IMAGEN")
            } else {
                vm.onEditSaved()
                if (share) MediaActions.shareUris(context, listOf(uri), "image/jpeg")
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(Neon.BgDeep),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeonIconButton(
                Icons.Rounded.ArrowBack,
                "Volver",
                tint = palette.accent,
                size = 38.dp,
                onClick = { vm.closeEditor() },
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "EDITOR",
                    style = MaterialTheme.typography.titleLarge,
                    color = Neon.Text,
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                    maxLines = 1,
                )
            }
            NeonIconButton(
                Icons.Rounded.RestartAlt,
                "Restablecer",
                tint = Neon.Dim,
                size = 36.dp,
                onClick = {
                    rotation = 0
                    flipH = false
                    flipV = false
                    aspect = PhotoAspect.ORIGINAL
                    filter = PhotoFilter.ORIGINAL
                    brightness = 0f
                    contrast = 1f
                    saturation = 1f
                },
            )
            Spacer(Modifier.width(6.dp))
            NeonIconButton(
                Icons.Rounded.Save,
                "Guardar",
                tint = Neon.Lime,
                size = 38.dp,
                onClick = { export(false) },
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = transformed
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Vista previa",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .border(
                            1.dp,
                            palette.accent.copy(alpha = 0.30f),
                            RoundedCornerShape(12.dp),
                        )
                        .padding(2.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                )
            } else {
                CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(34.dp),
                )
            }
            if (busy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "EXPORTANDO",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Neon.Surface.copy(alpha = 0.96f))
                .navigationBarsPadding()
                .padding(top = 10.dp, bottom = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                EditorTool.entries.forEach { entry ->
                    CyberChip(
                        text = entry.label,
                        selected = tool == entry,
                        accent = palette.accent,
                        onClick = { tool = entry },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
            ) {
                when (tool) {
                    EditorTool.FILTERS -> LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(PhotoFilter.entries) { entry ->
                            val previewFilter = remember(entry, brightness, contrast, saturation, transformed) {
                                ColorFilter.colorMatrix(
                                    buildPhotoMatrix(
                                        entry,
                                        brightness,
                                        contrast,
                                        saturation,
                                    ),
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .width(64.dp)
                                    .clickable { filter = entry },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .border(
                                            if (filter == entry) 2.dp else 1.dp,
                                            if (filter == entry) palette.accent
                                            else Neon.Dim2.copy(alpha = 0.4f),
                                            RoundedCornerShape(9.dp),
                                        ),
                                ) {
                                    val preview = transformed
                                    if (preview != null) {
                                        Image(
                                            bitmap = preview.asImageBitmap(),
                                            contentDescription = entry.label,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                            colorFilter = previewFilter,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (filter == entry) palette.accent else Neon.Dim,
                                    fontSize = 8.sp,
                                )
                            }
                        }
                    }

                    EditorTool.ADJUST -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        EditorSlider(
                            label = "BRILLO",
                            value = brightness,
                            range = -60f..60f,
                            display = brightness.toInt().toString(),
                            onChange = { brightness = it },
                        )
                        EditorSlider(
                            label = "CONTRASTE",
                            value = contrast,
                            range = 0.5f..1.8f,
                            display = String.format("%.2f", contrast),
                            onChange = { contrast = it },
                        )
                        EditorSlider(
                            label = "SATURACIÓN",
                            value = saturation,
                            range = 0f..2f,
                            display = String.format("%.2f", saturation),
                            onChange = { saturation = it },
                        )
                    }

                    EditorTool.CROP -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PhotoAspect.entries.forEach { entry ->
                            CyberChip(
                                text = entry.label,
                                selected = aspect == entry,
                                accent = Neon.Lime,
                                onClick = { aspect = entry },
                            )
                        }
                    }

                    EditorTool.TRANSFORM -> Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NeonButton(
                            text = "-90°",
                            icon = Icons.Rounded.RotateLeft,
                            accent = palette.accent,
                            onClick = { rotation = (rotation - 90 + 360) % 360 },
                        )
                        NeonButton(
                            text = "+90°",
                            icon = Icons.Rounded.RotateRight,
                            accent = palette.accent,
                            onClick = { rotation = (rotation + 90) % 360 },
                        )
                        NeonButton(
                            text = "VOLTEAR H",
                            icon = Icons.Rounded.Flip,
                            accent = palette.accent2,
                            onClick = { flipH = !flipH },
                        )
                        NeonButton(
                            text = "VOLTEAR V",
                            icon = Icons.Rounded.Flip,
                            accent = palette.accent2,
                            onClick = { flipV = !flipV },
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NeonButton(
                    text = "GUARDAR COPIA",
                    icon = Icons.Rounded.Save,
                    modifier = Modifier.weight(1f),
                    accent = Neon.Lime,
                    enabled = transformed != null && !busy,
                    onClick = { export(false) },
                )
                NeonButton(
                    text = "COMPARTIR",
                    icon = Icons.Rounded.Share,
                    modifier = Modifier.weight(1f),
                    accent = palette.accent2,
                    enabled = transformed != null && !busy,
                    onClick = { export(true) },
                )
            }
        }
    }
}

@Composable
private fun EditorSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    onChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim,
            modifier = Modifier.width(76.dp),
        )
        CyberSlider(
            value = value,
            onValueChange = onChange,
            modifier = Modifier.weight(1f),
            valueRange = range,
        )
        Text(
            text = display,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Text,
            modifier = Modifier
                .width(42.dp)
                .padding(start = 6.dp),
        )
    }
}
