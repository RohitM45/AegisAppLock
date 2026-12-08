package com.aegis.applock.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.aegis.applock.domain.model.AuthMethod
import com.aegis.applock.ui.components.AppIconImage
import com.aegis.applock.ui.components.PatternLockCanvas
import com.aegis.applock.ui.components.PinPadView
import com.aegis.applock.ui.viewmodel.LockUiState

@Composable
fun LockOverlayScreen(
    state: LockUiState,
    onDigitClick: (Char) -> Unit,
    onBackspaceClick: () -> Unit,
    onSubmitPin: () -> Unit,
    onPatternComplete: (List<Int>) -> Unit,
    onRequestBiometric: () -> Unit,
    onSwitchAuthDisplay: (AuthMethod) -> Unit,
    onToggleRecoveryMode: (Boolean) -> Unit,
    onRecoveryAnswerChange: (String) -> Unit,
    onVerifyRecoveryAnswer: () -> Unit,
    onNewRecoveryPinChange: (String) -> Unit,
    onCompletePinRecovery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header showing protected app context
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (state.targetPackage.isNotEmpty()) {
                AppIconImage(
                    packageName = state.targetPackage,
                    contentDescription = state.targetAppLabel,
                    size = 56.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = state.targetAppLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (state.isRecoveryMode) "Offline Security Recovery" else "Locked by Aegis AppLock",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            state.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        // Center Input Surface: Recovery Flow vs PIN vs Pattern
        if (state.isRecoveryMode) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = state.securityQuestion ?: "No local security question configured.",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!state.recoveryVerified) {
                    OutlinedTextField(
                        value = state.recoveryAnswerInput,
                        onValueChange = onRecoveryAnswerChange,
                        label = { Text("Security Answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = onVerifyRecoveryAnswer,
                        enabled = state.securityQuestion != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Verify Local Answer")
                    }
                } else {
                    OutlinedTextField(
                        value = state.newRecoveryPinInput,
                        onValueChange = onNewRecoveryPinChange,
                        label = { Text("New 4-to-6 Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = onCompletePinRecovery,
                        enabled = state.newRecoveryPinInput.length in 4..6,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reset PIN & Unlock")
                    }
                }
            }
        } else if (state.authMethod == AuthMethod.PIN) {
            PinPadView(
                enteredLength = state.enteredPin.length,
                showBiometricButton = state.biometricEnabled,
                onDigitClick = onDigitClick,
                onBackspaceClick = onBackspaceClick,
                onSubmitClick = onSubmitPin,
                onBiometricClick = onRequestBiometric
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PatternLockCanvas(
                    isError = state.errorMessage != null,
                    onPatternComplete = onPatternComplete,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (state.biometricEnabled) {
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedButton(onClick = onRequestBiometric) {
                        Text("Use Fingerprint / Face")
                    }
                }
            }
        }

        // Bottom recovery & method switch actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { onToggleRecoveryMode(!state.isRecoveryMode) }) {
                Text(if (state.isRecoveryMode) "Back to Lock" else "Forgot PIN?")
            }
            if (!state.isRecoveryMode) {
                TextButton(
                    onClick = {
                        val next = if (state.authMethod == AuthMethod.PIN) AuthMethod.PATTERN else AuthMethod.PIN
                        onSwitchAuthDisplay(next)
                    }
                ) {
                    Text(if (state.authMethod == AuthMethod.PIN) "Use Pattern" else "Use PIN")
                }
            }
        }
    }
}
