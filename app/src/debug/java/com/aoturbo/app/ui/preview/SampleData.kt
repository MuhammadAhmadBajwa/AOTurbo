package com.aoturbo.app.ui.preview

import com.aoturbo.app.data.connection.ConnectionState
import com.aoturbo.app.data.log.LogEntry
import com.aoturbo.app.data.repository.CatalogState
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppSettings
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.FinishedApp
import com.aoturbo.app.domain.model.InstalledApp
import com.aoturbo.app.domain.model.LastCheck
import com.aoturbo.app.domain.model.OptimizationRun
import com.aoturbo.app.domain.model.OptimizationRun.Phase
import com.aoturbo.app.domain.model.RunApp
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.domain.model.StorageSpace
import com.aoturbo.app.domain.setup.DeviceReadiness
import com.aoturbo.app.domain.setup.SwitchState
import com.aoturbo.app.ui.MainUiState

/** A made-up phone for previews. Every app name here is invented, and none of this is in the released app. */
object SampleData {
    private const val DAY = 86_400_000L

    /** Dec 28, 2026, so that a preview looks the same every day. */
    private const val TODAY = 1_798_416_000_000L

    private val unoptimized = listOf(
        "Paper Plane Chat", "Kite Browser", "Pocket Maps", "Ember Music", "Cricket Live", "Snapfold",
        "Tandoor Eats", "Orchard Shop", "Ferry Rides", "Skylark Weather", "Lantern Notes", "Tiny Planner"
    )
    private val partial = listOf("Marble Video", "Postbox Mail", "Fern Reader", "Beacon Radio", "Quill Office", "Harbor Drive")
    private val protected = listOf("Cedar Bank", "Purse Wallet", "KeyNest Passwords", "Twofold Authenticator", "Shieldwell Antivirus")
    private val optimized = listOf(
        "Acorn Fitness", "Bluebird Calls", "Bramble Games", "Canvas Draw", "Chime Clock", "Comet Racer", "Daybook",
        "Echo Recorder", "Fable Books", "Gather Meetings", "Glow Torch", "Hopscotch Kids", "Iris Gallery",
        "Juniper Recipes", "Lagoon Calm", "Mosaic Puzzle", "Nimbus Files", "Otter Swim", "Pebble Wallpapers",
        "Relay Tickets", "Saffron Cooking", "Thimble Crafts", "Umbra Stargazer", "Vista Travel", "Willow Garden"
    )
    private val system = listOf("Camera", "Contacts", "Keyboard", "Phone", "Settings", "System screen")

    private val buckets = listOf(StandbyBucket.ACTIVE, StandbyBucket.WORKING_SET, StandbyBucket.RARE, StandbyBucket.FREQUENT)

    val apps: List<AppDexInfo> =
        unoptimized.mapIndexed { i, name -> app(name, i, CompileStatus.VERIFY, daysAgo = 1 + i / 3, isPinned = i == 0) } +
            partial.mapIndexed { i, name -> app(name, i + 20, CompileStatus.SPEED_PROFILE, daysAgo = 12 + i, isPinned = i == 0) } +
            protected.mapIndexed { i, name -> app(name, i + 40, CompileStatus.VERIFY, daysAgo = 3 + i, isProtected = true) } +
            optimized.mapIndexed { i, name -> app(name, i + 60, CompileStatus.SPEED, daysAgo = 9 + i) } +
            system.mapIndexed { i, name -> app(name, i + 90, CompileStatus.SPEED_PROFILE, daysAgo = 26, isUserApp = false) }

    val installedApps: List<InstalledApp> = apps.filter { it.isUserApp }
        .map { InstalledApp(it.packageName, it.appName, it.lastUpdateTimeMs, it.isProtected) }
        .sortedByDescending { it.lastUpdateTimeMs }

    private val storage = StorageSpace(freeBytes = 43_100_000_000L, totalBytes = 128_000_000_000L)

