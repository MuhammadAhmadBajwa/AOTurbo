package com.aoturbo.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.ui.theme.LocalAOTurboColors
import com.aoturbo.app.ui.theme.SemanticStarGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AppDexRow(
    app: AppDexInfo,
    targetMode: CompileMode,
    isConnected: Boolean,
    isCompiling: Boolean,
    protectSensitiveApps: Boolean,
    onRowClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onCompile: () -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    val locked = protectSensitiveApps && app.isProtected
    val alreadyOptimal = when (targetMode) {
        CompileMode.SPEED -> app.status == CompileStatus.SPEED
        CompileMode.SPEED_PROFILE -> app.status == CompileStatus.SPEED || app.status == CompileStatus.SPEED_PROFILE
    }

    val statusDotColor = when {
        locked -> extraColors.shield
        app.status == CompileStatus.SPEED -> extraColors.optimized
        app.status == CompileStatus.SPEED_PROFILE || app.status == CompileStatus.QUICKEN -> extraColors.partial
        app.status == CompileStatus.VERIFY -> extraColors.needsBoost
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val friendlyStatus = when {
        locked -> "Protected"
        app.status == CompileStatus.SPEED -> "Optimized"
        app.status == CompileStatus.SPEED_PROFILE -> "Partially optimized"
        app.status == CompileStatus.QUICKEN -> "Lightly optimized"
        app.status == CompileStatus.VERIFY -> "Needs boost"
        else -> "System managed"
    }

    val updatedShort = remember(app.lastUpdateTimeMs) {
        if (app.lastUpdateTimeMs <= 0L) "" else {
            SimpleDateFormat("MMM d", Locale.US).format(Date(app.lastUpdateTimeMs))
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onRowClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(
                packageName = app.packageName,
                appName = app.appName,
                size = 40.dp
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                    val subtitle = if (updatedShort.isNotEmpty()) {
                        "$friendlyStatus • $updatedShort"
                    } else {
                        friendlyStatus
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (app.isFavorite) SemanticStarGold
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(Modifier.width(4.dp))

            when {
                locked -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extraColors.shield.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = stringResource(R.string.cd_protection_shield),
                            tint = extraColors.shield,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                alreadyOptimal -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(extraColors.optimized.copy(alpha = 0.12f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Optimized",
                            tint = extraColors.optimized,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                else -> {
                    FilledTonalButton(
                        onClick = onCompile,
                        enabled = isConnected && !isCompiling,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Boost", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
