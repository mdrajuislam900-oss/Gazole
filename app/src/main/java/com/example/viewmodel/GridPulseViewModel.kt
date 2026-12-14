package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccessRole
import com.example.data.AdminTab
import com.example.data.Feeder
import com.example.data.FeederFilter
import com.example.data.FeederRepository
import com.example.data.LoggedInSession
import com.example.data.ManagedUser
import com.example.data.ManagedUserRole
import com.example.data.PinSecurity
import com.example.data.SubstationConfig
import com.example.data.SubstationConstraints
import com.example.data.UiState
import com.example.data.VoltageLevelFilter
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.security.MessageDigest

class GridPulseViewModel(
    private val repository: FeederRepository,
    private val currentUserId: String
) : ViewModel() {

    val configState: StateFlow<UiState<SubstationConfig?>> = repository.observeConfig(currentUserId)
        .map<SubstationConfig?, UiState<SubstationConfig?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing substation config", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to observe substation settings."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val feedersState: StateFlow<UiState<List<Feeder>>> = repository.observeFeeders(currentUserId)
        .map<List<Feeder>, UiState<List<Feeder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing feeders", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load feeder status."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val managedUsersState: StateFlow<UiState<List<ManagedUser>>> =
        repository.observeManagedUsers(currentUserId)
            .map<List<ManagedUser>, UiState<List<ManagedUser>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing managed users", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load user accounts."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _session = MutableStateFlow<LoggedInSession?>(null)
    val session: StateFlow<LoggedInSession?> = _session.asStateFlow()

    private val _adminTab = MutableStateFlow(AdminTab.FEEDERS)
    val adminTab: StateFlow<AdminTab> = _adminTab.asStateFlow()

    private val _selectedFilter = MutableStateFlow(FeederFilter.ALL)
    val selectedFilter: StateFlow<FeederFilter> = _selectedFilter.asStateFlow()

    private val _selectedVoltageFilter = MutableStateFlow(VoltageLevelFilter.ALL)
    val selectedVoltageFilter: StateFlow<VoltageLevelFilter> = _selectedVoltageFilter.asStateFlow()

    private val _selectedSubstationFilter = MutableStateFlow<String?>(null)
    val selectedSubstationFilter: StateFlow<String?> = _selectedSubstationFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastManualRefreshMillis = MutableStateFlow<Long?>(null)
    val lastManualRefreshMillis: StateFlow<Long?> = _lastManualRefreshMillis.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized(currentUserId).onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to initialize substation data."
            }
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun showSnackbar(message: String) {
        _snackbarMessage.value = message
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun setAdminTab(tab: AdminTab) {
        if (_session.value?.role != AccessRole.ADMIN) return
        _adminTab.value = tab
    }

    fun setFilter(filter: FeederFilter) {
        _selectedFilter.value = filter
    }

    fun setVoltageFilter(filter: VoltageLevelFilter) {
        _selectedVoltageFilter.value = filter
    }

    fun setSubstationFilter(substationName: String?) {
        _selectedSubstationFilter.value = substationName?.trim()?.ifEmpty { null }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun clearAllFilters() {
        _selectedFilter.value = FeederFilter.ALL
        _selectedVoltageFilter.value = VoltageLevelFilter.ALL
        _selectedSubstationFilter.value = null
        _searchQuery.value = ""
    }

    /**
     * Strict mandatory login for Admin (gazoleccc), Operator, and Viewer roles.
     * Automatically detects role from Super Admin or Admin-created managed accounts.
     */
    fun login(userIdInput: String, passwordInput: String): Boolean {
        val cleanId = userIdInput.trim()
        val cleanPassword = passwordInput.trim()

        if (cleanId.isEmpty() || cleanPassword.isEmpty()) {
            _loginError.value = INVALID_CREDENTIALS_MESSAGE
            return false
        }

        // 1. Check Super Admin credentials (gazoleccc)
        if (cleanId.equals(SubstationConstraints.SUPER_ADMIN_ID, ignoreCase = true)) {
            val validAdmin = PinSecurity.verifyPin(
                pin = cleanPassword,
                salt = SubstationConstraints.SUPER_ADMIN_SALT,
                expectedHashHex = SubstationConstraints.SUPER_ADMIN_HASH
            )
            if (validAdmin) {
                _loginError.value = null
                clearAllFilters()
                _adminTab.value = AdminTab.FEEDERS
                _session.value = LoggedInSession(
                    role = AccessRole.ADMIN,
                    loginId = SubstationConstraints.SUPER_ADMIN_ID,
                    displayName = "Super Admin"
                )
                return true
            } else {
                _loginError.value = INVALID_CREDENTIALS_MESSAGE
                return false
            }
        }

        // 2. Check Admin-created managed users (Operators & Viewers)
        val usersUiState = managedUsersState.value
        if (usersUiState is UiState.Loading) {
            _loginError.value = "Syncing user directory. Please try again in a moment."
            return false
        }
        val accounts = (usersUiState as? UiState.Success)?.data.orEmpty()
        val matched = accounts.firstOrNull { account ->
            account.loginId.equals(cleanId, ignoreCase = true) &&
                constantTimeEquals(account.password, cleanPassword)
        }

        if (matched == null) {
            _loginError.value = INVALID_CREDENTIALS_MESSAGE
            return false
        }

        val resolvedRole = when (matched.parsedRole()) {
            ManagedUserRole.OPERATOR -> AccessRole.OPERATOR
            ManagedUserRole.VIEWER -> AccessRole.VIEWER
        }

        _loginError.value = null
        clearAllFilters()
        _adminTab.value = AdminTab.FEEDERS
        _session.value = LoggedInSession(
            role = resolvedRole,
            loginId = matched.loginId,
            displayName = matched.displayName
        )
        return true
    }

    fun logout() {
        _loginError.value = null
        clearAllFilters()
        _adminTab.value = AdminTab.FEEDERS
        _session.value = null
    }

    fun refreshStatus() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val result = repository.refreshFromServer(currentUserId)
            _isRefreshing.value = false
            result.onSuccess { count ->
                _lastManualRefreshMillis.value = System.currentTimeMillis()
                _snackbarMessage.value = "Live status synced ($count feeders)"
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Unable to refresh status."
            }
        }
    }

    private fun canManageFeeders(): Boolean {
        val role = _session.value?.role
        return role == AccessRole.ADMIN || role == AccessRole.OPERATOR
    }

    private fun isSuperAdmin(): Boolean = _session.value?.role == AccessRole.ADMIN

    // --- FEEDER MANAGEMENT (ADMIN & OPERATOR ONLY) ---

    fun toggleFeederPower(
        feeder: Feeder,
        newPowerOn: Boolean,
        outageReason: String = "",
        estimatedRestoration: String = ""
    ) {
        if (!canManageFeeders()) {
            _snackbarMessage.value = "Read-only Viewer mode cannot modify feeder status."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.toggleFeederPower(
                userId = currentUserId,
                feederId = feeder.id,
                powerOn = newPowerOn,
                rawOutageReason = outageReason,
                rawEstimatedRestoration = estimatedRestoration
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = if (newPowerOn) {
                    "${feeder.name} marked ON (Power Available)"
                } else {
                    "${feeder.name} marked OFF (Shutdown)"
                }
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to update feeder status."
            }
        }
    }

    fun addFeeder(
        name: String,
        code: String,
        area: String,
        substationName: String,
        powerOn: Boolean,
        outageReason: String,
        estimatedRestoration: String,
        onSuccess: () -> Unit
    ) {
        if (!canManageFeeders()) {
            _snackbarMessage.value = "Read-only Viewer mode cannot add feeders."
            return
        }
        val currentList = (feedersState.value as? UiState.Success)?.data.orEmpty()
        val nextOrder = (currentList.maxOfOrNull { it.displayOrder } ?: 0L) + 1L
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addFeeder(
                userId = currentUserId,
                rawName = name,
                rawCode = code,
                rawArea = area,
                rawSubstationName = substationName,
                powerOn = powerOn,
                rawOutageReason = outageReason,
                rawEstimatedRestoration = estimatedRestoration,
                displayOrder = nextOrder
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "${name.trim()} added to substation."
                onSuccess()
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to add feeder."
            }
        }
    }

    fun updateFeederDetails(
        feeder: Feeder,
        name: String,
        code: String,
        area: String,
        substationName: String,
        onSuccess: () -> Unit
    ) {
        if (!canManageFeeders()) {
            _snackbarMessage.value = "Read-only Viewer mode cannot edit feeders."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateFeederDetails(
                userId = currentUserId,
                feederId = feeder.id,
                rawName = name,
                rawCode = code,
                rawArea = area,
                rawSubstationName = substationName,
                displayOrder = feeder.displayOrder
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "Updated ${name.trim()}."
                onSuccess()
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to update feeder."
            }
        }
    }

    fun deleteFeeder(feeder: Feeder) {
        if (!canManageFeeders()) {
            _snackbarMessage.value = "Read-only Viewer mode cannot delete feeders."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteFeeder(currentUserId, feeder.id)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "${feeder.name} removed."
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to delete feeder."
            }
        }
    }

    fun updateSubstationName(newName: String, onSuccess: () -> Unit) {
        if (!canManageFeeders()) {
            _snackbarMessage.value = "Read-only Viewer mode cannot rename the substation."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateSubstationName(currentUserId, newName)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "Substation title updated."
                onSuccess()
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to update substation title."
            }
        }
    }

    // --- ADMIN USER MANAGEMENT (SUPER ADMIN gazoleccc ONLY) ---

    fun createManagedUser(
        displayName: String,
        loginId: String,
        password: String,
        role: ManagedUserRole,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        if (!isSuperAdmin()) {
            onError("Only the Super Admin can create user accounts.")
            return
        }
        val cleanName = displayName.trim()
        val cleanId = loginId.trim()
        val cleanPass = password.trim()

        if (cleanName.isEmpty()) {
            onError("Enter a Name / Label for this account.")
            return
        }
        if (cleanId.length !in SubstationConstraints.MIN_LOGIN_ID..SubstationConstraints.MAX_LOGIN_ID) {
            onError("User ID must be ${SubstationConstraints.MIN_LOGIN_ID}–${SubstationConstraints.MAX_LOGIN_ID} characters.")
            return
        }
        if (!SubstationConstraints.LOGIN_ID_REGEX.matches(cleanId)) {
            onError("User ID may only contain letters, numbers, '.', '-', or '_'.")
            return
        }
        if (cleanId.equals(SubstationConstraints.SUPER_ADMIN_ID, ignoreCase = true)) {
            onError("'${SubstationConstraints.SUPER_ADMIN_ID}' is reserved for the Super Admin.")
            return
        }
        val existingUsers = (managedUsersState.value as? UiState.Success)?.data.orEmpty()
        if (existingUsers.any { it.loginId.equals(cleanId, ignoreCase = true) }) {
            onError("User ID '$cleanId' already exists. Choose a unique User ID.")
            return
        }
        if (cleanPass.length !in SubstationConstraints.MIN_PASSWORD_LENGTH..SubstationConstraints.MAX_PASSWORD_LENGTH) {
            onError("Password must be ${SubstationConstraints.MIN_PASSWORD_LENGTH}–${SubstationConstraints.MAX_PASSWORD_LENGTH} characters.")
            return
        }

        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.createManagedUser(
                userId = currentUserId,
                rawDisplayName = cleanName,
                rawLoginId = cleanId,
                rawPassword = cleanPass,
                role = role
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "Created ${role.label} account '$cleanId'."
                onSuccess()
            }.onFailure { error ->
                onError(error.localizedMessage ?: "Failed to create user account.")
            }
        }
    }

    fun updateManagedUser(
        account: ManagedUser,
        displayName: String,
        password: String,
        role: ManagedUserRole,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        if (!isSuperAdmin()) {
            onError("Only the Super Admin can edit user accounts.")
            return
        }
        val cleanName = displayName.trim()
        val cleanPass = password.trim()
        if (cleanName.isEmpty()) {
            onError("Name / Label cannot be empty.")
            return
        }
        if (cleanPass.length !in SubstationConstraints.MIN_PASSWORD_LENGTH..SubstationConstraints.MAX_PASSWORD_LENGTH) {
            onError("Password must be ${SubstationConstraints.MIN_PASSWORD_LENGTH}–${SubstationConstraints.MAX_PASSWORD_LENGTH} characters.")
            return
        }

        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateManagedUser(
                userId = currentUserId,
                accountId = account.id,
                rawDisplayName = cleanName,
                rawPassword = cleanPass,
                role = role
            )
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "Updated account '${account.loginId}' (${role.label})."
                onSuccess()
            }.onFailure { error ->
                onError(error.localizedMessage ?: "Failed to update user account.")
            }
        }
    }

    fun deleteManagedUser(account: ManagedUser) {
        if (!isSuperAdmin()) {
            _snackbarMessage.value = "Only the Super Admin can delete user accounts."
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteManagedUser(currentUserId, account.id)
            _isMutating.value = false
            result.onSuccess {
                _snackbarMessage.value = "Deleted account '${account.loginId}'."
            }.onFailure { error ->
                _snackbarMessage.value = error.localizedMessage ?: "Failed to delete account."
            }
        }
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        return MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8)
        )
    }

    private companion object {
        const val TAG = "GridPulseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val INVALID_CREDENTIALS_MESSAGE = "Invalid User ID or Password"
    }
}
