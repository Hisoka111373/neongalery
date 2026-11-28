package com.apkscode.neongalery.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.Screen
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apkscode.neongalery.ui.components.CyberChip
import com.apkscode.neongalery.ui.components.CyberSlider
import com.apkscode.neongalery.ui.components.GlitchText
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonIconButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.components.SectionLabel
import com.apkscode.neongalery.ui.theme.AccentPalettes
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import com.apkscode.neongalery.ui.theme.customAccent
import com.apkscode.neongalery.util.asBytes
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(vm: GalleryViewModel) {
    val palette = LocalCyber.current
    val all by vm.items.collectAsState()
    val favorites by vm.store.favorites.collectAsState()
    val hidden by vm.store.hiddenBuckets.collectAsState()
    val trash by vm.store.trash.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val accentIndex by vm.store.accentIndex.collectAsState()
    val themeMode by vm.store.themeMode.collectAsState()
    val custom by vm.store.customAccent.collectAsState()
    val hue by vm.store.customHue.collectAsState()
    val glow by vm.store.glow.collectAsState()
    val scanlines by vm.store.scanlines.collectAsState()
    val grid by vm.store.grid.collectAsState()
    val columns by vm.store.columns.collectAsState()
    val slideshowSeconds by vm.store.slideshowSeconds.collectAsState()
    val showMeta by vm.store.showMeta.collectAsState()
    val roundTiles by vm.store.roundTiles.collectAsState()
    val safTrees by vm.store.safTrees.collectAsState()

    var fullAccess by remember {
        mutableStateOf(Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager())
    }
    var legacyWrite by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT == 29 &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val writeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        legacyWrite = granted
        vm.showMessage(if (granted) "PERMISO DE ESCRITURA ACTIVO" else "PERMISO DE ESCRITURA RECHAZADO")
    }
    val treeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { tree ->
        if (tree != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            runCatching {
                context.contentResolver.takePersistableUriPermission(tree, flags)
                vm.store.addSafTree(tree)
                vm.showMessage("CARPETA PERMITIDA PARA BORRAR")
            }.onFailure {
                vm.showMessage("NO SE PUDO GUARDAR EL ACCESO A LA CARPETA")
            }
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                fullAccess = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
                legacyWrite = Build.VERSION.SDK_INT == 29 &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var cacheSize by remember { mutableIntStateOf(GalleryRepository.cacheSizeBytes()) }
    val totalBytes = remember(all) { all.sumOf { it.sizeBytes } }
    val photoCount = remember(all) { all.count { !it.isVideo } }
    val videoCount = remember(all) { all.count { it.isVideo } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    GlitchText(
                        text = "AJUSTES",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Neon.Text,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "NEONGALERY • V0.2",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                    )
                }
                Icon(
                    Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = palette.accent2,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        item {
            SettingsSection(title = "APARIENCIA") {
                Text(
                    text = "MODO DE COLOR",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(9.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AUTO", "NOCHE", "CLARO").forEachIndexed { index, label ->
                        CyberChip(
                            text = label,
                            selected = themeMode == index,
                            onClick = { vm.store.setThemeMode(index) },
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "PALETA DE ACENTO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(9.dp))
                AccentPalettes.chunked(6).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { accent ->
                            val index = AccentPalettes.indexOf(accent)
                            val selected = index == accentIndex && !custom
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(accent.primary, accent.secondary),
                                        ),
                                    )
                                    .border(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) Neon.Text else Neon.Text.copy(alpha = 0.25f),
                                        CircleShape,
                                    )
                                    .clickable { vm.store.setAccent(index) },
                            )
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                }
                CyberChip(
                    text = "COLOR PERSONALIZADO",
                    selected = custom,
                    accent = customAccent(hue).primary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.store.setCustomAccent(!custom) },
                )
                if (custom) {
                    Spacer(Modifier.height(8.dp))
                    SettingSlider(
                        label = "MATIZ DEL ACENTO",
                        value = hue.toFloat(),
                        range = 0f..360f,
                        display = "$hue°",
                        steps = 35,
                        onChange = { vm.store.setCustomHue(it.roundToInt()) },
                    )
                }
                Spacer(Modifier.height(10.dp))
                SettingSlider(
                    label = "INTENSIDAD NEÓN",
                    value = glow.toFloat(),
                    range = 30f..100f,
                    display = "$glow%",
                    steps = 6,
                    onChange = { vm.store.setGlow(it.roundToInt()) },
                )
                Spacer(Modifier.height(8.dp))
                SettingToggle(
                    title = "SCANLINES",
                    subtitle = "Líneas CRT sobre el fondo",
                    checked = scanlines,
                    accent = palette.accent,
                    onChange = { vm.store.setScanlines(it) },
                )
                SettingToggle(
                    title = "CUADRÍCULA NEÓN",
                    subtitle = "Rejilla de fondo estilo cyberpunk",
                    checked = grid,
                    accent = palette.accent2,
                    onChange = { vm.store.setGrid(it) },
                )
                SettingToggle(
                    title = "METADATOS EN MINIATURAS",
                    subtitle = "Tamaño, fecha, resolución y extensión",
                    checked = showMeta,
                    accent = Neon.Lime,
                    onChange = { vm.store.setShowMeta(it) },
                )
                SettingToggle(
                    title = "BALDOSAS REDONDAS",
                    subtitle = "Forma circular en la cuadrícula",
                    checked = roundTiles,
                    accent = Neon.Yellow,
                    onChange = { vm.store.setRoundTiles(it) },
                )
                Spacer(Modifier.height(10.dp))
                SettingSlider(
                    label = "COLUMNAS EN LA GALERÍA",
                    value = columns.toFloat(),
                    range = 2f..6f,
                    display = "$columns",
                    steps = 3,
                    onChange = { vm.store.setColumns(it.roundToInt()) },
                )
                SettingSlider(
                    label = "INTERVALO DE PRESENTACIÓN",
                    value = slideshowSeconds.toFloat(),
                    range = 2f..30f,
                    display = "${slideshowSeconds}s",
                    steps = 27,
                    onChange = { vm.store.setSlideshowSeconds(it.roundToInt()) },
                )
            }
        }

        item {
            SettingsSection(title = "BORRADO") {
                Text(
                    text = "Android 11+ usa el diálogo del sistema. En Android 10 activa la escritura o elige las carpetas donde están tus fotos para poder borrar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(10.dp))
                if (Build.VERSION.SDK_INT == 29) {
                    Text(
                        text = if (legacyWrite) "ESCRITURA ANDROID 10: ACTIVA" else "ESCRITURA ANDROID 10: NO ACTIVA",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (legacyWrite) Neon.Lime else Neon.Yellow,
                    )
                    if (!legacyWrite) {
                        Spacer(Modifier.height(10.dp))
                        NeonButton(
                            text = "PEDIR PERMISO DE ESCRITURA",
                            icon = Icons.Rounded.Delete,
                            modifier = Modifier.fillMaxWidth(),
                            accent = palette.accent,
                            onClick = { writeLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "CARPETAS PERMITIDAS: ${safTrees.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (safTrees.isEmpty()) Neon.Yellow else Neon.Lime,
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "ELEGIR CARPETAS PARA BORRAR",
                        icon = Icons.Rounded.Folder,
                        modifier = Modifier.fillMaxWidth(),
                        accent = palette.accent2,
                        onClick = { treeLauncher.launch(null) },
                    )
                    safTrees.forEach { value ->
                        val treeUri = Uri.parse(value)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = safTreeLabel(value),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Neon.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            NeonIconButton(
                                Icons.Rounded.Delete,
                                "Quitar carpeta",
                                tint = Neon.Danger,
                                size = 32.dp,
                                onClick = {
                                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                                    runCatching {
                                        context.contentResolver.releasePersistableUriPermission(treeUri, flags)
                                    }
                                    vm.store.removeSafTree(treeUri)
                                    vm.showMessage("CARPETA QUITADA")
                                },
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (fullAccess) "ACCESO TOTAL: ACTIVO" else "ACCESO TOTAL: NO ACTIVO",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (fullAccess) Neon.Lime else Neon.Yellow,
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "DAR ACCESO A ARCHIVOS",
                        icon = Icons.Rounded.Delete,
                        modifier = Modifier.fillMaxWidth(),
                        accent = palette.accent,
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                                        Uri.fromParts("package", context.packageName, null),
                                    ),
                                )
                            }.onFailure { vm.showMessage("ESTE MÓVIL NO OFRECE ESTA OPCIÓN") }
                        },
                    )
                }
            }
        }

        item {
            SettingsSection(title = "CARPETAS OCULTAS") {
                if (hidden.isEmpty()) {
                    Text(
                        text = "No hay carpetas ocultas. Mantén presionada una carpeta para ocultarla.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Neon.Dim,
                    )
                } else {
                    hidden.forEach { key ->
                        val name = all.firstOrNull {
                            it.bucketId == key || it.bucketName == key
                        }?.bucketName ?: key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Neon.Text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            NeonIconButton(
                                Icons.Rounded.Visibility,
                                "Mostrar carpeta",
                                tint = Neon.Lime,
                                size = 32.dp,
                                onClick = {
                                    vm.store.unhideBuckets(listOf(key))
                                    vm.showMessage("CARPETA VISIBLE DE NUEVO")
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    NeonButton(
                        text = "MOSTRAR TODAS",
                        icon = Icons.Rounded.Visibility,
                        accent = Neon.Lime,
                        onClick = {
                            vm.store.unhideAll()
                            vm.showMessage("TODAS LAS CARPETAS VISIBLES")
                        },
                    )
                }
            }
        }

        item {
            SettingsSection(title = "ALMACENAMIENTO") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatCard("FOTOS", "$photoCount", palette.accent, Modifier.weight(1f))
                    StatCard("VIDEOS", "$videoCount", palette.accent2, Modifier.weight(1f))
                    StatCard("TAMAÑO", totalBytes.asBytes(), Neon.Lime, Modifier.weight(1f))
                    StatCard("FAVS", "${favorites.size}", Neon.Yellow, Modifier.weight(1f))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "MINIATURAS EN MEMORIA: ${cacheSize.toLong().asBytes()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeonButton(
                        text = "ACTUALIZAR",
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.weight(1f),
                        accent = palette.accent,
                        onClick = {
                            vm.refresh()
                            vm.showMessage("BIBLIOTECA ACTUALIZADA")
                        },
                    )
                    NeonButton(
                        text = "LIMPIAR CACHÉ",
                        modifier = Modifier.weight(1f),
                        accent = palette.accent2,
                        onClick = {
                            GalleryRepository.clearCache()
                            cacheSize = 0
                            vm.showMessage("CACHÉ DE MINIATURAS LIBERADA")
                        },
                    )
                }
                Spacer(Modifier.height(8.dp))
                NeonButton(
                    text = "PAPELERA (${trash.size})",
                    icon = Icons.Rounded.Delete,
                    modifier = Modifier.fillMaxWidth(),
                    accent = Neon.Yellow,
                    onClick = { vm.goRoot(Screen.Trash) },
                )
            }
        }

        item {
            SettingsSection(title = "ACERCA DE") {
                Text(
                    text = "NEONGALERY",
                    style = MaterialTheme.typography.titleLarge,
                    color = Neon.Text,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Galería local con actitud cyberpunk. Fotos, videos, carpetas, favoritos y editor. Sin cuentas, sin nube, sin telemetría.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "HECHO POR APKSCODE • 100% LOCAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
            }
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column {
        SectionLabel(title)
        Spacer(Modifier.height(7.dp))
        NeonPanel(
            modifier = Modifier.fillMaxWidth(),
            corner = 14.dp,
        ) {
            Column(Modifier.padding(14.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = Neon.Text,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim2,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Neon.Bg,
                checkedTrackColor = accent,
                checkedBorderColor = accent,
                uncheckedThumbColor = Neon.Dim,
                uncheckedTrackColor = Neon.Surface3,
                uncheckedBorderColor = Neon.Dim2,
            ),
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    display: String,
    steps: Int,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Neon.Dim,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = display,
                style = MaterialTheme.typography.labelLarge,
                color = LocalCyber.current.accent,
            )
        }
        CyberSlider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun safTreeLabel(value: String): String = runCatching {
    val uri = Uri.parse(value)
    val id = DocumentsContract.getTreeDocumentId(uri).orEmpty()
    if (":" in id) Uri.decode(id.substringAfter(':')) else id
}.getOrDefault(value)

@Composable
private fun StatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Neon.Surface2.copy(alpha = 0.8f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Neon.Dim2,
        )
    }
}
