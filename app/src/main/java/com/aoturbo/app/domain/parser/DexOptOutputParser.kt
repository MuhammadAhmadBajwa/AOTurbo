package com.aoturbo.app.domain.parser

import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.domain.model.CompileStatus

data class ParsedDexEntry(
    val packageName: String,
    val rawStatus: String,
    val status: CompileStatus,
    val abi: String,
    val reason: String,
    val isDataAppPath: Boolean,
    val splitCount: Int
)

/**
 * Pure Kotlin parser for Android 11–15 `dumpsys package dexopt` output across all ABIs.
 */
object DexOptOutputParser {
    private val pkgHeaderRegex = Regex("""^  \[([^\]]+)\]$""")
    private val statusLineRegex = Regex("""^\s+([a-zA-Z0-9_-]+):\s+\[status=([a-zA-Z0-9_-]+)\]""")
    private val fallbackStatusRegex = Regex("""status=([a-zA-Z0-9_-]+)""")
    private val reasonRegex = Regex("""reason=([a-zA-Z0-9_-]+)""")

    fun parseAll(rawDump: String): List<ParsedDexEntry> {
        val statusByPkg = LinkedHashMap<String, String>()
        val abiByPkg = HashMap<String, String>()
        val reasonByPkg = HashMap<String, String>()
        val dataAppPkgs = HashSet<String>()
        val splitCounts = HashMap<String, Int>()
        val seenPackages = HashSet<String>()

        var currentPkg: String? = null
        var inSecondarySection = false
        for (line in rawDump.lineSequence()) {
            val cleanLine = line.trimEnd('\r')
            val headerMatch = pkgHeaderRegex.matchEntire(cleanLine)
            if (headerMatch != null) {
                val pkgCandidate = headerMatch.groupValues[1]
                inSecondarySection = false
                currentPkg = if (PackageNameValidator.isValid(pkgCandidate) && seenPackages.add(pkgCandidate)) {
                    pkgCandidate
                } else {
                    null
                }
                continue
            }
            val pkg = currentPkg ?: continue

            if (cleanLine.trimStart().startsWith("known secondary dex", ignoreCase = true)) {
                inSecondarySection = true
                continue
            }
            if (inSecondarySection) continue

            if (cleanLine.startsWith("    path: /data/app/")) {
                dataAppPkgs.add(pkg)
            }

            val fullMatch = statusLineRegex.find(cleanLine)
            val rawStatus: String?
            val abi: String?
            if (fullMatch != null) {
                abi = fullMatch.groupValues[1]
                rawStatus = fullMatch.groupValues[2]
            } else {
                val fb = fallbackStatusRegex.find(cleanLine)
                abi = null
                rawStatus = fb?.groupValues?.get(1)
            }

            if (rawStatus != null) {
                splitCounts[pkg] = (splitCounts[pkg] ?: 0) + 1
                val existing = statusByPkg[pkg]
                if (existing == null || (existing == "unknown" && rawStatus != "unknown")) {
                    statusByPkg[pkg] = rawStatus
                    if (abi != null) abiByPkg[pkg] = abi
                }
                val rMatch = reasonRegex.find(cleanLine)
                if (rMatch != null && !reasonByPkg.containsKey(pkg)) {
                    reasonByPkg[pkg] = rMatch.groupValues[1]
                }
            }
        }

        return statusByPkg.map { (pkg, raw) ->
            ParsedDexEntry(
                packageName = pkg,
                rawStatus = raw,
                status = CompileStatus.fromRaw(raw),
                abi = abiByPkg[pkg].orEmpty(),
                reason = reasonByPkg[pkg].orEmpty(),
                isDataAppPath = pkg in dataAppPkgs,
                splitCount = splitCounts[pkg] ?: 1
            )
        }
    }

    fun extractPackageStatus(rawDump: String, targetPackage: String): String? {
        if (!PackageNameValidator.isValid(targetPackage)) return null
        val header = "  [$targetPackage]"
        var inBlock = false
        var best: String? = null
        for (line in rawDump.lineSequence()) {
            val cleanLine = line.trimEnd('\r')
            if (!inBlock) {
                if (cleanLine == header) inBlock = true
                continue
            }
            if (cleanLine.startsWith("  [") ||
                cleanLine.trimStart().startsWith("known secondary dex", ignoreCase = true)
            ) break
            val m = fallbackStatusRegex.find(cleanLine)
            if (m != null) {
                val st = m.groupValues[1]
                if (best == null || (best == "unknown" && st != "unknown")) {
                    best = st
                }
            }
        }
        return best
    }
}
