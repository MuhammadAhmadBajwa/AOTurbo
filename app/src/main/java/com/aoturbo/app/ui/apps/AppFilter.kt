package com.aoturbo.app.ui.apps

import androidx.annotation.StringRes
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.rules.AppRules

/** The chips above the app list, in the order in which they stand there. */
enum class AppFilter(@StringRes val label: Int) {
    UNOPTIMIZED(R.string.status_unoptimized),
    OPTIMIZED(R.string.status_optimized),
    PARTIALLY_OPTIMIZED(R.string.status_partial),
    PINNED(R.string.filter_pinned),
    ALL(R.string.filter_all),
    PROTECTED(R.string.status_protected),
    SYSTEM(R.string.filter_system);

    fun matches(app: AppDexInfo, rules: AppRules): Boolean = when (this) {
        UNOPTIMIZED -> rules.statusOf(app) == AppStatus.UNOPTIMIZED
        OPTIMIZED -> rules.statusOf(app) == AppStatus.OPTIMIZED
        PARTIALLY_OPTIMIZED -> rules.statusOf(app) == AppStatus.PARTIALLY_OPTIMIZED
        PINNED -> app.isFavorite && app.isUserApp
        ALL -> app.isUserApp
        PROTECTED -> rules.statusOf(app) == AppStatus.PROTECTED
        SYSTEM -> !app.isUserApp
    }

    /** Lists where one button optimizes everything that is shown. */
    val hasBatchAction: Boolean get() = this == UNOPTIMIZED || this == PARTIALLY_OPTIMIZED || this == PINNED

    companion object {
        fun of(status: AppStatus): AppFilter = when (status) {
            AppStatus.UNOPTIMIZED -> UNOPTIMIZED
            AppStatus.PARTIALLY_OPTIMIZED -> PARTIALLY_OPTIMIZED
            AppStatus.OPTIMIZED -> OPTIMIZED
            AppStatus.PROTECTED -> PROTECTED
            AppStatus.MANAGED_BY_ANDROID -> SYSTEM
            AppStatus.UNKNOWN -> ALL
        }
    }
}

/** The list for a chip and a search. Search looks at the name and the package name. */
fun List<AppDexInfo>.shownFor(filter: AppFilter, query: String, rules: AppRules): List<AppDexInfo> {
    val words = query.trim()
    val matching = filter { app ->
        filter.matches(app, rules) &&
            (words.isEmpty() || app.appName.contains(words, true) || app.packageName.contains(words, true))
    }
    return if (filter == AppFilter.ALL || filter == AppFilter.SYSTEM) {
        matching.sortedBy { it.appName.lowercase() }
    } else {
        matching
    }
}
