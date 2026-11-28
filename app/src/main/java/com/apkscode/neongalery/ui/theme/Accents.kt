package com.apkscode.neongalery.ui.theme

import androidx.compose.ui.graphics.Color

data class AccentPair(
    val name: String,
    val primary: Color,
    val secondary: Color,
)

val AccentPalettes = listOf(
    AccentPair("CYAN / MAGENTA", DarkNeon.Cyan, DarkNeon.Magenta),
    AccentPair("LIME / CIAN", DarkNeon.Lime, DarkNeon.Cyan),
    AccentPair("MAGENTA / VIOLETA", DarkNeon.Magenta, DarkNeon.Purple),
    AccentPair("NARANJA / ROSA", DarkNeon.Orange, DarkNeon.Magenta),
    AccentPair("AMARILLO / LIMA", DarkNeon.Yellow, DarkNeon.Lime),
    AccentPair("VIOLETA / CIAN", DarkNeon.Purple, DarkNeon.Cyan),
    AccentPair("ROJO / NARANJA", DarkNeon.Danger, DarkNeon.Orange),
    AccentPair("AZUL / PLATA", Color(0xFF3D9BFF), Color(0xFFB9D4E8)),
    AccentPair("VERDE / LIMA", Color(0xFF00C978), DarkNeon.Lime),
    AccentPair("ROSA / CIAN", Color(0xFFFF6FA8), DarkNeon.Cyan),
    AccentPair("ORO / COBRE", Color(0xFFE8B33C), Color(0xFFC86B3C)),
    AccentPair("TURQUESA / ÍNDIGO", Color(0xFF2FE0C0), Color(0xFF536DFF)),
)

fun customAccent(hue: Int): AccentPair {
    val base = hue.coerceIn(0, 360).toFloat()
    return AccentPair(
        "PERSONALIZADO",
        Color.hsv(base, 0.9f, 1f),
        Color.hsv((base + 55f) % 360f, 0.85f, 1f),
    )
}
