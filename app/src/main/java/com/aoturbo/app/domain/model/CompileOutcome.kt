package com.aoturbo.app.domain.model

data class CompileOutcome(
    val packageName: String,
    val succeeded: Boolean,
    val newStatus: CompileStatus,
    val newRawStatus: String,
    val secondaryDexRan: Boolean,
    val durationMs: Long,
    val message: String
)
