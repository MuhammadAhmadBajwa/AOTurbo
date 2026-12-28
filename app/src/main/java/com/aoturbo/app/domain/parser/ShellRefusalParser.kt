package com.aoturbo.app.domain.parser

/**
 * Some phones take a command, change nothing and only say so in the output. Without this check
 * AOTurbo would tell the person that a change worked when it did not.
 */
object ShellRefusalParser {
    private val refusalMarkers = listOf(
        "SecurityException",
        "Permission Denial",
        "Permission denied",
        "Exception occurred while executing",
        "Operation not permitted"
    )

    fun isRefused(output: String): Boolean = refusalMarkers.any { output.contains(it, ignoreCase = true) }
}
