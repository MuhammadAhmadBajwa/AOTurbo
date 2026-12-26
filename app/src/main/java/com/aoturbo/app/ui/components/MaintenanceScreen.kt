package com.aoturbo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.theme.LocalAOTurboColors
import java.util.Locale

@Composable
fun MaintenanceScreen(
    state: MainUiState,
    onTrimCaches: () -> Unit,
    onRunFsTrim: () -> Unit,
    onPutUnusedAppsToSleep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAOTurboColors.current
    val storage = state.storageHealth
    val awakeCount = state.awakeSleepCandidates.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (state.maintenanceMessage.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.maintenanceMessage,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        if (state.isMaintenanceBusy) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
        }

        // 1. Storage & Flash Maintenance Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Storage & Flash Maintenance",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Reclaim temporary app caches and trim flash blocks without touching logins or app data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (storage != null) {
                    val progress = (storage.usedPercent / 100f).coerceIn(0f, 1f)
                    val barColor = if (storage.isStorageLow) extraColors.needsBoost else MaterialTheme.colorScheme.primary
                    LinearProgressIndicator(
                        progress = { progress },
                        color = barColor,
                        trackColor = extraColors.surfaceSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f GB free of %.0f GB", storage.availableGb, storage.totalGb),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = "${storage.usedPercent}% used",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (storage.isStorageLow) extraColors.needsBoost else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ioColor = if (storage.isIoBusy) extraColors.partial else extraColors.optimized
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ioColor)
                            )
                            Text(
                                text = if (storage.isIoBusy) "Storage I/O busy" else "Storage I/O smooth",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        storage.writeSpeedMbPerSec?.let { mbps ->
                            Text(
                                text = String.format(Locale.US, "Write: %.1f MB/s", mbps),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onTrimCaches,
                        enabled = !state.isMaintenanceBusy && !state.isCompiling,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Trim Caches")
                    }
                    OutlinedButton(
                        onClick = onRunFsTrim,
                        enabled = !state.isMaintenanceBusy && !state.isCompiling,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Flash FSTRIM")
                    }
                }
            }
        }

        // 2. Background Battery Tamer Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Background Power Control",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$awakeCount awake",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (awakeCount > 0) extraColors.partial else extraColors.optimized
                    )
                }

                Text(
                    text = "Move non-essential background apps into Sleeping mode so they stop draining idle battery. Your pinned apps and banking/security apps are automatically skipped.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onPutUnusedAppsToSleep,
                    enabled = !state.isMaintenanceBusy && !state.isCompiling && awakeCount > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (awakeCount > 0) "Put $awakeCount App${if (awakeCount == 1) "" else "s"} to Sleep"
                        else "All Non-Pinned Apps Sleeping"
                    )
                }

                Text(
                    text = "Tip: Tap any individual app on the Apps tab to customize its exact sleep level, background data, or reset it to Android default.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3. Background Safety & Thermal Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = extraColors.surfaceSubtle,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Safe Background Optimization",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Batch optimizations now run in a foreground service so locking your screen won't interrupt progress. Battery temperature (${String.format(Locale.US, "%.1f°C", state.batteryTempC)}) is monitored continuously and pauses automatically at 41°C.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}
