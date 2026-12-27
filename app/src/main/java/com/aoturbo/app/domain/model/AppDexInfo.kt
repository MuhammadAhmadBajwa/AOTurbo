package com.aoturbo.app.domain.model

data class AppDexInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val lastUpdateTimeMs: Long,
    val uid: Int = -1,
    val isUserApp: Boolean,
    val isProtected: Boolean,
    val isFavorite: Boolean,
    val status: CompileStatus,
    val rawStatus: String,
    val abi: String,
    val reason: String,
    val splitCount: Int,
    val standbyBucket: StandbyBucket = StandbyBucket.UNKNOWN
)
