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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoturbo.app.R
import com.aoturbo.app.domain.model.CompileMode
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.theme.ShieldBlue
import com.aoturbo.app.ui.theme.StatusProfileAmber
import com.aoturbo.app.ui.theme.StatusSpeedGreen
import com.aoturbo.app.ui.theme.StatusVerifyRed

@Composable
fun SummaryBar(state: MainUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        StatChip("Uncompiled", state.uncompiledUserCount, StatusVerifyRed)
        StatChip("Profile", state.profileUserCount, StatusProfileAmber)
        StatChip("Full Speed", state.speedUserCount, StatusSpeedGreen)
        StatChip("Shielded", state.protectedCount, ShieldBlue)
    }
}

@Composable
private fun StatChip(label: String, value: Int, color: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(value.toString(), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = color)
        Text(label, fontSize = 10.sp, color = color)
    }
}

@Composable
fun CompileControlsRow(
    state: MainUiState,
    onModeChange: (CompileMode) -> Unit,
    onSecondaryChange: (Boolean) -> Unit,
    onProtectChange: (Boolean) -> Unit,
    onCompileUncompiled: () -> Unit,
    onCompileFavorites: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onCompileUncompiled,
                enabled = !state.isCompiling && state.uncompiledUserCount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Compile Uncompiled (${state.uncompiledUserCount})", fontSize = 12.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = onCompileFavorites,
                enabled = !state.isCompiling && state.favoritesCount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Compile Favorites", fontSize = 12.sp, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = state.compileMode == CompileMode.SPEED,
                    onClick = { onModeChange(CompileMode.SPEED) },
                    label = { Text("speed", fontSize = 11.sp) }
                )
                Spacer(Modifier.width(4.dp))
                FilterChip(
                    selected = state.compileMode == CompileMode.SPEED_PROFILE,
                    onClick = { onModeChange(CompileMode.SPEED_PROFILE) },
                    label = { Text("profile", fontSize = 11.sp) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.includeSecondaryDex, onCheckedChange = onSecondaryChange)
                Text("2nd DEX", fontSize = 11.sp)
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = stringResource(R.string.cd_protection_shield),
                    tint = ShieldBlue
                )
                Switch(checked = state.protectSensitiveApps, onCheckedChange = onProtectChange)
            }
        }
    }
}
