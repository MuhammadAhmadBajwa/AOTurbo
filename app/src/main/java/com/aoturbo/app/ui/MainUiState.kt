package com.aoturbo.app.ui

import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppPowerInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StorageHealthInfo

enum class ConnectionState {
    DISCONNECTED,
    PAIRING,
    CONNECTING,
    CONNECTED
}

enum class HomeSection(val label: String) {
    APPS("Apps"),
    MAINTENANCE("Maintenance")
}

enum class FilterTab(val label: String) {
    UNCOMPILED("Needs boost"),
    OPTIMIZED("Optimized"),
    FAVORITES("Pinned"),
    ALL_USER("All apps"),
    SYSTEM("System")
}

data class MainUiState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val selectedSection: HomeSection = HomeSection.APPS,
    val statusBanner: String = "",
    val isScanning: Boolean = false,
    val isCompiling: Boolean = false,
    val isThermalPaused: Boolean = false,
    val compileCurrentApp: String = "",
    val compileIndex: Int = 0,
    val compileTotal: Int = 0,
    val batteryTempC: Float = 0f,
    val selectedTab: FilterTab = FilterTab.UNCOMPILED,
    val searchQuery: String = "",
    val compileMode: CompileMode = CompileMode.SPEED,
    val includeSecondaryDex: Boolean = true,
    val protectSensitiveApps: Boolean = true,
    val apps: List<AppDexInfo> = emptyList(),
    val storageHealth: StorageHealthInfo? = null,
    val isMaintenanceBusy: Boolean = false,
    val maintenanceMessage: String = "",
    val selectedAppPower: AppPowerInfo? = null,
    val isPowerLoading: Boolean = false,
    val logs: List<String> = emptyList()
) {
    val filteredApps: List<AppDexInfo>
        get() {
            val base = when (selectedTab) {
                FilterTab.UNCOMPILED -> apps.filter {
                    it.isUserApp &&
                        PackageNameValidator.isUserApplicationUid(it.uid) &&
                        it.status == CompileStatus.VERIFY &&
                        (!protectSensitiveApps || !it.isProtected)
                }
                FilterTab.OPTIMIZED -> apps.filter {
                    it.isUserApp && it.status == CompileStatus.SPEED
                }
                FilterTab.FAVORITES -> apps.filter { it.isFavorite }
                FilterTab.ALL_USER -> apps.filter { it.isUserApp }
                FilterTab.SYSTEM -> apps.filter { !it.isUserApp }
            }
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return base
            return base.filter {
                it.appName.lowercase().contains(q) || it.packageName.lowercase().contains(q)
            }
        }

    val userAppsCount: Int get() = apps.count { it.isUserApp }
    val uncompiledUserCount: Int
        get() = apps.count {
            it.isUserApp &&
                PackageNameValidator.isUserApplicationUid(it.uid) &&
                it.status == CompileStatus.VERIFY &&
                (!protectSensitiveApps || !it.isProtected)
        }
    val profileUserCount: Int get() = apps.count { it.isUserApp && it.status == CompileStatus.SPEED_PROFILE }
    val speedUserCount: Int get() = apps.count { it.isUserApp && it.status == CompileStatus.SPEED }
    val protectedCount: Int get() = apps.count { it.isUserApp && it.isProtected }
    val favoritesCount: Int get() = apps.count { it.isFavorite }
    val favoritesNeedingBoostCount: Int
        get() {
            val desired = if (compileMode == CompileMode.SPEED) CompileStatus.SPEED else CompileStatus.SPEED_PROFILE
            return apps.count {
                it.isFavorite && it.status != desired && (!protectSensitiveApps || !it.isProtected)
            }
        }
    val awakeSleepCandidates: List<AppDexInfo>
        get() = apps.filter {
            it.isUserApp &&
                PackageNameValidator.isUserApplicationUid(it.uid) &&
                !isSelfPackage(it.packageName) &&
                !it.isFavorite &&
                (!protectSensitiveApps || !it.isProtected) &&
                it.standbyBucket.isAwakeBucket
        }
}

fun isSelfPackage(packageName: String): Boolean =
    packageName == "com.aoturbo.app" || packageName == "com.aoturbo.app.debug"
