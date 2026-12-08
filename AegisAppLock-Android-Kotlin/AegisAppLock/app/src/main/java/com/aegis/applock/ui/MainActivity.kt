package com.aegis.applock.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aegis.applock.ui.screens.AppSelectionScreen
import com.aegis.applock.ui.screens.OnboardingScreen
import com.aegis.applock.ui.screens.SecuritySettingsScreen
import com.aegis.applock.ui.theme.AegisAppLockTheme
import com.aegis.applock.ui.viewmodel.MainViewModel

private enum class MainDestination(val label: String) {
    APPS("Apps"),
    SECURITY("Security"),
    SETUP("Permissions")
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            AegisAppLockTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                var destination by remember(state.isCredentialConfigured, state.permissions.allCoreGranted) {
                    mutableStateOf(
                        if (!state.isCredentialConfigured || !state.permissions.allCoreGranted) {
                            MainDestination.SETUP
                        } else {
                            MainDestination.APPS
                        }
                    )
                }

                Scaffold(
                    bottomBar = {
                        if (state.isCredentialConfigured) {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = destination == MainDestination.APPS,
                                    onClick = { destination = MainDestination.APPS },
                                    icon = { Icon(Icons.Rounded.Apps, contentDescription = null) },
                                    label = { Text("Apps") }
                                )
                                NavigationBarItem(
                                    selected = destination == MainDestination.SECURITY,
                                    onClick = { destination = MainDestination.SECURITY },
                                    icon = { Icon(Icons.Rounded.Security, contentDescription = null) },
                                    label = { Text("Security") }
                                )
                                NavigationBarItem(
                                    selected = destination == MainDestination.SETUP,
                                    onClick = { destination = MainDestination.SETUP },
                                    icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null) },
                                    label = { Text("Permissions") }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    when (destination) {
                        MainDestination.SETUP -> OnboardingScreen(
                            permissions = state.permissions,
                            isCredentialConfigured = state.isCredentialConfigured,
                            onSaveInitialPin = { pin, question, answer ->
                                viewModel.configurePin(pin)
                                viewModel.configureSecurityQuestion(question, answer)
                            },
                            onContinueToApps = { destination = MainDestination.APPS },
                            modifier = Modifier.padding(innerPadding)
                        )
                        MainDestination.APPS -> AppSelectionScreen(
                            isLoading = state.isLoadingApps,
                            searchQuery = state.searchQuery,
                            activeFilter = state.activeFilter,
                            apps = state.apps,
                            lockedCount = state.lockedCount,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            onFilterChange = viewModel::onFilterChange,
                            onToggleLock = viewModel::togglePackageLock,
                            modifier = Modifier.padding(innerPadding)
                        )
                        MainDestination.SECURITY -> SecuritySettingsScreen(
                            authMethod = state.authMethod,
                            biometricEnabled = state.biometricEnabled,
                            relockPolicy = state.relockPolicy,
                            isDeviceAdminActive = state.isDeviceAdminActive,
                            securityQuestionPrompt = state.securityQuestionPrompt,
                            onAuthMethodChange = viewModel::setAuthMethod,
                            onBiometricToggle = viewModel::setBiometricEnabled,
                            onRelockPolicyChange = viewModel::setRelockPolicy,
                            onPinUpdated = viewModel::configurePin,
                            onPatternUpdated = viewModel::configurePattern,
                            onSecurityQuestionUpdated = viewModel::configureSecurityQuestion,
                            onRefreshSystemStates = viewModel::refreshSystemStates,
                            onOpenPermissionsWizard = { destination = MainDestination.SETUP },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSystemStates()
    }
}