    val connected = MainUiState(
        connection = ConnectionState.CONNECTED,
        readiness = DeviceReadiness(SwitchState.ON, SwitchState.ON, SwitchState.ON),
        catalog = CatalogState(apps = apps, isLoaded = true),
        settings = AppSettings(isPaired = true, lastCheck = LastCheck(TODAY - 2 * DAY, optimizedCount = optimized.size)),
        storage = storage,
        installedApps = installedApps,
        batteryTempC = 34.2f,
        log = listOf(
            LogEntry(TODAY, "Looking for Wireless debugging on this phone"),
            LogEntry(TODAY + 1_200, "Connected through Wireless debugging"),
            LogEntry(TODAY + 4_100, "Check complete: 54 packages, 12 unoptimized"),
            LogEntry(TODAY + 9_800, "Optimizing com.example.kitebrowser, speed"),
            LogEntry(TODAY + 21_600, "Done: com.example.kitebrowser, speed, 11.8 s")
        )
    )

    val offline = connected.copy(
        connection = ConnectionState.DISCONNECTED,
        readiness = DeviceReadiness(SwitchState.ON, SwitchState.ON, SwitchState.OFF),
        catalog = CatalogState()
    )

    val allOptimized = connected.with { if (it.isUserApp) it.copy(status = CompileStatus.SPEED) else it }

    val onlyPartialLeft = connected.with { if (it.status == CompileStatus.VERIFY) it.copy(status = CompileStatus.SPEED) else it }

    private val targets = unoptimized.map { RunApp(packageOf(it), it) }

    fun running(done: Int, isCoolingDown: Boolean = false) = connected.copy(
        run = OptimizationRun(
            phase = Phase.RUNNING,
            targets = targets,
            position = done,
            finished = finished(done),
            batteryTempC = if (isCoolingDown) 41.4f else 36.2f,
            isCoolingDown = isCoolingDown
        ),
        batteryTempC = if (isCoolingDown) 41.4f else 36.2f
    )

    val finished = allOptimized.copy(
        run = OptimizationRun(phase = Phase.FINISHED, targets = targets, finished = finished(targets.size))
    )

    val finishedWithRefusals = connected.withOptimized(unoptimized.take(10)).copy(
        run = OptimizationRun(phase = Phase.FINISHED, targets = targets, finished = finished(10), failed = targets.takeLast(2))
    )

    val stopped = connected.withOptimized(unoptimized.take(5)).copy(
        run = OptimizationRun(phase = Phase.STOPPED, targets = targets, finished = finished(5))
    )

    fun packageOf(name: String) = "com.example." + name.lowercase().filter(Char::isLetter)

    private fun finished(count: Int) =
        targets.take(count).mapIndexed { i, app -> FinishedApp(app, durationMs = 4_300L + 1_700L * (i % 5)) }

    private fun MainUiState.with(change: (AppDexInfo) -> AppDexInfo) =
        copy(catalog = catalog.copy(apps = catalog.apps.map(change)))

    private fun MainUiState.withOptimized(names: List<String>) =
        with { if (it.appName in names) it.copy(status = CompileStatus.SPEED) else it }

    private fun app(
        name: String,
        index: Int,
        status: CompileStatus,
        daysAgo: Int,
        isPinned: Boolean = false,
        isProtected: Boolean = false,
        isUserApp: Boolean = true
    ) = AppDexInfo(
        packageName = packageOf(name),
        appName = name,
        versionName = "${2 + index % 7}.${index * 5 % 12}.${index % 4}",
        lastUpdateTimeMs = TODAY - daysAgo * DAY,
        uid = if (isUserApp) 10_100 + index else 1_000 + index,
        isUserApp = isUserApp,
        isProtected = isProtected,
        isFavorite = isPinned,
        status = status,
        rawStatus = if (status == CompileStatus.SPEED_PROFILE) CompileMode.SPEED_PROFILE.flag else status.name.lowercase(),
        abi = "arm64",
        reason = "install",
        splitCount = 1,
        standbyBucket = if (isUserApp) buckets[index % buckets.size] else StandbyBucket.EXEMPTED
    )
}
