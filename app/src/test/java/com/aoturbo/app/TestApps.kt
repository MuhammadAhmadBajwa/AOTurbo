package com.aoturbo.app

import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StandbyBucket

/** A made-up app. Tests only name what they are about, the rest is an ordinary app of the person's own. */
fun testApp(
    packageName: String = "com.example.notes",
    appName: String = "Notes",
    status: CompileStatus = CompileStatus.VERIFY,
    uid: Int = 10_123,
    isUserApp: Boolean = true,
    isProtected: Boolean = false,
    isUserProtected: Boolean = false,
    isFavorite: Boolean = false,
    lastUpdateTimeMs: Long = 0L,
    standbyBucket: StandbyBucket = StandbyBucket.WORKING_SET
) = AppDexInfo(
    packageName = packageName,
    appName = appName,
    versionName = "1.0",
    lastUpdateTimeMs = lastUpdateTimeMs,
    uid = uid,
    isUserApp = isUserApp,
    isProtected = isProtected || isUserProtected,
    isUserProtected = isUserProtected,
    isFavorite = isFavorite,
    status = status,
    rawStatus = status.name.lowercase(),
    abi = "arm64",
    reason = "",
    splitCount = 1,
    standbyBucket = standbyBucket
)

/** [count] different apps with the same status. */
fun testApps(count: Int, status: CompileStatus = CompileStatus.VERIFY, prefix: String = "app"): List<AppDexInfo> =
    List(count) { testApp(packageName = "com.example.$prefix$it", appName = "App $prefix $it", status = status, uid = 10_200 + it) }
