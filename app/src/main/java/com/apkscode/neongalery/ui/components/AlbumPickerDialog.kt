package com.apkscode.neongalery.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.apkscode.neongalery.data.Album
import com.apkscode.neongalery.ui.theme.LocalCyber
import com.apkscode.neongalery.ui.theme.Neon

@Composable
fun AlbumPickerDialog(
    albums: List<Album>,
    count: Int,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
    onCreate: (String) -> Unit,
) {
    val palette = LocalCyber.current
    var name by remember { mutableStateOf("") }
    CyberDialog(title = "AÑADIR A ÁLBUM", onDismiss = onDismiss) {
        Text(
            text = "Elige un álbum o crea uno nuevo con los $count archivos seleccionados.",
            style = MaterialTheme.typography.bodyMedium,
            color = Neon.Dim,
        )
        Spacer(Modifier.height(10.dp))
        albums.forEach { album ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onPick(album.id) }
                    .padding(horizontal = 8.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = album.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = Neon.Text,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${album.keys.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.accent,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        CyberSearchField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Nombre del álbum nuevo",
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            NeonButton(
                text = "CANCELAR",
                modifier = Modifier.weight(1f),
                accent = Neon.Dim,
                onClick = onDismiss,
            )
            NeonButton(
                text = "CREAR ÁLBUM",
                modifier = Modifier.weight(1f),
                accent = palette.accent2,
                onClick = { onCreate(name) },
            )
        }
    }
}
