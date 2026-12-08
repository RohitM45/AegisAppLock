package com.aegis.applock.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aegis.applock.domain.model.AuthMethod
import com.aegis.applock.domain.model.RelockPolicy
import com.aegis.applock.service.PermissionChecker
import com.aegis.applock.ui.components.PatternLockCanvas

@Composable
fun SecuritySettingsScreen(
    authMethod: AuthMethod,
    biometricEnabled: Boolean,
    relockPolicy: RelockPolicy,
    isDeviceAdminActive: Boolean,
    securityQuestionPrompt: String?,
    onAuthMethodChange: (AuthMethod) -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onRelockPolicyChange: (RelockPolicy) -> Unit,
    onPinUpdated: (String) -> Unit,
    onPatternUpdated: (List<Int>) -> Unit,
    onSecurityQuestionUpdated: (String, String) -> Unit,
    onRefreshSystemStates: () -> Unit,
    onOpenPermissionsWizard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var newPin by remember { mutableStateOf("") }
    var showPatternEditor by remember { mutableStateOf(false) }
    var questionPrompt by remember { mutableStateOf(securityQuestionPrompt ?: "What city were you born in?") }
    var questionAnswer by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Security & Anti-Tamper",
            style = MaterialTheme.typography.headlineMedium
        )

        // Authentication Method Selection
        SettingsSection(title = "Primary Unlock Method") {
            AuthMethod.entries.forEach { method ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onAuthMethodChange(method) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = authMethod == method,
                        onClick = { onAuthMethodChange(method) }
                    )
                    Text(
                        text = if (method == AuthMethod.PIN) "4-to-6 Digit PIN" else "3x3 Gesture Pattern",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Biometric Unlock", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Fingerprint or Face via AndroidX BiometricPrompt",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = biometricEnabled, onCheckedChange = onBiometricToggle)
            }
        }

        // Update PIN or Pattern
        SettingsSection(title = "Update Credentials") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("New PIN (4-6 digits)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onPinUpdated(newPin)
                        newPin = ""
                    },
                    enabled = newPin.length in 4..6,
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text("Save")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { showPatternEditor = !showPatternEditor },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showPatternEditor) "Hide Pattern Pad" else "Set New Gesture Pattern")
            }

            if (showPatternEditor) {
                Text(
                    text = "Draw a pattern connecting at least 4 nodes:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
                PatternLockCanvas(
                    onPatternComplete = { nodes ->
                        if (nodes.size >= 4) {
                            onPatternUpdated(nodes)
                            showPatternEditor = false
                        }
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }

        // Session Relock Policy
        SettingsSection(title = "Session Relock Policy") {
            RelockPolicy.entries.forEach { policy ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRelockPolicyChange(policy) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = relockPolicy == policy,
                        onClick = { onRelockPolicyChange(policy) }
                    )
                    Text(policy.label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Anti-Tamper Device Admin
        SettingsSection(title = "Anti-Tamper Uninstall Protection") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Device Administrator Lock", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Blocks unauthorized app uninstallation from OS Settings.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isDeviceAdminActive,
                    onCheckedChange = { enable ->
                        if (enable) {
                            context.startActivity(PermissionChecker.activateDeviceAdminIntent(context))
                        } else {
                            PermissionChecker.deactivateDeviceAdmin(context)
                            onRefreshSystemStates()
                        }
                    }
                )
            }
        }

        // Local Offline Security Question
        SettingsSection(title = "Offline Recovery Question") {
            OutlinedTextField(
                value = questionPrompt,
                onValueChange = { questionPrompt = it },
                label = { Text("Security Question") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = questionAnswer,
                onValueChange = { questionAnswer = it },
                label = { Text("Answer (Salted PBKDF2 Hash)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
            Button(
                onClick = {
                    onSecurityQuestionUpdated(questionPrompt, questionAnswer)
                    questionAnswer = ""
                },
                enabled = questionPrompt.isNotBlank() && questionAnswer.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Text("Save Recovery Question")
            }
        }

        OutlinedButton(
            onClick = onOpenPermissionsWizard,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Review System Permissions Wizard")
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 10.dp)
            )
            content()
        }
    }
}
