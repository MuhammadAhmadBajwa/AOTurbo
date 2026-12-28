package com.aoturbo.app.domain.model

/** What Android tells about an app without a connection: its name and when it last changed. */
data class InstalledApp(
    val packageName: String,
    val appName: String,
    val lastUpdateTimeMs: Long,
    val isProtected: Boolean
)
