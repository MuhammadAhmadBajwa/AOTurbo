package com.aoturbo.app.data.service

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.ContextCompat
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileOutcome
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class BatchCompileProgress(
    val isRunning: Boolean = false,
    val currentAppName: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val batteryTempC: Float = 0f,
    val isThermalPaused: Boolean = false,
    val statusText: String = "",
    val succeededCount: Int = 0,
    val failedCount: Int = 0
)

/**
 * Application-scoped coordinator that executes batch ART compilation safely across
 * Activity lifecycle changes and screen-off states via OptimizationForegroundService.
 */
class BatchOptimizationCoordinator(
    private val appContext: Context,
    private val dexOptRepository: DexOptRepository,
    private val thermalMonitor: ThermalMonitor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    private val _progress = MutableStateFlow(
        BatchCompileProgress(batteryTempC = thermalMonitor.readSnapshot().batteryTempC)
    )
    val progress: StateFlow<BatchCompileProgress> = _progress.asStateFlow()

    private val _outcomes = MutableSharedFlow<CompileOutcome>(extraBufferCapacity = 32)
    val outcomes: SharedFlow<CompileOutcome> = _outcomes.asSharedFlow()

    private val _logEvents = MutableSharedFlow<String>(extraBufferCapacity = 64)
    val logEvents: SharedFlow<String> = _logEvents.asSharedFlow()

    fun startBatch(
        targets: List<AppDexInfo>,
        mode: CompileMode,
        includeSecondaryDex: Boolean
    ) {
        if (targets.isEmpty() || _progress.value.isRunning) return

        // Update state synchronously before launching the foreground service so the service
        // never observes a stale completed state from a prior batch.
        _progress.value = BatchCompileProgress(
            isRunning = true,
            currentIndex = 0,
            totalCount = targets.size,
            batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
            statusText = "Preparing to optimize ${targets.size} app(s)..."
        )
        startForegroundServiceSafely()

        activeJob = scope.launch {
            var okCount = 0
            var failCount = 0

            try {
                for ((idx, app) in targets.withIndex()) {
                    var thermal = thermalMonitor.readSnapshot()
                    while (thermal.isOverheating) {
                        _progress.update {
                            it.copy(
                                batteryTempC = thermal.batteryTempC,
                                isThermalPaused = true,
                                statusText = "Cooling down (${String.format(Locale.US, "%.1f°C", thermal.batteryTempC)}) before ${app.appName}..."
                            )
                        }
                        _logEvents.tryEmit("Thermal guard active (${thermal.batteryTempC}°C). Pausing 15s...")
                        delay(15_000L)
                        thermal = thermalMonitor.readSnapshot()
                    }

                    _progress.update {
                        it.copy(
                            currentIndex = idx + 1,
                            currentAppName = app.appName,
                            batteryTempC = thermal.batteryTempC,
                            isThermalPaused = false,
                            statusText = "Optimizing ${idx + 1} of ${targets.size}: ${app.appName}"
                        )
                    }
                    _logEvents.tryEmit("Compiling ${app.appName} (${app.packageName}) -> ${mode.flag}")

                    val res = dexOptRepository.compileApp(
                        packageName = app.packageName,
                        mode = mode,
                        includeSecondaryDex = includeSecondaryDex
                    )
                    if (res.isSuccess) {
                        val outcome = res.getOrThrow()
                        if (outcome.succeeded) okCount++ else failCount++
                        val sec = String.format(Locale.US, "%.1fs", outcome.durationMs / 1000.0)
                        _logEvents.tryEmit("Done: ${app.appName} -> ${outcome.newRawStatus} ($sec)")
                        _outcomes.tryEmit(outcome)
                    } else {
                        failCount++
                        _logEvents.tryEmit("Failed: ${app.appName} -> ${res.exceptionOrNull()?.message ?: "error"}")
                    }

                    _progress.update {
                        it.copy(
                            succeededCount = okCount,
                            failedCount = failCount,
                            batteryTempC = thermalMonitor.readSnapshot().batteryTempC
                        )
                    }
                }

                _progress.update {
                    it.copy(
                        isRunning = false,
                        currentAppName = "",
                        isThermalPaused = false,
                        batteryTempC = thermalMonitor.readSnapshot().batteryTempC,
                        statusText = "Finished optimizing $okCount app(s)${if (failCount > 0) " ($failCount skipped)" else ""}."
                    )
                }
                _logEvents.tryEmit("Batch complete: succeeded=$okCount, failed=$failCount.")
            } catch (_: CancellationException) {
                _progress.update {
                    it.copy(
                        isRunning = false,
                        currentAppName = "",
                        isThermalPaused = false,
                        statusText = "Stopped after $okCount of ${targets.size} app(s)."
                    )
                }
                _logEvents.tryEmit("Batch optimization stopped by user.")
            } finally {
                stopForegroundServiceSafely()
            }
        }
    }

    fun cancelBatch() {
        activeJob?.cancel()
        activeJob = null
    }

    private fun startForegroundServiceSafely() {
        try {
            val intent = Intent(appContext, OptimizationForegroundService::class.java).apply {
                action = OptimizationForegroundService.ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(appContext, intent)
            } else {
                appContext.startService(intent)
            }
        } catch (_: Throwable) {
            // Continue running in coordinator coroutine even if FGS start is blocked
        }
    }

    private fun stopForegroundServiceSafely() {
        try {
            val intent = Intent(appContext, OptimizationForegroundService::class.java).apply {
                action = OptimizationForegroundService.ACTION_STOP_SERVICE
            }
            appContext.startService(intent)
        } catch (_: Throwable) {
        }
    }
}
