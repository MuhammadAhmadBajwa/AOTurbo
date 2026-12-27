package com.aoturbo.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoturbo.app.R
import com.aoturbo.app.core.security.PackageNameValidator
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.AppPowerInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.domain.model.StandbyBucket
import com.aoturbo.app.ui.ConnectionState
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.isSelfPackage
import com.aoturbo.app.ui.theme.LocalAOTurboColors
import com.aoturbo.app.ui.theme.SemanticStarGold
import com.aoturbo.app.ui.theme.TerminalInk
import com.aoturbo.app.ui.theme.TerminalSurface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineTrustSheet(
    onDismiss: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(extraColors.optimized.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = extraColors.optimized
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.offline_sheet_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Zero internet • Zero tracking • Open source",
                        style = MaterialTheme.typography.bodySmall,
                        color = extraColors.optimized
                    )
                }
            }

            Text(
                text = stringResource(R.string.offline_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TrustFactRow(
                title = "Works completely offline",
                body = "AOTurbo never connects to any website, cloud server, or analytics service. All scanning and optimization happens strictly inside your device."
            )
            TrustFactRow(
                title = "Why Android shows the Network permission",
                body = "Android requires the local network permission to talk to its own Wireless Debugging service on your phone (127.0.0.1 / localhost). Zero bytes ever leave your device."
            )
            TrustFactRow(
                title = "Banking & security apps stay untouched",
                body = "Banking, wallet, payment, password manager, and security apps are automatically detected and skipped during batch optimization."
            )
            TrustFactRow(
                title = "Safe & official Android maintenance",
                body = "AOTurbo only runs Android's built-in ART optimizer—the same process Android runs overnight while charging. No root, no app data or logins are ever modified."
            )
            TrustFactRow(
                title = "Daily security habit",
                body = "When you finish optimizing, tap Disconnect and toggle Wireless debugging OFF in Developer options."
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Got it")
            }
        }
    }
}

