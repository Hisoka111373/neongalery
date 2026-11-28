package com.apkscode.neongalery

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.apkscode.neongalery.data.GalleryRepository
import com.apkscode.neongalery.data.GalleryStore
import com.apkscode.neongalery.ui.GalleryViewModel
import com.apkscode.neongalery.ui.LocalDeleteHandler
import com.apkscode.neongalery.ui.NeonGalleryApp
import com.apkscode.neongalery.ui.components.CyberBackdrop
import com.apkscode.neongalery.ui.components.GlitchText
import com.apkscode.neongalery.ui.components.NeonButton
import com.apkscode.neongalery.ui.components.NeonPanel
import com.apkscode.neongalery.ui.theme.AccentPalettes
import com.apkscode.neongalery.ui.theme.customAccent
import com.apkscode.neongalery.ui.theme.CyberPalette
import com.apkscode.neongalery.ui.theme.CyberTheme
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon

class MainActivity : ComponentActivity() {

    private var hasAccess by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(
            if (GalleryStore.preferredDark(this)) {
                R.style.Theme_NeonGallery
            } else {
                R.style.Theme_NeonGallery_Light
            },
        )
        super.onCreate(savedInstanceState)
        hasAccess = hasMediaAccess()
        setContent {
            val vm: GalleryViewModel = viewModel()
            val store = vm.store
            val accentIndex by store.accentIndex.collectAsState()
            val themeMode by store.themeMode.collectAsState()
            val custom by store.customAccent.collectAsState()
            val hue by store.customHue.collectAsState()
            val glow by store.glow.collectAsState()
            val scanlines by store.scanlines.collectAsState()
            val grid by store.grid.collectAsState()
            val showMeta by store.showMeta.collectAsState()
            val roundTiles by store.roundTiles.collectAsState()
            val dark = when (themeMode) {
                1 -> true
                2 -> false
                else -> isSystemInDarkTheme()
            }
            val accent = if (custom) {
                customAccent(hue)
            } else {
                AccentPalettes.getOrElse(accentIndex) { AccentPalettes.first() }
            }

            CyberTheme(
                palette = CyberPalette(
                    accent = accent.primary,
                    accent2 = accent.secondary,
                    dark = dark,
                    glow = glow / 100f,
                    scanlines = scanlines,
                    grid = grid,
                    showMeta = showMeta,
                    roundTiles = roundTiles,
                ),
            ) {
                GalleryRoot(
                    vm = vm,
                    hasAccess = hasAccess,
                    scanlines = scanlines,
                    grid = grid,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess = hasMediaAccess()
    }

    private fun hasMediaAccess(): Boolean {
        if (Build.VERSION.SDK_INT >= 33) {
            val images = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_IMAGES,
            ) == PackageManager.PERMISSION_GRANTED
            val videos = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VIDEO,
            ) == PackageManager.PERMISSION_GRANTED
            val partial = Build.VERSION.SDK_INT >= 34 && ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            ) == PackageManager.PERMISSION_GRANTED
            return images || videos || partial
        }
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_EXTERNAL_STORAGE,
        ) == PackageManager.PERMISSION_GRANTED
    }
}

private fun mediaPermissions(): Array<String> {
    return if (Build.VERSION.SDK_INT >= 33) {
        val list = mutableListOf(
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        )
        if (Build.VERSION.SDK_INT >= 34) {
            list += Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
        }
        list.toTypedArray()
    } else {
        val list = mutableListOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        if (Build.VERSION.SDK_INT <= 29) {
            list += Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
        list.toTypedArray()
    }
}

@Composable
private fun GalleryRoot(
    vm: GalleryViewModel,
    hasAccess: Boolean,
    scanlines: Boolean,
    grid: Boolean,
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }
    var pendingDelete by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val deleteQueue = remember { mutableStateListOf<List<Uri>>() }
    var launchNextDelete: () -> Unit = {}
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val uris = pendingDelete
        pendingDelete = emptyList()
        if (result.resultCode == Activity.RESULT_OK) {
            vm.onDeleteApproved(uris)
        } else {
            vm.onDeleteRejected()
        }
        launchNextDelete()
    }

    launchNextDelete = {
        var awaiting = false
        while (!awaiting && deleteQueue.isNotEmpty()) {
            val next = deleteQueue.removeAt(0)
            val sender = GalleryRepository.createDeleteRequest(context, next)
            if (sender != null) {
                pendingDelete = next
                deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                awaiting = true
            } else {
                vm.deleteDirect(next)
            }
        }
    }

    val requestDelete: (List<Uri>) -> Unit = { uris ->
        if (uris.isNotEmpty()) {
            val fullAccess = Build.VERSION.SDK_INT >= 30 && Environment.isExternalStorageManager()
            val legacyWrite = Build.VERSION.SDK_INT == 29 &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                ) == PackageManager.PERMISSION_GRANTED
            if (fullAccess || legacyWrite || Build.VERSION.SDK_INT < 29) {
                vm.deleteDirect(uris)
            } else {
                deleteQueue.clear()
                deleteQueue.addAll(uris.chunked(500))
                launchNextDelete()
            }
        }
    }

    LaunchedEffect(hasAccess) {
        if (hasAccess) vm.refresh()
    }
    LaunchedEffect(Unit) {
        if (!hasAccess) permissionLauncher.launch(mediaPermissions())
    }

    CompositionLocalProvider(LocalDeleteHandler provides requestDelete) {
        Box(Modifier.fillMaxSize()) {
            CyberBackdrop(
                showGrid = grid,
                showScanlines = scanlines,
            )
            if (hasAccess) {
                NeonGalleryApp(vm)
            } else {
                PermissionGate(
                    onRequest = { permissionLauncher.launch(mediaPermissions()) },
                    onSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    },
                )
            }
        }
    }
}

@Composable
private fun PermissionGate(onRequest: () -> Unit, onSettings: () -> Unit) {
    val palette = LocalCyber.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        NeonPanel(Modifier.padding(4.dp)) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                GlitchText(
                    text = "NEONGALERY",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Neon.Text,
                )
                Spacer(Modifier.height(22.dp))
                Box(
                    modifier = Modifier
                        .size(80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(54.dp),
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "NECESITO ACCESO A TUS FOTOS Y VIDEOS",
                    style = MaterialTheme.typography.titleMedium,
                    color = Neon.Text,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Todo se queda en tu dispositivo. Nada se sube a ningún servidor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Neon.Dim,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(24.dp))
                NeonButton(
                    text = "PERMITIR ACCESO",
                    icon = Icons.Rounded.Lock,
                    accent = palette.accent,
                    onClick = onRequest,
                )
                Spacer(Modifier.height(10.dp))
                NeonButton(
                    text = "ABRIR AJUSTES",
                    accent = palette.accent2,
                    onClick = onSettings,
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "ANDROID 13+ USA PERMISOS SEPARADOS PARA FOTOS Y VIDEO",
                    style = MaterialTheme.typography.labelSmall,
                    color = Neon.Dim2,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
