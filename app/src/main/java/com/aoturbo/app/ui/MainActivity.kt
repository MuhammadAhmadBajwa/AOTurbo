package com.aoturbo.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aoturbo.app.AOTurboApp
import com.aoturbo.app.R
import com.aoturbo.app.core.adb.PairingNotificationHelper
import com.aoturbo.app.ui.components.AppDexRow
import com.aoturbo.app.ui.components.CompileControlsRow
import com.aoturbo.app.ui.components.ConnectionCard
import com.aoturbo.app.ui.components.SummaryBar
import com.aoturbo.app.ui.theme.AOTurboTheme
import com.aoturbo.app.ui.theme.StatusProfileAmber
import com.aoturbo.app.ui.theme.StatusSpeedGreen
import com.aoturbo.app.ui.theme.StatusVerifyRed
import com.aoturbo.app.ui.theme.TerminalBackground
import com.aoturbo.app.ui.theme.TerminalText
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AOTurboApp).container
        setContent {
            AOTurboTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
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

    var showPairing by remember { mutableStateOf(false) }
    var showLogs by remember { mutableStateOf(false) }
    var pairPort by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var manualPort by remember { mutableStateOf("") }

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
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.connectionState.name}  •  ${String.format(Locale.US, "%.1f°C", state.batteryTempC)}",
                            fontSize = 12.sp,
                            color = if (state.connectionState == ConnectionState.CONNECTED) StatusSpeedGreen else StatusProfileAmber
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { vm.scanApps() },
                        enabled = state.connectionState == ConnectionState.CONNECTED && !state.isScanning && !state.isCompiling
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.cd_scan_apps))
                    }
                    IconButton(onClick = openDevSettings) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.cd_developer_options))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            ConnectionCard(
                state = state,
                showPairing = showPairing,
                onTogglePairing = { showPairing = !showPairing },
                pairPort = pairPort,
                onPairPortChange = { pairPort = it },
                pairCode = pairCode,
                onPairCodeChange = { pairCode = it },
                manualPort = manualPort,
                onManualPortChange = { manualPort = it },
                onAutoConnect = vm::autoConnect,
                onDisconnect = vm::disconnect,
                onPair = { vm.pairDevice(pairPort, pairCode) },
                onManualConnect = { vm.connectManual(manualPort) },
                onPairViaNotification = onPairViaNotification
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = state.statusBanner,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (state.isScanning) {
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.isCompiling) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Compiling ${state.compileIndex}/${state.compileTotal}: ${state.compileCurrentApp}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    TextButton(onClick = vm::cancelCompilation) {
                        Text("CANCEL", color = StatusVerifyRed)
                    }
                }
                val progress = if (state.compileTotal > 0) {
                    state.compileIndex.toFloat() / state.compileTotal
                } else 0f
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(8.dp))

            if (state.apps.isNotEmpty()) {
                SummaryBar(state = state)
                Spacer(Modifier.height(6.dp))
                CompileControlsRow(
                    state = state,
                    onModeChange = vm::setCompileMode,
                    onSecondaryChange = vm::setIncludeSecondaryDex,
                    onProtectChange = vm::setProtectSensitiveApps,
                    onCompileUncompiled = vm::compileAllUncompiled,
                    onCompileFavorites = vm::compileFavorites
                )
            }

            TabRow(selectedTabIndex = state.selectedTab.ordinal) {
                FilterTab.entries.forEach { tab ->
                    val count = when (tab) {
                        FilterTab.UNCOMPILED -> state.uncompiledUserCount
                        FilterTab.FAVORITES -> state.favoritesCount
                        FilterTab.ALL_USER -> state.userAppsCount
                        FilterTab.SYSTEM -> state.apps.count { !it.isUserApp }
                    }
                    Tab(
                        selected = state.selectedTab == tab,
                        onClick = { vm.setTab(tab) },
                        text = { Text("${tab.label} ($count)", fontSize = 11.sp, maxLines = 1) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = vm::setSearchQuery,
                placeholder = { Text(stringResource(R.string.search_apps_placeholder), fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(state.filteredApps, key = { it.packageName }) { app ->
                    AppDexRow(
                        app = app,
                        targetMode = state.compileMode,
                        isConnected = state.connectionState == ConnectionState.CONNECTED,
                        isCompiling = state.isCompiling,
                        protectSensitiveApps = state.protectSensitiveApps,
                        onToggleFavorite = { vm.toggleFavorite(app.packageName) },
                        onCompile = { vm.compileSingle(app) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showLogs = !showLogs }) {
                    Text(
                        text = if (showLogs) "Hide Logs (${state.logs.size})" else "Show Logs (${state.logs.size})",
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = stringResource(R.string.hint_turn_off_wireless_debugging),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (showLogs) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    colors = CardDefaults.cardColors(containerColor = TerminalBackground)
                ) {
                    LazyColumn(modifier = Modifier.padding(8.dp)) {
                        items(state.logs.reversed()) { log ->
                            Text(
                                text = log,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = TerminalText
                            )
                        }
                    }
                }
            }
        }
    }
}
