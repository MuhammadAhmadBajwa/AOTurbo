package com.aoturbo.app.data.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.aoturbo.app.core.thermal.ThermalMonitor
import com.aoturbo.app.data.connection.DeviceConnection
import com.aoturbo.app.data.log.ActivityLog
import com.aoturbo.app.data.repository.AppCatalog
import com.aoturbo.app.data.repository.DexOptRepository
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.OptimizationRun.Phase
import com.aoturbo.app.domain.model.RunApp
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Optimizes one app after the other. It belongs to the application and not to a screen, so a run goes on
 * when the person locks the phone or uses other apps. [OptimizationForegroundService] keeps it alive.
 */
class BatchOptimizationCoordinator(
    private val appContext: Context,
    private val dexOptRepository: DexOptRepository,
    private val catalog: AppCatalog,
    private val connection: DeviceConnection,
    private val thermalMonitor: ThermalMonitor,
    private val log: ActivityLog,
    private val scope: CoroutineScope
) {
    private var activeJob: Job? = null

    private val _run = MutableStateFlow(OptimizationRun(batteryTempC = thermalMonitor.readSnapshot().batteryTempC))
    val run: StateFlow<OptimizationRun> = _run.asStateFlow()

    /** The caller has already asked `AppRules` which apps may be optimized. */
    fun startBatch(targets: List<AppDexInfo>, mode: CompileMode, includeSecondaryDex: Boolean) {
        if (targets.isEmpty() || _run.value.isRunning) return

        // Set before the service starts, so that it never sees the end of an earlier run.
        _run.value = OptimizationRun(
            phase = Phase.RUNNING,
            mode = mode,
            targets = targets.map { RunApp(it.packageName, it.appName) },
            batteryTempC = thermalMonitor.readSnapshot().batteryTempC
        )
        startForegroundServiceSafely()

        activeJob = scope.launch {
            try {
                val endedAs = optimizeAll(mode, includeSecondaryDex)
                finish(endedAs)
            } catch (e: CancellationException) {
                finish(Phase.STOPPED)
                throw e
            } finally {
                stopForegroundServiceSafely()
            }
        }
    }

    fun cancelBatch() {
        activeJob?.cancel()
        activeJob = null
    }

    /** Forgets a finished run once the person has seen its result. */
    fun dismissResult() = _run.update { if (it.isOver) OptimizationRun(batteryTempC = it.batteryTempC) else it }

    private suspend fun optimizeAll(mode: CompileMode, includeSecondaryDex: Boolean): Phase {
        for ((position, app) in _run.value.targets.withIndex()) {
            _run.update { it.copy(position = position) }
            waitUntilCool()
            log.add("Optimizing ${app.packageName}, ${mode.flag}")

            val result = dexOptRepository.compileApp(app.packageName, mode, includeSecondaryDex)
            val outcome = result.getOrNull()
            if (outcome != null) catalog.onCompiled(outcome)
            if (outcome?.succeeded == true) {
                _run.update { it.withFinished(app, outcome.durationMs) }
                val seconds = String.format(Locale.US, "%.1f s", outcome.durationMs / 1000.0)
                log.add("Done: ${app.packageName}, ${outcome.newRawStatus}, $seconds")
            } else {
                log.add("Not optimized: ${app.packageName}, ${outcome?.message ?: result.exceptionOrNull()?.message}")
                if (!connection.checkAlive()) return Phase.INTERRUPTED
                _run.update { it.withFailed(app) }
            }
            _run.update { it.copy(batteryTempC = thermalMonitor.readSnapshot().batteryTempC) }
        }
        return Phase.FINISHED
    }

    /** Pauses at 41 °C or when Android itself reports severe heat, and goes on by itself. */
    private suspend fun waitUntilCool() {
        var thermal = thermalMonitor.readSnapshot()
        while (thermal.isOverheating) {
            _run.update { it.copy(batteryTempC = thermal.batteryTempC, isCoolingDown = true) }
            log.add("Paused, the phone is at ${thermal.batteryTempC} °C")
            delay(COOL_DOWN_CHECK_MS)
            thermal = thermalMonitor.readSnapshot()
        }
        _run.update { it.copy(batteryTempC = thermal.batteryTempC, isCoolingDown = false) }
    }

    private fun finish(phase: Phase) {
        _run.update {
            it.copy(
                phase = phase,
                isCoolingDown = false,
                batteryTempC = thermalMonitor.readSnapshot().batteryTempC
            )
        }
        val run = _run.value
        log.add("Run ended (${phase.name.lowercase()}): ${run.doneCount} of ${run.total}, ${run.failed.size} refused")
    }

    private fun startForegroundServiceSafely() {
        val intent = Intent(appContext, OptimizationForegroundService::class.java)
            .setAction(OptimizationForegroundService.ACTION_START)
        // The run also works without the service. It is only less safe from being stopped by Android.
        runCatching { ContextCompat.startForegroundService(appContext, intent) }
    }

    private fun stopForegroundServiceSafely() {
        val intent = Intent(appContext, OptimizationForegroundService::class.java)
            .setAction(OptimizationForegroundService.ACTION_STOP_SERVICE)
        runCatching { appContext.startService(intent) }
    }

    private companion object {
        const val COOL_DOWN_CHECK_MS = 15_000L
    }
}
