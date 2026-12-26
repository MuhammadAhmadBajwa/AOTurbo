package com.aoturbo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aoturbo.app.ui.FilterTab
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.theme.LocalAOTurboColors
import java.util.Locale

@Composable
fun OptimizationHeroCard(
    state: MainUiState,
    onBoostAllUncompiled: () -> Unit,
    onBoostFavorites: () -> Unit,
    onCancelCompilation: () -> Unit,
    onSelectTab: (FilterTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAOTurboColors.current

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isCompiling) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.isThermalPaused) {
                                "Thermal guard — cooling down"
                            } else {
                                "Optimizing ${state.compileIndex} of ${state.compileTotal}"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = state.compileCurrentApp.ifBlank { "Preparing…" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onCancelCompilation) {
                        Text("Stop", color = extraColors.danger)
                    }
                }

                val progress = if (state.compileTotal > 0) {
                    state.compileIndex.toFloat() / state.compileTotal
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Text(
                    text = "Phone temperature: ${String.format(Locale.US, "%.1f°C", state.batteryTempC)} • Auto-pauses if warm",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Calm health summary headline
                val headline = when {
                    state.isScanning -> "Checking your apps…"
                    state.uncompiledUserCount > 0 -> "${state.uncompiledUserCount} app${if (state.uncompiledUserCount == 1) "" else "s"} can run faster"
                    state.apps.isNotEmpty() -> "Your apps are optimized"
                    else -> "Connected locally"
                }

                val subline = when {
                    state.isScanning -> "Reading Android's optimization status on this phone."
                    state.uncompiledUserCount > 0 -> "Recently updated apps run slower until optimized. Tap below to boost them offline."
                    state.apps.isNotEmpty() -> "All eligible user apps are compiled. You can still boost individual apps anytime."
                    else -> "Tap refresh to scan installed apps."
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(text = headline, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = subline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (state.isScanning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                } else if (state.userAppsCount > 0) {
                    // Clean 3-segment horizontal distribution bar
                    SegmentedHealthBar(
                        optimized = state.speedUserCount,
                        partial = state.profileUserCount,
                        needsBoost = state.uncompiledUserCount
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LegendDot(
                            color = extraColors.optimized,
                            label = "${state.speedUserCount} optimized",
                            onClick = { onSelectTab(FilterTab.OPTIMIZED) }
                        )
                        LegendDot(
                            color = extraColors.partial,
                            label = "${state.profileUserCount} partial",
                            onClick = { onSelectTab(FilterTab.ALL_USER) }
                        )
                        LegendDot(
                            color = extraColors.needsBoost,
                            label = "${state.uncompiledUserCount} needs boost",
                            onClick = { onSelectTab(FilterTab.UNCOMPILED) }
                        )
                    }

                    // Primary contextual CTA
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.uncompiledUserCount > 0) {
                            Button(
                                onClick = onBoostAllUncompiled,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text("Boost ${state.uncompiledUserCount} App${if (state.uncompiledUserCount == 1) "" else "s"}")
                            }
                        }
                        if (state.selectedTab == FilterTab.FAVORITES && state.favoritesNeedingBoostCount > 0) {
                            OutlinedButton(
                                onClick = onBoostFavorites,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text("Boost Pinned (${state.favoritesNeedingBoostCount})")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedHealthBar(
    optimized: Int,
    partial: Int,
    needsBoost: Int
) {
    val extraColors = LocalAOTurboColors.current
    val total = (optimized + partial + needsBoost).coerceAtLeast(1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(7.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(extraColors.surfaceSubtle),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (optimized > 0) {
            Box(
                modifier = Modifier
                    .weight(optimized.toFloat() / total)
                    .fillMaxHeight()
                    .background(extraColors.optimized)
            )
        }
        if (partial > 0) {
            Box(
                modifier = Modifier
                    .weight(partial.toFloat() / total)
                    .fillMaxHeight()
                    .background(extraColors.partial)
            )
        }
        if (needsBoost > 0) {
            Box(
                modifier = Modifier
                    .weight(needsBoost.toFloat() / total)
                    .fillMaxHeight()
                    .background(extraColors.needsBoost)
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
