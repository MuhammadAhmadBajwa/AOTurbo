package com.aoturbo.app.ui.cleanup

import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.model.StorageHealthInfo

enum class CleanUpTask { CLEAR_FILES, TRIM_STORAGE }

/** What came of the last thing that was pressed on Clean up. */
sealed interface CleanUpResult {
    data class FilesCleared(val freedBytes: Long) : CleanUpResult
    data object StorageTrimmed : CleanUpResult
    data object Failed : CleanUpResult
}

/** An app that was put to sleep, with the level it had before, so that it can be woken again. */
data class SleptApp(val packageName: String, val uid: Int, val before: StandbyBucket)

data class CleanUpUiState(
    val running: CleanUpTask? = null,
    val result: CleanUpResult? = null,
    val health: StorageHealthInfo? = null,
    val sleptApps: List<SleptApp> = emptyList(),
    val isChangingSleep: Boolean = false
)
