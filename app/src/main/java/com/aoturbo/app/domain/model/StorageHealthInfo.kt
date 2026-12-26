package com.aoturbo.app.domain.model

data class StorageHealthInfo(
    val totalKb: Long,
    val usedKb: Long,
    val availableKb: Long,
    val usedPercent: Int,
    val writeSpeedKbPerSec: Int?,
    val ioPressureSomeAvg60: Float?,
    val ioPressureFullAvg60: Float?
) {
    val totalGb: Float get() = totalKb / (1024f * 1024f)
    val usedGb: Float get() = usedKb / (1024f * 1024f)
    val availableGb: Float get() = availableKb / (1024f * 1024f)
    val writeSpeedMbPerSec: Float? get() = writeSpeedKbPerSec?.let { it / 1024f }

    val isStorageLow: Boolean get() = usedPercent >= 85
    val isIoBusy: Boolean get() = (ioPressureSomeAvg60 ?: 0f) >= 5.0f || (ioPressureFullAvg60 ?: 0f) >= 2.0f
}

data class CacheTrimResult(
    val reclaimedKb: Long,
    val availableAfterKb: Long,
    val usedPercentAfter: Int
) {
    val reclaimedMb: Float get() = (reclaimedKb.coerceAtLeast(0L)) / 1024f
    val availableAfterGb: Float get() = availableAfterKb / (1024f * 1024f)
}
