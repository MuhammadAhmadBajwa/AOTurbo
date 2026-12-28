package com.aoturbo.app.core.device

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Opens AOTurbo from a notification. It asks Android for the app's own start screen, so that
 * `core` and `data` don't have to know any class in `ui`.
 */
object AppLauncher {

    /** An explicit intent to AOTurbo itself, which also closes settings pages that were opened on top of it. */
    fun openIntent(context: Context): Intent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        return checkNotNull(launch) { "AOTurbo has no start screen" }.apply {
            setPackage(context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    fun openPendingIntent(context: Context, requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        openIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}
