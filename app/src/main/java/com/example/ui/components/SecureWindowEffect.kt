package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

private tailrec fun Context?.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Applies WindowManager.LayoutParams.FLAG_SECURE to both the current Dialog window (if inside a Compose Dialog)
 * and optionally notifies a host surface tracker so the underlying Activity window is also protected.
 */
@Composable
fun SecureSurfaceEffect(
    enabled: Boolean = true,
    onSensitiveSurfaceChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current

    DisposableEffect(enabled, view, context) {
        if (!enabled) {
            onDispose { }
        } else {
            onSensitiveSurfaceChange(true)
            val dialogWindow = (view.parent as? DialogWindowProvider)?.window
            val activityWindow = context.findHostActivity()?.window
            dialogWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            activityWindow?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            onDispose {
                dialogWindow?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                onSensitiveSurfaceChange(false)
            }
        }
    }
}
