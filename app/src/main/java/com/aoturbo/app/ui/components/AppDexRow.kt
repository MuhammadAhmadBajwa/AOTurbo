package com.aoturbo.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.AppDexInfo
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.domain.model.CompileStatus
import com.aoturbo.app.ui.theme.FavoriteGold
import com.aoturbo.app.ui.theme.ShieldBlue
import com.aoturbo.app.ui.theme.StatusProfileAmber
import com.aoturbo.app.ui.theme.StatusQuickenOrange
import com.aoturbo.app.ui.theme.StatusSpeedGreen
import com.aoturbo.app.ui.theme.StatusUnknownSlate
import com.aoturbo.app.ui.theme.StatusVerifyRed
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
    onToggleFavorite: () -> Unit,
    onCompile: () -> Unit
) {
    val badgeColor = when (app.status) {
        CompileStatus.VERIFY -> StatusVerifyRed
        CompileStatus.QUICKEN -> StatusQuickenOrange
        CompileStatus.SPEED_PROFILE -> StatusProfileAmber
        CompileStatus.SPEED -> StatusSpeedGreen
        else -> StatusUnknownSlate
    }

    val updatedText = remember(app.lastUpdateTimeMs) {
        if (app.lastUpdateTimeMs <= 0L) "" else {
            val fmt = SimpleDateFormat("MMM dd, HH:mm", Locale.US)
            "Updated: ${fmt.format(Date(app.lastUpdateTimeMs))}"
        }
    }

    val locked = protectSensitiveApps && app.isProtected
    val alreadyOptimal = when (targetMode) {
        CompileMode.SPEED -> app.status == CompileStatus.SPEED
        CompileMode.SPEED_PROFILE -> app.status == CompileStatus.SPEED || app.status == CompileStatus.SPEED_PROFILE
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = stringResource(R.string.cd_toggle_favorite),
                    tint = if (app.isFavorite) FavoriteGold else Color.Gray.copy(alpha = 0.35f)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = app.appName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.isProtected) {
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "SHIELDED",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = ShieldBlue,
                            modifier = Modifier
                                .background(ShieldBlue.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = app.packageName,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.rawStatus,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier
                            .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    if (updatedText.isNotEmpty()) {
                        Text(
                            text = updatedText,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.width(6.dp))

            when {
                locked -> {
                    Button(
                        onClick = onCompile,
                        enabled = false,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                    ) {
                        Text("Locked", fontSize = 12.sp)
                    }
                }
                alreadyOptimal -> {
                    OutlinedButton(
                        onClick = onCompile,
                        enabled = isConnected && !isCompiling
                    ) {
                        Text("✓ Re-compile", fontSize = 11.sp, color = StatusSpeedGreen)
                    }
                }
                else -> {
                    Button(
                        onClick = onCompile,
                        enabled = isConnected && !isCompiling
                    ) {
                        Text("Compile", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
