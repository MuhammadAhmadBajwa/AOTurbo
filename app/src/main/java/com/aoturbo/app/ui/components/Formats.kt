package com.aoturbo.app.ui.components

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.aoturbo.app.R
import kotlin.math.roundToInt

private const val BYTES_PER_GB = 1_000_000_000.0
private const val BYTES_PER_MB = 1_000_000.0

/** "42.3 GB", counted like Android's own settings do. */
@Composable
@ReadOnlyComposable
fun gigabytes(bytes: Long): String = stringResource(R.string.size_gb, bytes / BYTES_PER_GB)

/** "128 GB", for the size of the whole storage. */
@Composable
@ReadOnlyComposable
fun wholeGigabytes(bytes: Long): String =
    stringResource(R.string.size_gb_whole, (bytes / BYTES_PER_GB).roundToInt())

/** "640 MB" or "1.4 GB", whichever is easier to read. */
@Composable
@ReadOnlyComposable
fun freedSize(bytes: Long): String =
    if (bytes >= BYTES_PER_GB) gigabytes(bytes)
    else stringResource(R.string.size_mb, (bytes / BYTES_PER_MB).roundToInt().coerceAtLeast(1))

@Composable
@ReadOnlyComposable
fun temperature(celsius: Float): String = stringResource(R.string.temperature_c, celsius)

/** "Dec 27", or the order that the person's language uses. */
@Composable
fun shortDate(timeMs: Long): String {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    return remember(timeMs, locale) {
        val style = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR
        DateUtils.formatDateTime(context, timeMs, style)
    }
}
