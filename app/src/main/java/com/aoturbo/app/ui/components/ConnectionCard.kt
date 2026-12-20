package com.aoturbo.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoturbo.app.R
import com.aoturbo.app.ui.ConnectionState
import com.aoturbo.app.ui.MainUiState

@Composable
fun ConnectionCard(
    state: MainUiState,
    showPairing: Boolean,
    onTogglePairing: () -> Unit,
    pairPort: String,
    onPairPortChange: (String) -> Unit,
    pairCode: String,
    onPairCodeChange: (String) -> Unit,
    manualPort: String,
    onManualPortChange: (String) -> Unit,
    onAutoConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onPair: () -> Unit,
    onManualConnect: () -> Unit,
    onPairViaNotification: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.connectionState == ConnectionState.CONNECTED) {
                    OutlinedButton(onClick = onDisconnect, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.action_disconnect))
                    }
                } else {
                    Button(
                        onClick = onAutoConnect,
                        enabled = state.connectionState == ConnectionState.DISCONNECTED,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.action_auto_connect))
                    }
                }
                OutlinedButton(onClick = onTogglePairing) {
                    Text(
                        stringResource(
                            if (showPairing) R.string.action_hide_pair else R.string.action_pair_or_port
                        )
                    )
                }
            }

            if (showPairing) {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onPairViaNotification,
                    enabled = state.connectionState == ConnectionState.DISCONNECTED,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.action_pair_via_notification))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.hint_pair_notification),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pairPort,
                        onValueChange = onPairPortChange,
                        label = { Text("Pair Port", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = pairCode,
                        onValueChange = onPairCodeChange,
                        label = { Text("6-Digit Code", fontSize = 11.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onPair,
                        enabled = state.connectionState == ConnectionState.DISCONNECTED
                    ) {
                        Text("Pair")
                    }
                }

                Spacer(Modifier.height(6.dp))
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = manualPort,
                        onValueChange = onManualPortChange,
                        label = { Text("Connect Port or IP:Port", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onManualConnect,
                        enabled = state.connectionState == ConnectionState.DISCONNECTED
                    ) {
                        Text("Connect")
                    }
                }
            }
        }
    }
}
