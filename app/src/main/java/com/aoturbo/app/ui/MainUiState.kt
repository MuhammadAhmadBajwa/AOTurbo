package com.aoturbo.app.ui

import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus

enum class ConnectionState {
    DISCONNECTED,
    PAIRING,
    CONNECTING,
    CONNECTED
}

enum class FilterTab(val label: String) {
    UNCOMPILED("Uncompiled"),
    FAVORITES("Favorites"),
    ALL_USER("All User"),
    SYSTEM("System")
}

data class MainUiState(
    val connectionState: ConnectionState = ConnectionState.DISCONNECTED,
    val statusBanner: String = "Disconnected. Enable Wireless Debugging, then Auto-Connect or Pair.",
    val isScanning: Boolean = false,
    val isCompiling: Boolean = false,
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
    val logs: List<String> = emptyList()
) {
    val filteredApps: List<AppDexInfo>
        get() {
            val base = when (selectedTab) {
                FilterTab.UNCOMPILED -> apps.filter {
                    it.isUserApp && it.status == CompileStatus.VERIFY && (!protectSensitiveApps || !it.isProtected)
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
            it.isUserApp && it.status == CompileStatus.VERIFY && (!protectSensitiveApps || !it.isProtected)
        }
    val profileUserCount: Int get() = apps.count { it.isUserApp && it.status == CompileStatus.SPEED_PROFILE }
    val speedUserCount: Int get() = apps.count { it.isUserApp && it.status == CompileStatus.SPEED }
    val protectedCount: Int get() = apps.count { it.isUserApp && it.isProtected }
    val favoritesCount: Int get() = apps.count { it.isFavorite }
}
