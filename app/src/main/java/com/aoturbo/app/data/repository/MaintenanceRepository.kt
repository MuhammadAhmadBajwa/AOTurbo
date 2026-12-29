package com.aoturbo.app.data.repository

import com.aoturbo.app.core.adb.AdbClient
import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppPowerInfo
import com.aoturbo.app.domain.model.CacheTrimResult
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.model.StorageHealthInfo
import com.aoturbo.app.domain.parser.MaintenanceOutputParser
import com.aoturbo.app.domain.parser.ShellRefusalParser
import java.io.IOException
import kotlin.math.roundToInt

/** The command ran, but the phone did not allow the change. Some makers need one more switch for this. */
class ChangeRefusedException : IOException("The phone refused the change")

/**
 * Local Wireless ADB repository for safe storage maintenance (cache trim, fstrim, PSI I/O)
 * and reversible per-app background power controls (standby buckets, AppOps, NetPolicy).
 */
class MaintenanceRepository(
    private val adbClient: AdbClient
) {
    suspend fun readStorageHealth(): Result<StorageHealthInfo> {
        val dfRes = adbClient.runShell("df -k /data")
        if (dfRes.isFailure) return Result.failure(dfRes.exceptionOrNull()!!)

        val diskstats = adbClient.runShell("dumpsys diskstats").getOrDefault("")
        val psiIo = adbClient.runShell("cat /proc/pressure/io").getOrDefault("")

        val info = MaintenanceOutputParser.buildStorageHealthInfo(
            rawDf = dfRes.getOrThrow(),
            rawDiskstats = diskstats,
            rawPsiIo = psiIo
        ) ?: return Result.failure(IllegalStateException("Could not parse /data storage metrics."))

        return Result.success(info)
    }

    suspend fun trimAppCaches(): Result<CacheTrimResult> {
        val beforeDf = adbClient.runShell("df -k /data").getOrNull()
        val beforeAvailKb = beforeDf?.let { MaintenanceOutputParser.parseDfDataKb(it)?.third } ?: 0L

        val trimRes = adbClient.runShell("pm trim-caches 999G internal")
        if (trimRes.isFailure) return Result.failure(trimRes.exceptionOrNull()!!)

        val afterDfRes = adbClient.runShell("df -k /data")
        if (afterDfRes.isFailure) return Result.failure(afterDfRes.exceptionOrNull()!!)

        val parsedAfter = MaintenanceOutputParser.parseDfDataKb(afterDfRes.getOrThrow())
            ?: return Result.failure(IllegalStateException("Could not verify free storage after trim."))

        val (totalKb, usedKb, afterAvailKb) = parsedAfter
        val pct = if (totalKb > 0L) ((usedKb * 100.0) / totalKb).roundToInt().coerceIn(0, 100) else 0
        val reclaimedKb = (afterAvailKb - beforeAvailKb).coerceAtLeast(0L)

        return Result.success(
            CacheTrimResult(
                reclaimedKb = reclaimedKb,
                availableAfterKb = afterAvailKb,
                usedPercentAfter = pct
            )
        )
    }

    suspend fun runFsTrim(): Result<String> {
        val res = adbClient.runShell("sm fstrim")
        if (res.isFailure) return Result.failure(res.exceptionOrNull()!!)
        val out = res.getOrThrow().trim()
        return Result.success(out.ifBlank { "Flash storage trim completed." })
    }

    suspend fun readAppPowerInfo(packageName: String, uid: Int): Result<AppPowerInfo> {
        if (!PackageNameValidator.isValid(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name"))
        }

        val bucketRaw = adbClient.runShell("am get-standby-bucket $packageName").getOrDefault("")
        val bucket = StandbyBucket.fromRaw(bucketRaw)

        val appOpsRaw = adbClient.runShell("appops get $packageName RUN_ANY_IN_BACKGROUND").getOrDefault("")
        val bgRestricted = MaintenanceOutputParser.isBackgroundRestricted(appOpsRaw)

        val blockedUids = if (PackageNameValidator.isUserApplicationUid(uid)) {
            val netRaw = adbClient.runShell("cmd netpolicy list restrict-background-blacklist").getOrDefault("")
            MaintenanceOutputParser.parseBlockedBackgroundUids(netRaw)
        } else {
            emptySet()
        }

        return Result.success(
            AppPowerInfo(
                packageName = packageName,
                uid = uid,
                standbyBucket = bucket,
                backgroundRunRestricted = bgRestricted,
                backgroundDataBlocked = uid in blockedUids
            )
        )
    }

    suspend fun setStandbyBucket(packageName: String, uid: Int, bucket: StandbyBucket): Result<Unit> {
        if (!PackageNameValidator.isValid(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name"))
        }
        if (isSelfPackage(packageName)) {
            return Result.failure(IllegalArgumentException("Cannot restrict AOTurbo itself"))
        }
        if (!PackageNameValidator.isUserApplicationUid(uid)) {
            return Result.failure(IllegalArgumentException("Only user app UIDs can be restricted"))
        }
        val target = when (bucket) {
            StandbyBucket.ACTIVE,
            StandbyBucket.WORKING_SET,
            StandbyBucket.FREQUENT,
            StandbyBucket.RARE,
            StandbyBucket.RESTRICTED -> bucket.cliName
            else -> StandbyBucket.WORKING_SET.cliName
        }
        return runChange("am set-standby-bucket $packageName $target")
    }

    suspend fun setBackgroundExecutionRestricted(packageName: String, uid: Int, restricted: Boolean): Result<Unit> {
        if (!PackageNameValidator.isValid(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name"))
        }
        if (isSelfPackage(packageName)) {
            return Result.failure(IllegalArgumentException("Cannot restrict AOTurbo itself"))
        }
        if (!PackageNameValidator.isUserApplicationUid(uid)) {
            return Result.failure(IllegalArgumentException("Only user app UIDs can be restricted"))
        }
        val mode = if (restricted) "ignore" else "allow"
        return runChanges(
            "appops set $packageName RUN_IN_BACKGROUND $mode",
            "appops set $packageName RUN_ANY_IN_BACKGROUND $mode"
        )
    }

    suspend fun setBackgroundDataBlocked(uid: Int, blocked: Boolean): Result<Unit> {
        if (!PackageNameValidator.isUserApplicationUid(uid)) {
            return Result.failure(IllegalArgumentException("Only user app UIDs can be restricted"))
        }
        val action = if (blocked) "add" else "remove"
        return runChange("cmd netpolicy $action restrict-background-blacklist $uid")
    }

    suspend fun resetAppPowerToDefault(packageName: String, uid: Int): Result<Unit> {
        if (!PackageNameValidator.isValid(packageName)) {
            return Result.failure(IllegalArgumentException("Invalid package name"))
        }
        if (isSelfPackage(packageName)) {
            return Result.failure(IllegalArgumentException("Cannot restrict AOTurbo itself"))
        }
        if (!PackageNameValidator.isUserApplicationUid(uid)) {
            return Result.failure(IllegalArgumentException("Only user app UIDs can be restricted"))
        }
        return runChanges(
            "am set-standby-bucket $packageName working_set",
            "appops set $packageName RUN_IN_BACKGROUND allow",
            "appops set $packageName RUN_ANY_IN_BACKGROUND allow",
            "cmd netpolicy remove restrict-background-blacklist $uid"
        )
    }

    private suspend fun runChanges(vararg commands: String): Result<Unit> {
        for (command in commands) {
            val result = runChange(command)
            if (result.isFailure) return result
        }
        return Result.success(Unit)
    }

    /** Runs a command that changes something, and reads the output for a refusal. */
    private suspend fun runChange(command: String): Result<Unit> =
        adbClient.runShell(command).mapCatching { output ->
            if (ShellRefusalParser.isRefused(output)) throw ChangeRefusedException()
        }
}
