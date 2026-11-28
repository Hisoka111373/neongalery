package com.apkscode.neongalery.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apkscode.neongalery.ui.screens.AlbumScreen
import com.apkscode.neongalery.ui.screens.AlbumsScreen
import com.apkscode.neongalery.ui.screens.DuplicatesScreen
import com.apkscode.neongalery.ui.screens.EditorScreen
import com.apkscode.neongalery.ui.screens.FolderScreen
import com.apkscode.neongalery.ui.screens.FoldersScreen
import com.apkscode.neongalery.ui.screens.GalleryScreen
import com.apkscode.neongalery.ui.screens.SecureScreen
import com.apkscode.neongalery.ui.screens.SettingsScreen
import com.apkscode.neongalery.ui.screens.TrashScreen
import com.apkscode.neongalery.ui.screens.ViewerScreen
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon
import kotlinx.coroutines.delay

@Composable
fun NeonGalleryApp(vm: GalleryViewModel) {
    val screen by vm.screen.collectAsState()
    val selected by vm.selected.collectAsState()
    val canGoBack by vm.canGoBack.collectAsState()
    val message by vm.message.collectAsState()
    val palette = LocalCyber.current
    val root = screen == Screen.Library ||
        screen == Screen.Folders ||
        screen == Screen.Favorites ||
        screen == Screen.Trash ||
        screen == Screen.Albums ||
        screen == Screen.Duplicates ||
        screen == Screen.Secure ||
        screen == Screen.Settings

    BackHandler(enabled = canGoBack || selected.isNotEmpty()) {
        if (screen == Screen.Editor) vm.closeEditor() else vm.back()
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(2800)
            vm.consumeMessage()
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (root) {
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                Box(Modifier.weight(1f)) {
                    when (screen) {
                        Screen.Library -> GalleryScreen(vm)
                        Screen.Folders -> FoldersScreen(vm)
                        Screen.Favorites -> GalleryScreen(vm, favoritesMode = true)
                        Screen.Trash -> TrashScreen(vm)
                        Screen.Albums -> AlbumsScreen(vm)
                        Screen.Duplicates -> DuplicatesScreen(vm)
                        Screen.Secure -> SecureScreen(vm)
                        Screen.Settings -> SettingsScreen(vm)
                        else -> Unit
                    }
                }
                BottomNav(
                    current = screen,
                    accent = palette.accent,
                    accent2 = palette.accent2,
                    onSelect = { target -> vm.goRoot(target) },
                )
            }
        } else {
            when (val current = screen) {
                is Screen.Folder -> Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    FolderScreen(vm, current)
                }
                is Screen.Album -> Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    AlbumScreen(vm, current)
                }
                Screen.Viewer -> ViewerScreen(vm)
                Screen.Editor -> EditorScreen(vm)
                else -> Unit
            }
        }

        message?.let { text ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 22.dp)
                    .padding(bottom = if (root) 92.dp else 92.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Neon.Surface2.copy(alpha = 0.97f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.accent,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomNav(
    current: Screen,
    accent: Color,
    accent2: Color,
    onSelect: (Screen) -> Unit,
) {
    val items = listOf(
        NavItem(Screen.Library, "GALERÍA", Icons.Rounded.PhotoLibrary),
        NavItem(Screen.Folders, "CARPETAS", Icons.Rounded.Folder),
        NavItem(Screen.Favorites, "FAVORITOS", Icons.Rounded.FavoriteBorder),
        NavItem(Screen.Albums, "ÁLBUMES", Icons.Rounded.Album),
        NavItem(Screen.Duplicates, "DUPLES", Icons.Rounded.ContentCopy),
        NavItem(Screen.Secure, "SEGURO", Icons.Rounded.Lock),
        NavItem(Screen.Trash, "PAPELERA", Icons.Rounded.Delete),
        NavItem(Screen.Settings, "AJUSTES", Icons.Rounded.Settings),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(66.dp)
            .background(Neon.Surface.copy(alpha = 0.97f)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val selected = current == item.screen
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable { onSelect(item.screen) },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(if (selected) accent else Color.Transparent),
                )
                Spacer(Modifier.height(9.dp))
                Icon(
                    imageVector = if (selected && item.screen == Screen.Favorites) {
                        Icons.Rounded.Favorite
                    } else {
                        item.icon
                    },
                    contentDescription = item.label,
                    tint = if (selected) accent else Neon.Dim2,
                    modifier = Modifier.size(21.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) accent else Neon.Dim2,
                    fontSize = 8.sp,
                )
                if (selected) {
                    Spacer(Modifier.height(2.dp))
                    Box(
                        Modifier
                            .width(18.dp)
                            .height(1.dp)
                            .background(accent2),
                    )
                }
            }
        }
    }
}

private data class NavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector,
)
