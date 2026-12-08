package com.aegis.applock.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aegis.applock.ui.screens.LockOverlayScreen
import com.aegis.applock.ui.theme.AegisAppLockTheme
import com.aegis.applock.ui.viewmodel.LockViewModel

/**
 * Full-screen hardware-accelerated Lock Overlay Activity.
 * - Enforces WindowManager.LayoutParams.FLAG_SECURE (blocks screenshots and Recents thumbnail leaks)
 * - Uses launchMode="singleInstance" + excludeFromRecents="true" to prevent duplicate stacking
 * - Back press returns cleanly to the device Home launcher instead of leaking the locked app
 */
class LockOverlayActivity : FragmentActivity() {

    private val viewModel: LockViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Prevent screenshots, screen recording, and Android Recent Apps preview snapshots
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        handleIntent(intent)

        // Back button navigates safely to Home launcher rather than dismissing the lock
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    navigateToHomeLauncher()
                }
            }
        )

        setContent {
            AegisAppLockTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                LaunchedEffect(state.isUnlocked) {
                    if (state.isUnlocked) {
                        finish()
                        overridePendingTransition(0, 0)
                    }
                }

                LaunchedEffect(state.targetPackage, state.biometricEnabled) {
                    if (state.biometricEnabled && !state.isRecoveryMode) {
                        triggerBiometricPrompt()
                    }
                }

                LockOverlayScreen(
                    state = state,
                    onDigitClick = viewModel::appendPinDigit,
                    onBackspaceClick = viewModel::backspacePin,
                    onSubmitPin = viewModel::submitCurrentPin,
                    onPatternComplete = viewModel::submitPattern,
                    onRequestBiometric = ::triggerBiometricPrompt,
                    onSwitchAuthDisplay = viewModel::switchAuthDisplay,
                    onToggleRecoveryMode = viewModel::toggleRecoveryMode,
                    onRecoveryAnswerChange = viewModel::updateRecoveryAnswer,
                    onVerifyRecoveryAnswer = viewModel::verifyRecoveryAnswer,
                    onNewRecoveryPinChange = viewModel::updateNewRecoveryPin,
                    onCompletePinRecovery = viewModel::completePinRecovery
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val pkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        viewModel.setTargetPackage(pkg)
    }

    private fun triggerBiometricPrompt() {
        val biometricManager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        if (biometricManager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    viewModel.onBiometricSuccess()
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Protected App")
            .setSubtitle(viewModel.uiState.value.targetAppLabel)
            .setNegativeButtonText("Use PIN / Pattern")
            .setAllowedAuthenticators(authenticators)
            .build()

        prompt.authenticate(promptInfo)
    }

    private fun navigateToHomeLauncher() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
    }
}
