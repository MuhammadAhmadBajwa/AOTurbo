package com.aoturbo.app.data.log

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class LogEntry(val timeMs: Long, val text: String)

/**
 * What AOTurbo asked Android to do, kept in memory only and gone when the app closes.
 * People paste it into public bug reports, so network addresses and pairing codes are taken out
 * before a line is stored. Lines stay in English on purpose, so that maintainers can read them.
 */
class ActivityLog(private val clock: () -> Long = System::currentTimeMillis) {
    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    fun add(text: String) {
        val entry = LogEntry(clock(), redact(text))
        _entries.update { (it + entry).takeLast(MAX_ENTRIES) }
    }

    companion object {
        private const val MAX_ENTRIES = 200
        private val ipv4 = Regex("""\b\d{1,3}(\.\d{1,3}){3}(:\d{1,5})?\b""")
        private val ipv6 = Regex("""\[?\b[0-9a-fA-F]{0,4}(:[0-9a-fA-F]{0,4}){3,7}(%\w+)?]?(:\d{1,5})?""")
        private val pairingCode = Regex("""\b\d{6}\b""")

        internal fun redact(text: String): String = text
            .replace(ipv4, "[address]")
            .replace(ipv6, "[address]")
            .replace(pairingCode, "******")
    }
}
