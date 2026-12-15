package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutGoogle
import com.example.data.AccessRole
import com.example.data.FeederRepository
import com.example.data.UiState
import com.example.ui.screens.AdminAndOperatorDashboardScreen
import com.example.ui.screens.StrictLoginScreen
import com.example.ui.screens.ViewerDashboardScreen
import com.example.ui.theme.GridPulseTheme
import com.example.viewmodel.GridPulseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkTheme by rememberSaveable { mutableStateOf(false) }
            GridPulseTheme(darkTheme = isDarkTheme) {
                GridPulseRootApp(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme }
                )
            }
        }
    }
}

@Composable
private fun GridPulseRootApp(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            auth.signInAnonymously()
        }
    }

    if (currentUser == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val sharedWorkspaceId = "gazole_ccc_shared"
    val effectiveEmail = currentUser?.email ?: "gazole@ccc.local"

    key(sharedWorkspaceId) {
        AuthenticatedGridPulseFlow(
            currentUserId = sharedWorkspaceId,
            userEmail = effectiveEmail,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme
        )
    }
}

@Composable
private fun AuthenticatedGridPulseFlow(
    currentUserId: String,
    userEmail: String?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: GridPulseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GridPulseViewModel(
                    repository = FeederRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val configState by viewModel.configState.collectAsStateWithLifecycle()
    val feedersState by viewModel.feedersState.collectAsStateWithLifecycle()
    val managedUsersState by viewModel.managedUsersState.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val adminTab by viewModel.adminTab.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val selectedVoltageFilter by viewModel.selectedVoltageFilter.collectAsStateWithLifecycle()
    val selectedSubstationFilter by viewModel.selectedSubstationFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val lastManualRefreshMillis by viewModel.lastManualRefreshMillis.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbar()
    }

    val config = (configState as? UiState.Success)?.data

    Crossfade(targetState = session, label = "rbac_session_navigation") { activeSession ->
        if (activeSession == null) {
            StrictLoginScreen(
                config = config,
                userEmail = userEmail,
                loginError = loginError,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onClearError = viewModel::clearLoginError,
                onLogin = { userId, password -> viewModel.login(userId, password) },
                onSignOutGoogle = {
                    signOutGoogle(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        } else {
            when (activeSession.role) {
                AccessRole.ADMIN,
                AccessRole.OPERATOR -> {
                    AdminAndOperatorDashboardScreen(
                        session = activeSession,
                        config = config,
                        feedersState = feedersState,
                        managedUsersState = managedUsersState,
                        adminTab = adminTab,
                        selectedFilter = selectedFilter,
                        selectedVoltageFilter = selectedVoltageFilter,
                        selectedSubstationFilter = selectedSubstationFilter,
                        searchQuery = searchQuery,
                        isBusy = isMutating,
                        isDarkTheme = isDarkTheme,
                        snackbarHostState = snackbarHostState,
                        onToggleTheme = onToggleTheme,
                        onSelectAdminTab = viewModel::setAdminTab,
                        onFilterChange = viewModel::setFilter,
                        onVoltageFilterChange = viewModel::setVoltageFilter,
                        onSubstationFilterChange = viewModel::setSubstationFilter,
                        onSearchChange = viewModel::setSearchQuery,
                        onClearAllFilters = viewModel::clearAllFilters,
                        onToggleFeederPower = viewModel::toggleFeederPower,
                        onAddFeeder = viewModel::addFeeder,
                        onUpdateFeederDetails = viewModel::updateFeederDetails,
                        onDeleteFeeder = viewModel::deleteFeeder,
                        onSaveSubstationName = viewModel::updateSubstationName,
                        onCreateManagedUser = viewModel::createManagedUser,
                        onUpdateManagedUser = viewModel::updateManagedUser,
                        onDeleteManagedUser = viewModel::deleteManagedUser,
                        onShowMessage = viewModel::showSnackbar,
                        onLogout = viewModel::logout
                    )
                }

                AccessRole.VIEWER -> {
                    ViewerDashboardScreen(
                        session = activeSession,
                        config = config,
                        feedersState = feedersState,
                        selectedFilter = selectedFilter,
                        selectedVoltageFilter = selectedVoltageFilter,
                        selectedSubstationFilter = selectedSubstationFilter,
                        searchQuery = searchQuery,
                        isRefreshing = isRefreshing,
                        lastManualRefreshMillis = lastManualRefreshMillis,
                        isDarkTheme = isDarkTheme,
                        snackbarHostState = snackbarHostState,
                        onToggleTheme = onToggleTheme,
                        onFilterChange = viewModel::setFilter,
                        onVoltageFilterChange = viewModel::setVoltageFilter,
                        onSubstationFilterChange = viewModel::setSubstationFilter,
                        onSearchChange = viewModel::setSearchQuery,
                        onClearAllFilters = viewModel::clearAllFilters,
                        onRefreshStatus = viewModel::refreshStatus,
                        onLogout = viewModel::logout
                    )
                }

                AccessRole.NONE -> {
                    StrictLoginScreen(
                        config = config,
                        userEmail = userEmail,
                        loginError = loginError,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        onClearError = viewModel::clearLoginError,
                        onLogin = { userId, password -> viewModel.login(userId, password) },
                        onSignOutGoogle = {
                            signOutGoogle(
                                credentialManager = credentialManager,
                                scope = scope
                            )
                        }
                    )
                }
            }
        }
    }
}
