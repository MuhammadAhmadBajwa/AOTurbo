package com.aoturbo.app.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.R
import com.aoturbo.app.core.adb.PairingNotificationHelper
import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.ui.components.AppDetailSheet
import com.aoturbo.app.ui.components.AppDexRow
import com.aoturbo.app.ui.components.MaintenanceScreen
import com.aoturbo.app.ui.components.OfflineTrustSheet
import com.aoturbo.app.ui.components.OnboardingSetupView
import com.aoturbo.app.ui.components.OptimizationHeroCard
import com.aoturbo.app.ui.components.OptimizationOptionsSheet
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.LocalAOTurboColors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AOTurboApp).container
        setContent {
            AOTurboTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
                    AOTurboScreen(vm = vm)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AOTurboScreen(vm: MainViewModel) {
    val state by vm.ui.collectAsState()
    val context = LocalContext.current
    val extraColors = LocalAOTurboColors.current

    var showOfflineSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var selectedAppForDetail by remember { mutableStateOf<AppDexInfo?>(null) }
    var pairPort by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }

    DisposableEffect(state.connectionState) {
        val window = (context as? Activity)?.window
        if (state.connectionState != ConnectionState.CONNECTED) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    LaunchedEffect(state.connectionState) {
        if (state.connectionState == ConnectionState.CONNECTED) {
            pairCode = ""
        } else {
            selectedAppForDetail = null
        }
    }

    val openDevSettings = {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
        try {
            context.startActivity(intent)
        } catch (_: Throwable) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    val startNotifPairing = {
        PairingNotificationHelper.startPairingHelper(context)
        openDevSettings()
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startNotifPairing()
    }

    val onPairViaNotification = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startNotifPairing()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        // Subtle, clickable Offline Guarantee pill
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extraColors.optimized.copy(alpha = 0.12f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { showOfflineSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = stringResource(R.string.cd_offline_info),
                                    tint = extraColors.optimized,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extraColors.optimized
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (state.connectionState == ConnectionState.CONNECTED) {
                        IconButton(
                            onClick = {
                                if (state.selectedSection == HomeSection.MAINTENANCE) {
                                    vm.refreshStorageHealth()
                                } else {
                                    vm.scanApps()
                                }
                            },
                            enabled = !state.isScanning && !state.isCompiling && !state.isMaintenanceBusy
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = stringResource(R.string.cd_scan_apps)
                            )
                        }
                    }
                    IconButton(onClick = { showOptionsSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_open_options)
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (state.connectionState == ConnectionState.CONNECTED) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavigationBarItem(
                        selected = state.selectedSection == HomeSection.APPS,
                        onClick = { vm.setSection(HomeSection.APPS) },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text(HomeSection.APPS.label) }
                    )
                    NavigationBarItem(
                        selected = state.selectedSection == HomeSection.MAINTENANCE,
                        onClick = {
                            vm.setSection(HomeSection.MAINTENANCE)
                            if (state.storageHealth == null) vm.refreshStorageHealth()
                        },
                        icon = { Icon(Icons.Default.Build, contentDescription = null) },
                        label = { Text(HomeSection.MAINTENANCE.label) }
                    )
                }
            }
        }
    ) { padding ->
        if (state.connectionState != ConnectionState.CONNECTED) {
            OnboardingSetupView(
                state = state,
                pairPort = pairPort,
                onPairPortChange = { pairPort = it },
                pairCode = pairCode,
                onPairCodeChange = { pairCode = it },
                manualPort = manualPort,
                onManualPortChange = { manualPort = it },
                onOpenDevOptions = openDevSettings,
                onPairViaNotification = onPairViaNotification,
                onManualPair = {
                    val code = pairCode
                    pairCode = ""
                    vm.pairDevice(pairPort, code)
                },
                onAutoConnect = vm::autoConnect,
                onManualConnect = { vm.connectManual(manualPort) },
                onOpenOfflineInfo = { showOfflineSheet = true },
                modifier = Modifier.padding(padding)
            )
        } else if (state.selectedSection == HomeSection.MAINTENANCE) {
            MaintenanceScreen(
                state = state,
                onTrimCaches = vm::trimAppCaches,
                onRunFsTrim = vm::runFsTrim,
                onPutUnusedAppsToSleep = vm::putUnusedAppsToSleep,
                modifier = Modifier.padding(padding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                OptimizationHeroCard(
                    state = state,
                    onBoostAllUncompiled = vm::compileAllUncompiled,
                    onBoostFavorites = vm::compileFavorites,
                    onCancelCompilation = vm::cancelCompilation,
                    onSelectTab = vm::setTab
                )

                Spacer(Modifier.height(14.dp))

                // Clean scrollable pill filter row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterTab.entries.forEach { tab ->
                        val count = when (tab) {
                            FilterTab.UNCOMPILED -> state.uncompiledUserCount
                            FilterTab.OPTIMIZED -> state.speedUserCount
                            FilterTab.FAVORITES -> state.favoritesCount
                            FilterTab.ALL_USER -> state.userAppsCount
                            FilterTab.SYSTEM -> state.apps.count { !it.isUserApp }
                        }
                        FilterPill(
                            label = "${tab.label} ($count)",
                            selected = state.selectedTab == tab,
                            onClick = { vm.setTab(tab) }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Minimal pill search bar
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = vm::setSearchQuery,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_apps_placeholder),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = extraColors.border
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                if (state.filteredApps.isEmpty() && !state.isScanning) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = when (state.selectedTab) {
                                    FilterTab.UNCOMPILED -> "All caught up"
                                    FilterTab.OPTIMIZED -> "No optimized apps yet"
                                    FilterTab.FAVORITES -> "No pinned apps yet"
                                    else -> "No matching apps"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = when (state.selectedTab) {
                                    FilterTab.UNCOMPILED -> "Every eligible app is already optimized."
                                    FilterTab.OPTIMIZED -> "Boost an app and it will appear here."
                                    FilterTab.FAVORITES -> "Tap the star on any app to keep it here."
                                    else -> "Try a different search or filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(state.filteredApps, key = { it.packageName }) { app ->
                            AppDexRow(
                                app = app,
                                targetMode = state.compileMode,
                                isConnected = true,
                                isCompiling = state.isCompiling,
                                protectSensitiveApps = state.protectSensitiveApps,
                                onRowClick = {
                                    selectedAppForDetail = app
                                    if (app.isUserApp &&
                                        PackageNameValidator.isUserApplicationUid(app.uid) &&
                                        !isSelfPackage(app.packageName) &&
                                        !(state.protectSensitiveApps && app.isProtected)
                                    ) {
                                        vm.loadAppPowerInfo(app)
                                    } else {
                                        vm.clearSelectedAppPower()
                                    }
                                },
                                onToggleFavorite = { vm.toggleFavorite(app.packageName) },
                                onCompile = { vm.compileSingle(app) }
                            )
                        }
                    }
                }

                // Quiet security footer while connected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(extraColors.optimized)
                        )
                        Text(
                            text = "Connected locally • Turn off Wireless debugging when done",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = vm::disconnect) {
                        Text("Disconnect", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    if (showOfflineSheet) {
        OfflineTrustSheet(onDismiss = { showOfflineSheet = false })
    }

    if (showOptionsSheet) {
        OptimizationOptionsSheet(
            state = state,
            onModeChange = vm::setCompileMode,
            onSecondaryChange = vm::setIncludeSecondaryDex,
            onProtectChange = vm::setProtectSensitiveApps,
            onOpenDevOptions = openDevSettings,
            onDisconnect = vm::disconnect,
            onDismiss = { showOptionsSheet = false }
        )
    }

    selectedAppForDetail?.let { chosen ->
        val latest = state.apps.firstOrNull { it.packageName == chosen.packageName } ?: chosen
        AppDetailSheet(
            app = latest,
            powerInfo = state.selectedAppPower,
            isPowerLoading = state.isPowerLoading,
            isConnected = state.connectionState == ConnectionState.CONNECTED,
            isCompiling = state.isCompiling,
            protectSensitiveApps = state.protectSensitiveApps,
            onToggleFavorite = { vm.toggleFavorite(latest.packageName) },
            onCompile = { vm.compileSingle(latest) },
            onSetStandbyBucket = { bucket -> vm.setAppStandbyBucket(latest, bucket) },
            onSetBackgroundRestricted = { restricted -> vm.setAppBackgroundRestricted(latest, restricted) },
            onSetBackgroundDataBlocked = { blocked -> vm.setAppBackgroundDataBlocked(latest, blocked) },
            onResetPower = { vm.resetAppPower(latest) },
            onDismiss = {
                selectedAppForDetail = null
                vm.clearSelectedAppPower()
            }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = if (selected) null else BorderStroke(1.dp, extraColors.border),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}
