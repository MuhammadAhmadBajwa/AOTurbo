package com.aoturbo.app.domain.parser

import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.model.StorageHealthInfo
import kotlin.math.roundToInt

/**
 * Pure Kotlin parsers for Android storage, PSI I/O pressure, standby bucket,
 * AppOps background execution, and NetPolicy background mobile-data dumps.
 */
object MaintenanceOutputParser {

    private val whitespaceRegex = Regex("""\s+""")
    private val writeSpeedRegex = Regex("""Recent Disk Write Speed \(kB/s\)\s*=\s*(\d+)""")
    private val psiSomeAvg60Regex = Regex("""some\s+.*?\bavg60=([0-9.]+)""")
    private val psiFullAvg60Regex = Regex("""full\s+.*?\bavg60=([0-9.]+)""")

    /**
     * Parses `df -k /data` output (2nd line: filesystem total used avail use% mount).
     */
    fun parseDfDataKb(rawDf: String): Triple<Long, Long, Long>? {
        val lines = rawDf.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val dataLine = lines.drop(1).firstOrNull { it.contains("/data") }
            ?: lines.getOrNull(1)
            ?: return null
        val cols = dataLine.split(whitespaceRegex)
        // Standard df -k output: Filesystem 1K-blocks Used Available Use% Mounted-on
        if (cols.size < 5) return null
        val total = cols[1].toLongOrNull() ?: return null
        val used = cols[2].toLongOrNull() ?: return null
        val avail = cols[3].toLongOrNull() ?: return null
        return Triple(total, used, avail)
    }

    fun parseDiskWriteSpeedKbPerSec(rawDiskstats: String): Int? =
        writeSpeedRegex.find(rawDiskstats)?.groupValues?.get(1)?.toIntOrNull()

    fun parseIoPressureAvg60(rawPsiIo: String): Pair<Float?, Float?> {
        val some = psiSomeAvg60Regex.find(rawPsiIo)?.groupValues?.get(1)?.toFloatOrNull()
        val full = psiFullAvg60Regex.find(rawPsiIo)?.groupValues?.get(1)?.toFloatOrNull()
        return some to full
    }

    fun buildStorageHealthInfo(
        rawDf: String,
        rawDiskstats: String,
        rawPsiIo: String
    ): StorageHealthInfo? {
        val (totalKb, usedKb, availKb) = parseDfDataKb(rawDf) ?: return null
        val pct = if (totalKb > 0L) ((usedKb * 100.0) / totalKb).roundToInt().coerceIn(0, 100) else 0
        val writeSpeed = parseDiskWriteSpeedKbPerSec(rawDiskstats)
        val (some60, full60) = parseIoPressureAvg60(rawPsiIo)
        return StorageHealthInfo(
            totalKb = totalKb,
            usedKb = usedKb,
            availableKb = availKb,
            usedPercent = pct,
            writeSpeedKbPerSec = writeSpeed,
            ioPressureSomeAvg60 = some60,
            ioPressureFullAvg60 = full60
        )
    }

    /**
     * Parses `am get-standby-bucket` (all packages): lines of `<packageName>: <bucketCode>` or `<packageName> <bucketCode>`.
     */
    fun parseAllStandbyBuckets(rawOutput: String): Map<String, StandbyBucket> {
        val map = HashMap<String, StandbyBucket>()
        for (line in rawOutput.lineSequence()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val parts = trimmed.split(whitespaceRegex)
            if (parts.size >= 2) {
                val pkg = parts[0].removeSuffix(":")
                val bucket = StandbyBucket.fromRaw(parts[1])
                if (pkg.isNotEmpty() && bucket != StandbyBucket.UNKNOWN) {
                    map[pkg] = bucket
                }
            }
        }
        return map
    }

    /**
     * Parses `appops get <pkg> RUN_ANY_IN_BACKGROUND`.
     * Returns true when restricted (`ignore` or `deny`).
     */
    fun isBackgroundRestricted(rawAppOps: String): Boolean {
        val lower = rawAppOps.lowercase()
        return lower.contains("run_any_in_background: ignore") ||
            lower.contains("run_any_in_background: deny") ||
            lower.contains("run_in_background: ignore") ||
            lower.contains("run_in_background: deny")
    }

    /**
     * Parses `cmd netpolicy list restrict-background-blacklist`:
     * e.g. `Restrict background blacklisted UIDs: 10290 10315`
     */
    fun parseBlockedBackgroundUids(rawNetpolicy: String): Set<Int> {
        val result = HashSet<Int>()
        for (token in rawNetpolicy.split(Regex("""[^0-9]+"""))) {
            token.toIntOrNull()?.let { uid ->
                if (uid >= 1000) result.add(uid)
            }
        }
        return result
    }
}
