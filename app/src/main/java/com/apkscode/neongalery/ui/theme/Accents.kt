package com.apkscode.neongalery.ui.theme

import androidx.compose.ui.graphics.Color

data class AccentPair(
    val name: String,
    val primary: Color,
    val secondary: Color,
)

val AccentPalettes = listOf(
    AccentPair("CYAN / MAGENTA", Neon.Cyan, Neon.Magenta),
    AccentPair("LIME / CIAN", Neon.Lime, Neon.Cyan),
    AccentPair("MAGENTA / VIOLETA", Neon.Magenta, Neon.Purple),
    AccentPair("NARANJA / ROSA", Neon.Orange, Neon.Magenta),
    AccentPair("AMARILLO / LIMA", Neon.Yellow, Neon.Lime),
    AccentPair("VIOLETA / CIAN", Neon.Purple, Neon.Cyan),
)
