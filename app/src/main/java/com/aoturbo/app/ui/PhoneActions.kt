package com.aoturbo.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.os.Build
import android.os.PersistableBundle
import com.aoturbo.app.core.device.SettingsLinks
import com.aoturbo.app.domain.setup.GuideGoal
import com.aoturbo.app.domain.setup.PhoneMaker

/** Everything the screens ask the phone itself to do. Kept out of composables, so that those stay previewable. */
interface PhoneActions {
    fun openSettingsFor(goal: GuideGoal, maker: PhoneMaker)
    fun openDeveloperOptions()
    fun openWifi()
    fun openNotificationSettings()
    fun copy(label: String, text: String)
    fun closeApp()
}

class ActivityPhoneActions(private val activity: Activity) : PhoneActions {

    override fun openSettingsFor(goal: GuideGoal, maker: PhoneMaker) = when (goal) {
        GuideGoal.SHOW_DEVELOPER_OPTIONS -> SettingsLinks.openAboutPhone(activity)
        GuideGoal.PAIR -> SettingsLinks.openWirelessDebugging(activity, maker)
        GuideGoal.TURN_ON_WIRELESS_DEBUGGING, GuideGoal.TURN_ON_AGAIN, GuideGoal.TURN_OFF ->
            SettingsLinks.openDeveloperOptions(activity)
    }

    override fun openDeveloperOptions() = SettingsLinks.openDeveloperOptions(activity)

    override fun openWifi() = SettingsLinks.openWifi(activity)

    override fun openNotificationSettings() = SettingsLinks.openNotificationSettings(activity)

    /** The text can hold names of installed apps, so newer Android versions are asked not to preview it. */
    override fun copy(label: String, text: String) {
        val clip = ClipData.newPlainText(label, text)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        activity.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
    }

    override fun closeApp() = activity.finishAndRemoveTask()
}
