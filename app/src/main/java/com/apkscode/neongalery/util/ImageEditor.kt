package com.apkscode.neongalery.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import com.apkscode.neongalery.data.PhotoAspect
import androidx.compose.ui.graphics.ColorMatrix
import kotlin.math.roundToInt

fun transformBitmap(
    source: Bitmap,
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
    aspect: PhotoAspect,
): Bitmap {
    val matrix = Matrix()
    if (rotationDegrees % 360 != 0) matrix.postRotate(rotationDegrees.toFloat())
    if (flipHorizontal) matrix.postScale(-1f, 1f)
    if (flipVertical) matrix.postScale(1f, -1f)

    val transformed = if (rotationDegrees % 360 != 0 || flipHorizontal || flipVertical) {
        Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    } else {
        source
    }

    val target = aspect.ratio ?: return transformed
    val width = transformed.width
    val height = transformed.height
    if (width <= 0 || height <= 0) return transformed
    val current = width.toFloat() / height.toFloat()
    val (cropWidth, cropHeight) = if (current > target) {
        (height * target).roundToInt().coerceAtLeast(1) to height
    } else {
        width to (width / target).roundToInt().coerceAtLeast(1)
    }
    if (cropWidth == width && cropHeight == height) return transformed
    val x = ((width - cropWidth) / 2).coerceAtLeast(0)
    val y = ((height - cropHeight) / 2).coerceAtLeast(0)
    return Bitmap.createBitmap(transformed, x, y, cropWidth, cropHeight)
}

fun applyColorMatrix(source: Bitmap, matrix: ColorMatrix): Bitmap {
    val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(android.graphics.ColorMatrix(matrix.values))
    }
    canvas.drawBitmap(source, 0f, 0f, paint)
    return output
}
