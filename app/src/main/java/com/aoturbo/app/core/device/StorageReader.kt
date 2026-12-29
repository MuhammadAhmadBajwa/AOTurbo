package com.aoturbo.app.core.device

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.storage.StorageManager
import com.aoturbo.app.domain.model.StorageSpace
import java.io.IOException

/** Reads free and total storage the way Android's settings show it. Needs no permission and no connection. */
class StorageReader(context: Context) {
    private val stats = context.getSystemService(StorageStatsManager::class.java)

    fun read(): StorageSpace? = try {
        stats?.let {
            StorageSpace(
                freeBytes = it.getFreeBytes(StorageManager.UUID_DEFAULT),
                totalBytes = it.getTotalBytes(StorageManager.UUID_DEFAULT)
            )
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }
}
