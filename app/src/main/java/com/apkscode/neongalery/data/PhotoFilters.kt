package com.apkscode.neongalery.data

import androidx.compose.ui.graphics.ColorMatrix

enum class PhotoFilter(val label: String) {
    ORIGINAL("ORIGINAL"),
    NEON("NEÓN"),
    MAGENTA("MAGENTA"),
    ACID("ÁCIDO"),
    NOIR("NOIR"),
    INVERT("INVERTIR"),
    VHS("VHS"),
    SOLAR("SOLAR"),
    WARM("CÁLIDO"),
    COOL("FRÍO"),
}

fun buildPhotoMatrix(
    filter: PhotoFilter,
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
): ColorMatrix {
    var matrix = when (filter) {
        PhotoFilter.ORIGINAL -> identity()
        PhotoFilter.NEON -> combine(
            scale(1.04f, 0.99f, 1.14f),
            combine(contrastMatrix(1.12f), saturationMatrix(1.45f)),
        )
        PhotoFilter.MAGENTA -> combine(
            scale(1.20f, 0.86f, 1.18f),
            combine(contrastMatrix(1.06f), saturationMatrix(1.22f)),
        )
        PhotoFilter.ACID -> combine(
            scale(0.86f, 1.22f, 0.84f),
            combine(contrastMatrix(1.08f), saturationMatrix(1.28f)),
        )
        PhotoFilter.NOIR -> combine(
            contrastMatrix(1.28f),
            saturationMatrix(0f),
        )
        PhotoFilter.INVERT -> floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f,
        )
        PhotoFilter.VHS -> combine(
            scale(1.10f, 1.01f, 1.05f),
            combine(contrastMatrix(1.10f), saturationMatrix(0.82f)),
        )
        PhotoFilter.SOLAR -> combine(
            scale(1.14f, 1.04f, 0.80f),
            combine(contrastMatrix(1.06f), saturationMatrix(1.38f)),
        )
        PhotoFilter.WARM -> scale(1.16f, 1.03f, 0.86f)
        PhotoFilter.COOL -> scale(0.86f, 1.00f, 1.18f)
    }
    matrix = combine(saturationMatrix(saturation.coerceIn(0f, 2.5f)), matrix)
    matrix = combine(contrastMatrix(contrast.coerceIn(0.4f, 2.2f)), matrix)
    matrix = combine(brightnessMatrix(brightness.coerceIn(-120f, 120f)), matrix)
    return ColorMatrix(matrix)
}

private fun identity(): FloatArray = floatArrayOf(
    1f, 0f, 0f, 0f, 0f,
    0f, 1f, 0f, 0f, 0f,
    0f, 0f, 1f, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

private fun scale(r: Float, g: Float, b: Float): FloatArray = floatArrayOf(
    r, 0f, 0f, 0f, 0f,
    0f, g, 0f, 0f, 0f,
    0f, 0f, b, 0f, 0f,
    0f, 0f, 0f, 1f, 0f,
)

private fun saturationMatrix(saturation: Float): FloatArray {
    val s = saturation
    val inv = 1f - s
    val lr = 0.213f * inv
    val lg = 0.715f * inv
    val lb = 0.072f * inv
    return floatArrayOf(
        lr + s, lg, lb, 0f, 0f,
        lr, lg + s, lb, 0f, 0f,
        lr, lg, lb + s, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )
}

private fun contrastMatrix(contrast: Float): FloatArray {
    val c = contrast
    val t = (1f - c) * 128f
    return floatArrayOf(
        c, 0f, 0f, 0f, t,
        0f, c, 0f, 0f, t,
        0f, 0f, c, 0f, t,
        0f, 0f, 0f, 1f, 0f,
    )
}

private fun brightnessMatrix(brightness: Float): FloatArray = floatArrayOf(
    1f, 0f, 0f, 0f, brightness,
    0f, 1f, 0f, 0f, brightness,
    0f, 0f, 1f, 0f, brightness,
    0f, 0f, 0f, 1f, 0f,
)

private fun combine(outer: FloatArray, inner: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0 until 4) {
        for (col in 0 until 4) {
            var sum = 0f
            for (k in 0 until 4) {
                sum += outer[row * 5 + k] * inner[k * 5 + col]
            }
            out[row * 5 + col] = sum
        }
        var offset = outer[row * 5 + 4]
        for (k in 0 until 4) {
            offset += outer[row * 5 + k] * inner[k * 5 + 4]
        }
        out[row * 5 + 4] = offset
    }
    return out
}
