package com.aoturbo.app.domain.model

/** An app that is part of a run. */
data class RunApp(val packageName: String, val appName: String)

data class FinishedApp(val app: RunApp, val durationMs: Long)

/**
 * One press of "Optimize", from the first app to the last. Holds facts only.
 * The words that a person reads are made where they are shown.
 */
data class OptimizationRun(
    val phase: Phase = Phase.IDLE,
    val mode: CompileMode = CompileMode.SPEED,
    val targets: List<RunApp> = emptyList(),
    /** Position of the app that is being optimized now. */
    val position: Int = 0,
    val finished: List<FinishedApp> = emptyList(),
    val failed: List<RunApp> = emptyList(),
    val batteryTempC: Float = 0f,
    val isCoolingDown: Boolean = false
) {
    enum class Phase {
        IDLE,
        RUNNING,
        FINISHED,

        /** The person pressed Stop. */
        STOPPED,

        /** The connection was lost on the way. */
        INTERRUPTED
    }

    val isRunning: Boolean get() = phase == Phase.RUNNING
    val isOver: Boolean get() = phase == Phase.FINISHED || phase == Phase.STOPPED || phase == Phase.INTERRUPTED
    val total: Int get() = targets.size
    val doneCount: Int get() = finished.size
    val current: RunApp? get() = if (isRunning) targets.getOrNull(position) else null
    val upNext: List<RunApp> get() = if (isRunning) targets.drop(position + 1) else emptyList()

    fun withFinished(app: RunApp, durationMs: Long): OptimizationRun =
        copy(finished = finished + FinishedApp(app, durationMs))

    fun withFailed(app: RunApp): OptimizationRun = copy(failed = failed + app)
}
