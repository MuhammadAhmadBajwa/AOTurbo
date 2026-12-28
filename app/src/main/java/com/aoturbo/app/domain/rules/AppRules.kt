package com.aoturbo.app.domain.rules

import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.core.security.isSelfPackage
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppStatus
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus

/**
 * The one place that decides what AOTurbo may do to an app. Screens, view models and batch runs
 * all ask here, so a button can never offer what the shield forbids.
 *
 * @param shieldOn the setting "Protect banking and security apps".
 */
class AppRules(private val shieldOn: Boolean, private val mode: CompileMode) {

    /** An app the person protected stays locked, even when the shield for banking apps is off. */
    fun isLocked(app: AppDexInfo): Boolean = app.isUserProtected || (shieldOn && app.isProtected)

    fun statusOf(app: AppDexInfo): AppStatus = when {
        !app.isUserApp -> AppStatus.MANAGED_BY_ANDROID
        isLocked(app) -> AppStatus.PROTECTED
        else -> when (app.status) {
            CompileStatus.VERIFY -> AppStatus.UNOPTIMIZED
            CompileStatus.QUICKEN, CompileStatus.SPEED_PROFILE -> AppStatus.PARTIALLY_OPTIMIZED
            CompileStatus.SPEED -> AppStatus.OPTIMIZED
            CompileStatus.UNKNOWN, CompileStatus.OTHER -> AppStatus.UNKNOWN
        }
    }

    /** True when AOTurbo may run a compile command on this app at all. */
    fun mayOptimize(app: AppDexInfo): Boolean = isNormalUserApp(app) && !isLocked(app)

    /** True when optimizing would bring the app further than it is now. */
    fun needsOptimizing(app: AppDexInfo): Boolean = mayOptimize(app) && when (statusOf(app)) {
        AppStatus.UNOPTIMIZED, AppStatus.UNKNOWN -> true
        AppStatus.PARTIALLY_OPTIMIZED -> mode == CompileMode.SPEED
        AppStatus.OPTIMIZED, AppStatus.PROTECTED, AppStatus.MANAGED_BY_ANDROID -> false
    }

    /** True when the background level of the app may be changed. */
    fun mayChangePower(app: AppDexInfo): Boolean =
        isNormalUserApp(app) && !isSelfPackage(app.packageName) && !isLocked(app)

    /** True when the app is awake in the background and may be put to sleep. Pinned apps stay awake. */
    fun maySleep(app: AppDexInfo): Boolean =
        mayChangePower(app) && !app.isFavorite && app.standbyBucket.isAwakeBucket

    private fun isNormalUserApp(app: AppDexInfo): Boolean =
        app.isUserApp && PackageNameValidator.isUserApplicationUid(app.uid)
}
