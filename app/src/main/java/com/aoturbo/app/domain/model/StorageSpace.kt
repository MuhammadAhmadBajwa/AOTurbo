package com.aoturbo.app.domain.model

import kotlin.math.roundToInt

/** Free and total storage as Android's own settings count it. Readable without a connection. */
data class StorageSpace(val freeBytes: Long, val totalBytes: Long) {
    val usedPercent: Int
        get() = if (totalBytes <= 0L) 0
        else ((totalBytes - freeBytes) * 100.0 / totalBytes).roundToInt().coerceIn(0, 100)

    /** Phones get noticeably slower above this level. */
    val isNearlyFull: Boolean get() = usedPercent >= NEARLY_FULL_PERCENT

    companion object {
        const val NEARLY_FULL_PERCENT = 85
    }
}
