package com.aegis.applock.ui.viewmodel

import android.app.Application
import android.content.pm.PackageManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aegis.applock.AppLockApplication
import com.aegis.applock.domain.model.AuthMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LockUiState(
    val targetPackage: String = "",
    val targetAppLabel: String = "Protected App",
    val authMethod: AuthMethod = AuthMethod.PIN,
    val biometricEnabled: Boolean = true,
    val enteredPin: String = "",
    val errorMessage: String? = null,
    val isUnlocked: Boolean = false,
    val isRecoveryMode: Boolean = false,
    val securityQuestion: String? = null,
    val recoveryAnswerInput: String = "",
    val newRecoveryPinInput: String = "",
    val recoveryVerified: Boolean = false
)

class LockViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AppLockApplication
    private val container = app.container
    private val repo = container.appLockRepository

    private val _uiState = MutableStateFlow(
        LockUiState(
            authMethod = repo.getAuthMethod(),
            biometricEnabled = repo.isBiometricEnabled(),
            securityQuestion = repo.getSecurityQuestionPrompt()
        )
    )
    val uiState: StateFlow<LockUiState> = _uiState.asStateFlow()

    fun setTargetPackage(packageName: String) {
        val label = runCatching {
            val pm = app.packageManager
            val info = pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            pm.getApplicationLabel(info).toString()
        }.getOrElse {
            runCatching {
                @Suppress("DEPRECATION")
                val info = app.packageManager.getApplicationInfo(packageName, 0)
                app.packageManager.getApplicationLabel(info).toString()
            }.getOrDefault(packageName)
        }

        _uiState.update {
            it.copy(
                targetPackage = packageName,
                targetAppLabel = label,
                authMethod = repo.getAuthMethod(),
                biometricEnabled = repo.isBiometricEnabled(),
                enteredPin = "",
                errorMessage = null,
                isUnlocked = false,
                isRecoveryMode = false,
                securityQuestion = repo.getSecurityQuestionPrompt(),
                recoveryAnswerInput = "",
                newRecoveryPinInput = "",
                recoveryVerified = false
            )
        }
    }

    fun appendPinDigit(digit: Char) {
        val current = _uiState.value.enteredPin
        if (current.length >= 6) return
        val updated = current + digit
        _uiState.update { it.copy(enteredPin = updated, errorMessage = null) }

        if (updated.length in 4..6) {
            val matched = container.verifyCredential.verifyPinAndUnlock(
                pinChars = updated.toCharArray(),
                targetPackage = _uiState.value.targetPackage
            )
            if (matched) {
                _uiState.update { it.copy(enteredPin = "", isUnlocked = true, errorMessage = null) }
            } else if (updated.length == 6) {
                _uiState.update { it.copy(enteredPin = "", errorMessage = "Incorrect PIN. Try again.") }
            }
        }
    }

    fun submitCurrentPin() {
        val current = _uiState.value.enteredPin
        if (current.length < 4) {
            _uiState.update { it.copy(errorMessage = "Enter at least 4 digits.") }
            return
        }
        val matched = container.verifyCredential.verifyPinAndUnlock(
            pinChars = current.toCharArray(),
            targetPackage = _uiState.value.targetPackage
        )
        if (matched) {
            _uiState.update { it.copy(enteredPin = "", isUnlocked = true, errorMessage = null) }
        } else {
            _uiState.update { it.copy(enteredPin = "", errorMessage = "Incorrect PIN. Try again.") }
        }
    }

    fun backspacePin() {
        _uiState.update {
            it.copy(
                enteredPin = it.enteredPin.dropLast(1),
                errorMessage = null
            )
        }
    }

    fun submitPattern(nodes: List<Int>) {
        if (nodes.size < 4) {
            _uiState.update { it.copy(errorMessage = "Connect at least 4 dots.") }
            return
        }
        val matched = container.verifyCredential.verifyPatternAndUnlock(
            nodes = nodes,
            targetPackage = _uiState.value.targetPackage
        )
        if (matched) {
            _uiState.update { it.copy(isUnlocked = true, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "Incorrect pattern. Try again.") }
        }
    }

    fun onBiometricSuccess() {
        val target = _uiState.value.targetPackage
        if (target.isNotEmpty()) {
            container.sessionManager.markUnlocked(target)
        }
        _uiState.update { it.copy(isUnlocked = true, errorMessage = null) }
    }

    fun switchAuthDisplay(method: AuthMethod) {
        _uiState.update { it.copy(authMethod = method, enteredPin = "", errorMessage = null) }
    }

    fun toggleRecoveryMode(enabled: Boolean) {
        _uiState.update {
            it.copy(
                isRecoveryMode = enabled,
                errorMessage = null,
                recoveryAnswerInput = "",
                newRecoveryPinInput = "",
                recoveryVerified = false
            )
        }
    }

    fun updateRecoveryAnswer(answer: String) {
        _uiState.update { it.copy(recoveryAnswerInput = answer, errorMessage = null) }
    }

    fun updateNewRecoveryPin(pin: String) {
        if (pin.length <= 6 && pin.all { it.isDigit() }) {
            _uiState.update { it.copy(newRecoveryPinInput = pin, errorMessage = null) }
        }
    }

    fun verifyRecoveryAnswer() {
        val answer = _uiState.value.recoveryAnswerInput
        if (answer.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your recovery answer.") }
            return
        }
        val matched = repo.verifySecurityAnswer(answer.toCharArray())
        if (matched) {
            _uiState.update { it.copy(recoveryVerified = true, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "Security answer does not match.") }
        }
    }

    fun completePinRecovery() {
        val newPin = _uiState.value.newRecoveryPinInput
        if (newPin.length !in 4..6) {
            _uiState.update { it.copy(errorMessage = "Choose a 4 to 6 digit PIN.") }
            return
        }
        viewModelScope.launch {
            repo.savePin(newPin.toCharArray())
            repo.setAuthMethod(AuthMethod.PIN)
            val target = _uiState.value.targetPackage
            if (target.isNotEmpty()) {
                container.sessionManager.markUnlocked(target)
            }
            _uiState.update {
                it.copy(
                    isRecoveryMode = false,
                    recoveryVerified = false,
                    isUnlocked = true,
                    errorMessage = null
                )
            }
        }
    }
}
