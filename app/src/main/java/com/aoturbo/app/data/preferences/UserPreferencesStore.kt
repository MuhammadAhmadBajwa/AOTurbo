package com.aoturbo.app.data.preferences

import android.content.Context
import com.aoturbo.app.domain.model.CompileMode

class UserPreferencesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getFavorites(): Set<String> =
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()

    fun toggleFavorite(packageName: String): Set<String> {
        val next = getFavorites().toMutableSet()
        if (!next.add(packageName)) {
            next.remove(packageName)
        }
        prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
        return next
    }

    fun getCustomProtectedApps(): Set<String> =
        prefs.getStringSet(KEY_CUSTOM_PROTECTED, emptySet())?.toSet().orEmpty()

    fun getCompileMode(): CompileMode {
        val saved = prefs.getString(KEY_COMPILE_MODE, CompileMode.SPEED.name)
        return CompileMode.entries.firstOrNull { it.name == saved } ?: CompileMode.SPEED
    }

    fun setCompileMode(mode: CompileMode) {
        prefs.edit().putString(KEY_COMPILE_MODE, mode.name).apply()
    }

    fun getIncludeSecondaryDex(): Boolean = prefs.getBoolean(KEY_SECONDARY_DEX, true)

    fun setIncludeSecondaryDex(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SECONDARY_DEX, enabled).apply()
    }

    fun getProtectSensitiveApps(): Boolean = prefs.getBoolean(KEY_PROTECT_SENSITIVE, true)

    fun setProtectSensitiveApps(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PROTECT_SENSITIVE, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "aoturbo_user_prefs"
        private const val KEY_FAVORITES = "favorite_packages"
        private const val KEY_CUSTOM_PROTECTED = "custom_protected_packages"
        private const val KEY_COMPILE_MODE = "compile_mode"
        private const val KEY_SECONDARY_DEX = "include_secondary_dex"
        private const val KEY_PROTECT_SENSITIVE = "protect_sensitive_apps"
    }
}
