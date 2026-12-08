package com.aegis.applock.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aegis.applock.domain.model.PermissionState
import com.aegis.applock.service.PermissionChecker

@Composable
fun OnboardingScreen(
    permissions: PermissionState,
    isCredentialConfigured: Boolean,
    onSaveInitialPin: (String, String, String) -> Unit,
    onContinueToApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var pinInput by remember { mutableStateOf("") }
    var questionInput by remember { mutableStateOf("What was the name of your first school?") }
    var answerInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Offline Privacy Setup",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Aegis AppLock runs 100% locally with zero internet permission. Grant the four system protections below so locks trigger in under 50ms.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        PermissionStepCard(
            stepNumber = "1",
            title = "Usage Access (PACKAGE_USAGE_STATS)",
            description = "Used as a zero-polling fallback during split-screen and multi-window transitions.",
            icon = Icons.Rounded.QueryStats,
            granted = permissions.usageStatsGranted,
            onGrantClick = { context.startActivity(PermissionChecker.usageAccessIntent()) }
        )

        PermissionStepCard(
            stepNumber = "2",
            title = "Display Over Other Apps",
            description = "Allows LockOverlayActivity to cover protected apps before screen content renders.",
            icon = Icons.Rounded.Layers,
            granted = permissions.overlayGranted,
            onGrantClick = { context.startActivity(PermissionChecker.overlaySettingsIntent(context)) }
        )

        PermissionStepCard(
            stepNumber = "3",
            title = "Accessibility Interception Service",
            description = "Listens strictly to window state changes. Zero screen text or keystrokes are ever read.",
            icon = Icons.Rounded.AccessibilityNew,
            granted = permissions.accessibilityGranted,
            onGrantClick = { context.startActivity(PermissionChecker.accessibilitySettingsIntent()) }
        )

        PermissionStepCard(
            stepNumber = "4",
            title = "Battery Optimization Exemption",
            description = "Prevents aggressive OEM background killers from stopping protection.",
            icon = Icons.Rounded.BatteryChargingFull,
            granted = permissions.batteryOptimizationIgnored,
            onGrantClick = { context.startActivity(PermissionChecker.batteryOptimizationIntent(context)) }
        )

        if (!isCredentialConfigured) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create Master PIN & Local Recovery",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinInput = it },
                        label = { Text("4-to-6 Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        label = { Text("Offline Security Question") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = { answerInput = it },
                        label = { Text("Recovery Answer (Hashed with PBKDF2)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onSaveInitialPin(pinInput, questionInput, answerInput) },
                        enabled = pinInput.length in 4..6 && questionInput.isNotBlank() && answerInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Encrypted Vault")
                    }
                }
            }
        }

        Button(
            onClick = onContinueToApps,
            enabled = isCredentialConfigured,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                if (permissions.allCoreGranted) "Open Protected Apps"
                else "Continue to App Lock List"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun PermissionStepCard(
    stepNumber: String,
    title: String,
    description: String,
    icon: ImageVector,
    granted: Boolean,
    onGrantClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNumber. $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!granted) {
                OutlinedButton(onClick = onGrantClick) {
                    Text("Grant")
                }
            } else {
                Text(
                    text = "Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}
