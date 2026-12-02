package com.crossdrivemissions.crossdrive.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Sets [WindowManager.LayoutParams.FLAG_SECURE] while composed so sensitive screens
 * (sign-in, password entry) do not appear in screenshots or the recent-apps switcher.
 */
@Composable
fun SecureScreenEffect(enabled: Boolean = true) {
    if (!enabled) return
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        val hadFlag =
            window?.let {
                (it.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE) != 0
            } ?: false
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadFlag) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
