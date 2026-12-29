package com.aoturbo.app.core.device

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.quicksettings.TileService
import com.aoturbo.app.domain.setup.PhoneMaker

/**
 * Opens the page in Android's settings that a step is about, and asks Android to mark the right line.
 *
 * The pages open in AOTurbo's own task, without `FLAG_ACTIVITY_NEW_TASK`. That is what lets the app
 * come back by itself when a step is done. Marking a line uses two extras that Android's settings read
 * but do not document. A phone that doesn't know them opens the same page without a mark.
 */
object SettingsLinks {

    /** The page with the build number. Some makers keep the line one page deeper. */
    fun openAboutPhone(activity: Activity) = activity.openFirst(
        Intent(Settings.ACTION_DEVICE_INFO_SETTINGS).marking(KEY_BUILD_NUMBER),
        Intent(Settings.ACTION_SETTINGS)
    )

    fun openDeveloperOptions(activity: Activity) = activity.openFirst(
        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).marking(KEY_WIRELESS_DEBUGGING),
        Intent(Settings.ACTION_SETTINGS)
    )

    /** The page of Wireless debugging itself, where the pairing code is. */
    fun openWirelessDebugging(activity: Activity, maker: PhoneMaker) {
        // On Xiaomi phones this link closes the settings with an error, so they start one page earlier.
        val directLink = Intent(TileService.ACTION_QS_TILE_PREFERENCES)
            .setPackage(SETTINGS_PACKAGE)
            .putExtra(Intent.EXTRA_COMPONENT_NAME, ComponentName(SETTINGS_PACKAGE, WIRELESS_DEBUGGING_TILE))
            .takeIf { maker != PhoneMaker.XIAOMI }
        activity.openFirst(
            directLink,
            Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).marking(KEY_WIRELESS_DEBUGGING),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    /** The list of networks, shown on top of AOTurbo. */
    fun openWifi(activity: Activity) = activity.openFirst(
        Intent(Settings.Panel.ACTION_WIFI),
        Intent(Settings.ACTION_WIFI_SETTINGS)
    )

    fun openNotificationSettings(activity: Activity) = activity.openFirst(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, activity.packageName),
        Intent(Settings.ACTION_SETTINGS)
    )

    private fun Intent.marking(preferenceKey: String): Intent = apply {
        putExtra(EXTRA_PREFERENCE_KEY, preferenceKey)
        // Android 11 reads only the bundle, later versions read the extra above.
        putExtra(EXTRA_FRAGMENT_ARGUMENTS, Bundle().apply { putString(EXTRA_PREFERENCE_KEY, preferenceKey) })
    }

    private fun Context.openFirst(vararg candidates: Intent?) {
        for (intent in candidates.filterNotNull()) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try the next page.
            } catch (_: SecurityException) {
                // The maker locked this page. Try the next one.
            }
        }
    }

    private const val SETTINGS_PACKAGE = "com.android.settings"
    private const val WIRELESS_DEBUGGING_TILE =
        "com.android.settings.development.qstile.DevelopmentTiles\$WirelessDebugging"
    private const val EXTRA_PREFERENCE_KEY = ":settings:fragment_args_key"
    private const val EXTRA_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args"
    private const val KEY_BUILD_NUMBER = "build_number"
    private const val KEY_WIRELESS_DEBUGGING = "toggle_adb_wireless"
}
