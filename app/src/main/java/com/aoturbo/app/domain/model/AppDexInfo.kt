package com.aoturbo.app.domain.model

data class AppDexInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val lastUpdateTimeMs: Long,
    val uid: Int = -1,
    val isUserApp: Boolean,
    /** Looks like a banking, wallet, password or security app. */
    val isProtected: Boolean,
    /** Protected by the person in the app's own page. Stays locked when the shield is off. */
    val isUserProtected: Boolean = false,
    val isFavorite: Boolean,
    val status: CompileStatus,
    val rawStatus: String,
    val abi: String,
    val reason: String,
    val splitCount: Int,
    val standbyBucket: StandbyBucket = StandbyBucket.UNKNOWN
)
