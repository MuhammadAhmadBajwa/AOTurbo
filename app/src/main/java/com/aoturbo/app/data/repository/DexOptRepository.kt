package com.aoturbo.app.data.repository

import android.content.Context
import android.content.pm.ApplicationInfo
import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.security.ProtectedAppPolicy
import com.aoturbo.app.data.preferences.UserPreferencesStore
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileOutcome
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.parser.DexOptOutputParser
import com.aoturbo.app.domain.parser.MaintenanceOutputParser

class DexOptRepository(
    private val context: Context,
    private val adbClient: AdbClient,
    private val prefsStore: UserPreferencesStore
) {
    suspend fun scanApps(): Result<List<AppDexInfo>> {
        val dumpRes = adbClient.runShell("dumpsys package dexopt")
        if (dumpRes.isFailure) return Result.failure(dumpRes.exceptionOrNull()!!)

        val parsed = DexOptOutputParser.parseAll(dumpRes.getOrThrow())
        val bucketsMap = adbClient.runShell("am get-standby-bucket")
            .getOrNull()
            ?.let { MaintenanceOutputParser.parseAllStandbyBuckets(it) }
            .orEmpty()
        val pm = context.packageManager
        val favorites = prefsStore.getFavorites()
        val customProtected = prefsStore.getCustomProtectedApps()

        val installedMap = try {
            pm.getInstalledPackages(0).associateBy { it.packageName }
        } catch (_: Throwable) {
            emptyMap()
        }

        val enriched = parsed.map { entry ->
            val pkgInfo = installedMap[entry.packageName]
            val appInfo = pkgInfo?.applicationInfo
            val isUser = entry.isDataAppPath ||
                (appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0)

            val label = try {
                appInfo?.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: entry.packageName
            } catch (_: Throwable) {
                entry.packageName
            }

            AppDexInfo(
                packageName = entry.packageName,
                appName = label,
                versionName = pkgInfo?.versionName.orEmpty(),
                lastUpdateTimeMs = pkgInfo?.lastUpdateTime ?: 0L,
                uid = appInfo?.uid ?: -1,
                isUserApp = isUser,
                isProtected = ProtectedAppPolicy.isProtected(
                    packageName = entry.packageName,
                    appName = label,
                    customProtected = customProtected
                ),
                isFavorite = entry.packageName in favorites,
                status = entry.status,
                rawStatus = entry.rawStatus,
                abi = entry.abi,
                reason = entry.reason,
                splitCount = entry.splitCount,
                standbyBucket = bucketsMap[entry.packageName] ?: StandbyBucket.UNKNOWN
            )
        }.sortedWith(
            compareBy<AppDexInfo> { !it.isFavorite }
                .thenBy { it.status.sortOrder }
                .thenByDescending { it.lastUpdateTimeMs }
                .thenBy { it.appName.lowercase() }
        )

        return Result.success(enriched)
    }

    suspend fun compileApp(
        packageName: String,
        mode: CompileMode,
        includeSecondaryDex: Boolean
    ): Result<CompileOutcome> {
        val start = System.currentTimeMillis()
        if (!PACKAGE_NAME_REGEX.matches(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name: $packageName"))
        }

        val primaryRes = adbClient.runShell("cmd package compile -m ${mode.flag} -f $packageName")
        if (primaryRes.isFailure) return Result.failure(primaryRes.exceptionOrNull()!!)
        val primaryOut = primaryRes.getOrThrow().trim()

        var secondaryRan = false
        var secondaryOut = ""
        if (includeSecondaryDex) {
            val secRes = adbClient.runShell(
                "cmd package compile --secondary-dex -m ${mode.flag} -f $packageName"
            )
            secondaryRan = true
            secondaryOut = secRes.getOrNull()?.trim().orEmpty()
        }

        val verifyDump = adbClient.runShell("dumpsys package dexopt").getOrNull()
        val updatedRaw = verifyDump?.let {
            DexOptOutputParser.extractPackageStatus(it, packageName)
        } ?: mode.flag
        val updatedStatus = CompileStatus.fromRaw(updatedRaw)

        val elapsed = System.currentTimeMillis() - start
        val ok = primaryOut.contains("Success", ignoreCase = true) ||
            updatedStatus == CompileStatus.fromRaw(mode.flag)

        val msg = buildString {
            append(primaryOut.ifBlank { "Done" })
            if (secondaryRan && secondaryOut.isNotBlank()) {
                append(" | secondary: ")
                append(secondaryOut.lines().firstOrNull().orEmpty())
            }
        }

        return Result.success(
            CompileOutcome(
                packageName = packageName,
                succeeded = ok,
                newStatus = updatedStatus,
                newRawStatus = updatedRaw,
                secondaryDexRan = secondaryRan,
                durationMs = elapsed,
                message = msg
            )
        )
    }

    companion object {
        private val PACKAGE_NAME_REGEX = Regex("""^[a-zA-Z0-9._-]+$""")
    }
}
