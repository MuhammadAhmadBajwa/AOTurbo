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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aoturbo.app.R
import com.aoturbo.app.ui.ConnectionState
import com.aoturbo.app.ui.MainUiState
import com.aoturbo.app.ui.theme.LocalAOTurboColors

@Composable
fun OnboardingSetupView(
    state: MainUiState,
    pairPort: String,
    onPairPortChange: (String) -> Unit,
    pairCode: String,
    onPairCodeChange: (String) -> Unit,
    manualPort: String,
    onManualPortChange: (String) -> Unit,
    onOpenDevOptions: () -> Unit,
    onPairViaNotification: () -> Unit,
    onManualPair: () -> Unit,
    onAutoConnect: () -> Unit,
    onManualConnect: () -> Unit,
    onOpenOfflineInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalAOTurboColors.current
    val scrollState = rememberScrollState()
    var showDevOptionsTip by remember { mutableStateOf(false) }
    var showManualPair by remember { mutableStateOf(false) }
    var showManualConnect by remember { mutableStateOf(false) }
    val isBusy = state.connectionState == ConnectionState.CONNECTING ||
        state.connectionState == ConnectionState.PAIRING

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner.isNotBlank()) {
            scrollState.animateScrollTo(0)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Calm, human-centered hero introduction
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Speed up your apps,\n100% on your phone.",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "When apps update, Android leaves them partially unoptimized until overnight charging. AOTurbo runs Android's built-in optimizer whenever you want—with no root and no internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Offline & Private Assurance Strip (tappable for plain-English details)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = extraColors.surfaceSubtle,
            border = BorderStroke(1.dp, extraColors.border),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenOfflineInfo)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(extraColors.optimized.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = extraColors.optimized,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "100% Offline & Private",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "No servers, no tracking. Banking & security apps are skipped automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Details",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        // Inline feedback banner if user just attempted a connection/pairing
        if (state.statusBanner.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Step 1 — Turn on Wireless debugging
        StepCard(
            stepNumber = "1",
            title = "Turn on Wireless debugging",
            description = "Connect to Wi-Fi, open Developer options, and switch Wireless debugging ON."
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenDevOptions,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(stringResource(R.string.action_open_dev_settings))
                }
                TextButton(onClick = { showDevOptionsTip = !showDevOptionsTip }) {
                    Text(
                        text = if (showDevOptionsTip) "Hide help" else "First time?",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
            AnimatedVisibility(visible = showDevOptionsTip) {
                Text(
                    text = "To unlock Developer options: open Settings → About phone → Software information, then tap \"Build number\" 7 times.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Step 2 — Pair once (Guided Notification flow)
        StepCard(
            stepNumber = "2",
            title = "Pair this phone (once only)",
            description = "Already paired before? Skip straight to Step 3. Otherwise tap below, open \"Pair device with pairing code\", then pull down your notification bar to type the 6-digit code."
        ) {
            OutlinedButton(
                onClick = onPairViaNotification,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.action_pair_via_notification))
            }

            TextButton(
                onClick = { showManualPair = !showManualPair },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = if (showManualPair) "Hide manual pairing" else "Enter code manually",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            AnimatedVisibility(visible = showManualPair) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pairPort,
                            onValueChange = onPairPortChange,
                            label = { Text("Pair port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pairCode,
                            onValueChange = onPairCodeChange,
                            label = { Text("6-digit code") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedButton(
                        onClick = onManualPair,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Pair with Code")
                    }
                }
            }
        }

        // Step 3 — Connect & Scan
        StepCard(
            stepNumber = "3",
            title = "Connect & scan your apps",
            description = "Tap below to connect locally to this phone and check which apps can run faster."
        ) {
            Button(
                onClick = onAutoConnect,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.action_connecting))
                } else {
                    Text(stringResource(R.string.action_connect_phone))
                }
            }

            TextButton(
                onClick = { showManualConnect = !showManualConnect },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = if (showManualConnect) "Hide port entry" else "Auto-connect didn't find it?",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            AnimatedVisibility(visible = showManualConnect) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter the 5-digit port shown under \"IP address & Port\" on the main Wireless debugging screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = manualPort,
                            onValueChange = onManualPortChange,
                            label = { Text("Port or IP:Port") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onManualConnect,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Connect")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun StepCard(
    stepNumber: String,
    title: String,
    description: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val extraColors = LocalAOTurboColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Text(
                        text = stepNumber,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
