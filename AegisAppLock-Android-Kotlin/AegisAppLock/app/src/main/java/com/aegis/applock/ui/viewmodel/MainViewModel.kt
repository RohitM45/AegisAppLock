package com.aegis.applock.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aegis.applock.AppLockApplication
import com.aegis.applock.domain.model.AuthMethod
import com.aegis.applock.domain.model.InstalledApp
import com.aegis.applock.domain.model.PermissionState
import com.aegis.applock.domain.model.RelockPolicy
import com.aegis.applock.service.PermissionChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppFilter {
    ALL,
    LOCKED,
    UNLOCKED
}

data class MainUiState(
    val isLoadingApps: Boolean = true,
    val searchQuery: String = "",
    val activeFilter: AppFilter = AppFilter.ALL,
    val apps: List<InstalledApp> = emptyList(),
    val lockedCount: Int = 0,
    val permissions: PermissionState = PermissionState(),
    val isDeviceAdminActive: Boolean = false,
    val isCredentialConfigured: Boolean = false,
    val authMethod: AuthMethod = AuthMethod.PIN,
    val biometricEnabled: Boolean = true,
    val relockPolicy: RelockPolicy = RelockPolicy.IMMEDIATELY,
    val securityQuestionPrompt: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AppLockApplication
    private val container = app.container
    private val repo = container.appLockRepository

    private val _rawApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _isLoading = MutableStateFlow(true)
    private val _searchQuery = MutableStateFlow("")
    private val _filter = MutableStateFlow(AppFilter.ALL)
    private val _permissions = MutableStateFlow(PermissionChecker.inspect(application))
    private val _deviceAdminActive = MutableStateFlow(PermissionChecker.isDeviceAdminActive(application))
    private val _securityQuestionPrompt = MutableStateFlow(repo.getSecurityQuestionPrompt())

    private val filteredAppsFlow = combine(
        _rawApps,
        repo.lockedPackagesFlow,
        _searchQuery,
        _filter
    ) { rawApps, lockedSet, query, filter ->
        val merged = rawApps.map { it.copy(isLocked = it.packageName in lockedSet) }
        val normalizedQuery = query.trim().lowercase()
        merged.filter { item ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                item.label.lowercase().contains(normalizedQuery) ||
                item.packageName.lowercase().contains(normalizedQuery)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.LOCKED -> item.isLocked
                AppFilter.UNLOCKED -> !item.isLocked
            }
            matchesQuery && matchesFilter
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        _isLoading,
        _searchQuery,
        _filter,
        filteredAppsFlow,
        repo.lockedPackagesFlow,
        _permissions,
        _deviceAdminActive,
        repo.isCredentialConfiguredFlow,
        repo.authMethodFlow,
        repo.biometricEnabledFlow,
        repo.relockPolicyFlow,
        _securityQuestionPrompt
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        MainUiState(
            isLoadingApps = values[0] as Boolean,
            searchQuery = values[1] as String,
            activeFilter = values[2] as AppFilter,
            apps = values[3] as List<InstalledApp>,
            lockedCount = (values[4] as Set<String>).size,
            permissions = values[5] as PermissionState,
            isDeviceAdminActive = values[6] as Boolean,
            isCredentialConfigured = values[7] as Boolean,
            authMethod = values[8] as AuthMethod,
            biometricEnabled = values[9] as Boolean,
            relockPolicy = values[10] as RelockPolicy,
            securityQuestionPrompt = values[11] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        refreshApps()
        refreshSystemStates()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _isLoading.value = true
            _rawApps.value = container.observeInstalledApps.loadMergedApps()
            _isLoading.value = false
        }
    }

    fun refreshSystemStates() {
        _permissions.value = PermissionChecker.inspect(app)
        _deviceAdminActive.value = PermissionChecker.isDeviceAdminActive(app)
        _securityQuestionPrompt.value = repo.getSecurityQuestionPrompt()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChange(filter: AppFilter) {
        _filter.value = filter
    }

    fun togglePackageLock(packageName: String, locked: Boolean) {
        viewModelScope.launch {
            repo.setPackageLocked(packageName, locked)
        }
    }

    fun setAuthMethod(method: AuthMethod) {
        viewModelScope.launch {
            repo.setAuthMethod(method)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setBiometricEnabled(enabled)
        }
    }

    fun setRelockPolicy(policy: RelockPolicy) {
        viewModelScope.launch {
            repo.setRelockPolicy(policy)
        }
    }

    fun configurePin(pin: String) {
        if (pin.length !in 4..6) return
        viewModelScope.launch {
            repo.savePin(pin.toCharArray())
        }
    }

    fun configurePattern(nodes: List<Int>) {
        if (nodes.size < 4) return
        viewModelScope.launch {
            repo.savePattern(nodes)
        }
    }

    fun configureSecurityQuestion(prompt: String, answer: String) {
        if (prompt.isBlank() || answer.isBlank()) return
        viewModelScope.launch {
            repo.saveSecurityRecovery(prompt.trim(), answer.toCharArray())
            _securityQuestionPrompt.value = prompt.trim()
        }
    }
}
