package com.aoturbo.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.aoturbo.app.domain.model.AppSettings
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.LastCheck
import com.aoturbo.app.domain.model.ThemeChoice
import com.aoturbo.app.domain.setup.PhoneMaker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Keeps [AppSettings] on this phone. Backups are switched off for the whole app (see the manifest),
 * so nothing here leaves the phone.
 */
class UserPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())

    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setCompileMode(mode: CompileMode) = save { putString(KEY_COMPILE_MODE, mode.name) }

    fun setIncludeSecondaryDex(enabled: Boolean) = save { putBoolean(KEY_SECONDARY_DEX, enabled) }

    fun setProtectSensitiveApps(enabled: Boolean) = save { putBoolean(KEY_PROTECT_SENSITIVE, enabled) }

    fun setTheme(theme: ThemeChoice) = save { putString(KEY_THEME, theme.name) }

    fun setPhoneMaker(maker: PhoneMaker) = save { putString(KEY_PHONE_MAKER, maker.name) }

    fun setPinned(packageName: String, pinned: Boolean) = save {
        putStringSet(KEY_FAVORITES, settings.value.pinnedApps.with(packageName, pinned))
    }

    fun setProtected(packageName: String, isProtected: Boolean) = save {
        putStringSet(KEY_CUSTOM_PROTECTED, settings.value.protectedApps.with(packageName, isProtected))
    }

    fun setPaired(paired: Boolean) = save { putBoolean(KEY_PAIRED, paired) }

    fun setLastCheck(check: LastCheck) = save {
        putLong(KEY_LAST_CHECK_TIME, check.timeMs)
        putInt(KEY_LAST_CHECK_OPTIMIZED, check.optimizedCount)
    }

    private fun save(change: SharedPreferences.Editor.() -> Unit) {
        prefs.edit(action = change)
        _settings.value = read()
    }

    private fun read() = AppSettings(
        compileMode = enumOr(KEY_COMPILE_MODE, CompileMode.SPEED),
        includeSecondaryDex = prefs.getBoolean(KEY_SECONDARY_DEX, true),
        protectSensitiveApps = prefs.getBoolean(KEY_PROTECT_SENSITIVE, true),
        theme = enumOr(KEY_THEME, ThemeChoice.SAME_AS_PHONE),
        pinnedApps = stringSet(KEY_FAVORITES),
        protectedApps = stringSet(KEY_CUSTOM_PROTECTED),
        phoneMaker = enumOrNull<PhoneMaker>(KEY_PHONE_MAKER),
        isPaired = prefs.getBoolean(KEY_PAIRED, false),
        lastCheck = prefs.getLong(KEY_LAST_CHECK_TIME, 0L).takeIf { it > 0L }?.let { time ->
            LastCheck(timeMs = time, optimizedCount = prefs.getInt(KEY_LAST_CHECK_OPTIMIZED, 0))
        }
    )

    // The returned set must be copied: Android does not allow changing the instance it hands out.
    private fun stringSet(key: String): Set<String> = prefs.getStringSet(key, null)?.toSet().orEmpty()

    private inline fun <reified E : Enum<E>> enumOrNull(key: String): E? {
        val saved = prefs.getString(key, null) ?: return null
        return enumValues<E>().firstOrNull { it.name == saved }
    }

    private inline fun <reified E : Enum<E>> enumOr(key: String, default: E): E = enumOrNull<E>(key) ?: default

    private fun Set<String>.with(item: String, present: Boolean): Set<String> =
        if (present) this + item else this - item

    private companion object {
        const val PREFS_NAME = "aoturbo_user_prefs"
        const val KEY_FAVORITES = "favorite_packages"
        const val KEY_CUSTOM_PROTECTED = "custom_protected_packages"
        const val KEY_COMPILE_MODE = "compile_mode"
        const val KEY_SECONDARY_DEX = "include_secondary_dex"
        const val KEY_PROTECT_SENSITIVE = "protect_sensitive_apps"
        const val KEY_THEME = "theme"
        const val KEY_PHONE_MAKER = "phone_maker"
        const val KEY_PAIRED = "is_paired"
        const val KEY_LAST_CHECK_TIME = "last_check_time"
        const val KEY_LAST_CHECK_OPTIMIZED = "last_check_optimized"
    }
}
