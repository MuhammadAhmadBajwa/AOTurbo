package com.aoturbo.app.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.core.security.ProtectedAppPolicy
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.domain.model.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The person's own apps as Android lists them, newest change first. Works without a connection,
 * so Home can show them before Wireless debugging is on. The list is never stored or sent.
 */
class InstalledAppsRepository(
    private val context: Context,
    private val preferences: UserPreferencesStore
) {
    suspend fun readUserApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        val installed = runCatching { packageManager.getInstalledPackages(0) }.getOrDefault(emptyList())
        val protectedApps = preferences.settings.value.protectedApps

        installed.mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            val isUserApp = (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0 &&
                PackageNameValidator.isUserApplicationUid(app.uid)
            if (!isUserApp || isSelfPackage(info.packageName)) return@mapNotNull null
            val label = runCatching { DexOptRepository.sanitizeAppLabel(app.loadLabel(packageManager), info.packageName) }
                .getOrDefault(info.packageName)
            InstalledApp(
                packageName = info.packageName,
                appName = label,
                lastUpdateTimeMs = info.lastUpdateTime,
                isProtected = ProtectedAppPolicy.isProtected(info.packageName, label, protectedApps)
            )
        }.sortedByDescending { it.lastUpdateTimeMs }
    }
}