@Composable
private fun TrustFactRow(title: String, body: String) {
    val extraColors = LocalAOTurboColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = extraColors.surfaceSubtle,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OptimizationOptionsSheet(
    state: MainUiState,
    onModeChange: (CompileMode) -> Unit,
    onSecondaryChange: (Boolean) -> Unit,
    onProtectChange: (Boolean) -> Unit,
    onOpenDevOptions: () -> Unit,
    onDisconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showLogs by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_sheet_title),
                style = MaterialTheme.typography.titleLarge
            )

            // Mode selector in plain English
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Optimization strength",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ModeChoiceCard(
                    title = "Maximum speed (Recommended)",
                    subtitle = "Pre-compiles entire apps for the fastest launches and smoothest scrolling. Uses slightly more storage.",
                    selected = state.compileMode == CompileMode.SPEED,
                    onClick = { onModeChange(CompileMode.SPEED) }
                )
                ModeChoiceCard(
                    title = "Balanced (Storage saver)",
                    subtitle = "Optimizes only your most-used app screens using Android usage profiles.",
                    selected = state.compileMode == CompileMode.SPEED_PROFILE,
                    onClick = { onModeChange(CompileMode.SPEED_PROFILE) }
                )
            }

            HorizontalDivider(color = extraColors.border)

            // Secondary DEX toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Deep module optimization",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Also optimizes extra downloaded modules inside large apps (e.g. social media).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.includeSecondaryDex,
                    onCheckedChange = onSecondaryChange
                )
            }

            // Banking & Security Shield toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Banking & security shield",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (state.protectedCount > 0) {
                            "Automatically skips ${state.protectedCount} detected banking, wallet, authenticator, and security apps."
                        } else {
                            "Automatically skips banking, wallet, authenticator, and security apps."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.protectSensitiveApps,
                    onCheckedChange = onProtectChange
                )
            }

            // Thermal Safety Readout
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extraColors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thermal safety guard",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Pauses batch optimization automatically if battery reaches 41°C.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f°C", state.batteryTempC),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (state.batteryTempC >= 40f) extraColors.danger else extraColors.optimized
                    )
                }
            }

            // Actions: Developer options & Disconnect
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenDevOptions()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Developer Options")
                }
                if (state.connectionState == ConnectionState.CONNECTED) {
                    OutlinedButton(
                        onClick = {
                            onDisconnect()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Disconnect", color = extraColors.danger)
                    }
                }
            }

            // Quiet expandable technical log for power users
            TextButton(
                onClick = { showLogs = !showLogs },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(
                    text = if (showLogs) "Hide technical activity log (${state.logs.size})"
                    else "Show technical activity log (${state.logs.size})",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            AnimatedVisibility(visible = showLogs) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TerminalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                ) {
                    if (state.logs.isEmpty()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(12.dp)) {
                            Text("No activity logged yet.", fontSize = 11.sp, color = TerminalInk)
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            state.logs.reversed().forEach { log ->
                                Text(
                                    text = log,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = TerminalInk
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else extraColors.surfaceSubtle,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else extraColors.border
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailSheet(
    app: AppDexInfo,
    powerInfo: AppPowerInfo?,
    isPowerLoading: Boolean,
    isConnected: Boolean,
    isCompiling: Boolean,
    protectSensitiveApps: Boolean,
    onToggleFavorite: () -> Unit,
    onCompile: () -> Unit,
    onSetStandbyBucket: (StandbyBucket) -> Unit,
    onSetBackgroundRestricted: (Boolean) -> Unit,
    onSetBackgroundDataBlocked: (Boolean) -> Unit,
    onResetPower: () -> Unit,
    onDismiss: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    val locked = protectSensitiveApps && app.isProtected
    val statusDescription = when (app.status) {
        CompileStatus.VERIFY -> "Not optimized yet. This usually happens right after an app update and can make opening the app feel slower."
        CompileStatus.QUICKEN -> "Lightly optimized. Full optimization can speed up launches and scrolling."
        CompileStatus.SPEED_PROFILE -> "Partially optimized based on past usage. Full optimization compiles the rest of the app."
        CompileStatus.SPEED -> "Fully optimized at native speed."
        else -> "Managed by Android system."
    }
    val updatedText = remember(app.lastUpdateTimeMs) {
        if (app.lastUpdateTimeMs <= 0L) "Unknown"
        else SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(app.lastUpdateTimeMs))
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AppIcon(packageName = app.packageName, appName = app.appName, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.appName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extraColors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = statusDescription, style = MaterialTheme.typography.bodySmall)
                    HorizontalDivider(color = extraColors.border, modifier = Modifier.padding(vertical = 4.dp))
                    MetaRow("Current filter", app.rawStatus)
                    if (app.versionName.isNotBlank()) MetaRow("Version", app.versionName)
                    MetaRow("Last updated", updatedText)
                    if (app.abi.isNotBlank()) MetaRow("Architecture", app.abi)
                    if (app.isProtected) MetaRow("Protection", "Banking / Security Shield")
                }
            }

            // Per-App Background Power & Sleep Controls (user apps only, respects Shield!)
            if (app.isUserApp && PackageNameValidator.isUserApplicationUid(app.uid) && isConnected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extraColors.surfaceSubtle,
                    border = BorderStroke(1.dp, extraColors.border),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Background Power & Sleep",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )

                        val isSelf = isSelfPackage(app.packageName)
                        if (isSelf) {
                            Text(
                                text = "AOTurbo stays unrestricted so background optimization and Wireless Debugging can finish safely.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (locked) {
                            Text(
                                text = "Protected by Banking & Security Shield — background power controls are locked to keep alerts and security intact.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extraColors.shield
                            )
                        } else if (isPowerLoading) {
                            Text(
                                text = "Loading current power settings…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else if (powerInfo != null) {
                            val buckets = listOf(
                                StandbyBucket.ACTIVE,
                                StandbyBucket.WORKING_SET,
                                StandbyBucket.RARE,
                                StandbyBucket.RESTRICTED
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                buckets.forEach { bucket ->
                                    val selected = powerInfo.standbyBucket == bucket
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = if (selected) null else BorderStroke(1.dp, extraColors.border),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onSetStandbyBucket(bucket) }
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 2.dp)
                                        ) {
                                            Text(
                                                text = bucket.friendlyLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("Limit background execution", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("Stops background jobs when app is closed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = powerInfo.backgroundRunRestricted,
                                    onCheckedChange = onSetBackgroundRestricted
                                )
                            }

                            if (PackageNameValidator.isUserApplicationUid(app.uid)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text("Block background mobile data", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                        Text("Works normally while open; 0 bytes in background", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = powerInfo.backgroundDataBlocked,
                                        onCheckedChange = onSetBackgroundDataBlocked
                                    )
                                }
                            }

                            TextButton(
                                onClick = onResetPower,
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("Reset to Android default", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleFavorite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (app.isFavorite) SemanticStarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (app.isFavorite) "Pinned" else "Pin app")
                }

                Button(
                    onClick = {
                        onCompile()
                        onDismiss()
                    },
                    enabled = isConnected && !isCompiling && !locked,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        when {
                            locked -> "Protected"
                            app.status == CompileStatus.SPEED -> "Re-optimize"
                            else -> "Boost Now"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
