package com.apkscode.neongalery.ui

import android.net.Uri
import androidx.compose.runtime.staticCompositionLocalOf

val LocalDeleteHandler = staticCompositionLocalOf<(List<Uri>) -> Unit> { { } }
