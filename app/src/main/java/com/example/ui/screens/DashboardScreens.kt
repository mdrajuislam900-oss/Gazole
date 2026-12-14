package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccessRole
import com.example.data.AdminTab
import com.example.data.Feeder
import com.example.data.FeederFilter
import com.example.data.LoggedInSession
import com.example.data.ManagedUser
import com.example.data.ManagedUserRole
import com.example.data.SubstationConfig
import com.example.data.SubstationConstraints
import com.example.data.UiState
import com.example.data.VoltageLevelFilter
import com.example.ui.components.AddEditFeederDialog
import com.example.ui.components.AdminUserManagementSection
import com.example.ui.components.CreateEditUserDialog
import com.example.ui.components.DailyReportDialog
import com.example.ui.components.DeleteFeederConfirmDialog
import com.example.ui.components.DeleteUserConfirmDialog
import com.example.ui.components.OperatorFeederCard
import com.example.ui.components.OutageReasonDialog
import com.example.ui.components.SubstationSettingsDialog
import com.example.ui.components.SubstationSummaryPanel
import com.example.ui.components.ViewerFeederCard
import com.example.ui.components.formatEpochTimestamp
import com.example.ui.theme.LocalGridPulseColors

@Composable
fun AdminAndOperatorDashboardScreen(
    session: LoggedInSession,
    config: SubstationConfig?,
    feedersState: UiState<List<Feeder>>,
    managedUsersState: UiState<List<ManagedUser>>,
    adminTab: AdminTab,
    selectedFilter: FeederFilter,
    selectedVoltageFilter: VoltageLevelFilter,
    selectedSubstationFilter: String?,
    searchQuery: String,
    isBusy: Boolean,
    isDarkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleTheme: () -> Unit,
    onSelectAdminTab: (AdminTab) -> Unit,
    onFilterChange: (FeederFilter) -> Unit,
    onVoltageFilterChange: (VoltageLevelFilter) -> Unit,
    onSubstationFilterChange: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onToggleFeederPower: (Feeder, Boolean, String, String) -> Unit,
    onAddFeeder: (String, String, String, String, Boolean, String, String, () -> Unit) -> Unit,
    onUpdateFeederDetails: (Feeder, String, String, String, String, () -> Unit) -> Unit,
    onDeleteFeeder: (Feeder) -> Unit,
    onSaveSubstationName: (String, () -> Unit) -> Unit,
    onCreateManagedUser: (String, String, String, ManagedUserRole, (String) -> Unit, () -> Unit) -> Unit,
    onUpdateManagedUser: (ManagedUser, String, String, ManagedUserRole, (String) -> Unit, () -> Unit) -> Unit,
    onDeleteManagedUser: (ManagedUser) -> Unit,
    onShowMessage: (String) -> Unit,
    onLogout: () -> Unit
) {
    val isAdmin = session.role == AccessRole.ADMIN
    val effectiveTab = if (isAdmin) adminTab else AdminTab.FEEDERS

    BackHandler {
        if (isAdmin && effectiveTab == AdminTab.USERS) {
            onSelectAdminTab(AdminTab.FEEDERS)
        } else {
            onLogout()
        }
    }

    val gridColors = LocalGridPulseColors.current
    val substationName = config?.substationName ?: SubstationConstraints.DEFAULT_SUBSTATION_NAME
    val managedUserCount = (managedUsersState as? UiState.Success)?.data?.size ?: 0

    // Feeder dialogs
    var showAddFeederDialog by remember { mutableStateOf(false) }
    var editingFeeder by remember { mutableStateOf<Feeder?>(null) }
    var deletingFeeder by remember { mutableStateOf<Feeder?>(null) }
    var outageDialogFeeder by remember { mutableStateOf<Feeder?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showDailyReportDialog by remember { mutableStateOf(false) }

    // Admin User Management dialogs (strictly gated behind isAdmin)
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<ManagedUser?>(null) }
    var deletingUser by remember { mutableStateOf<ManagedUser?>(null) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            if (effectiveTab == AdminTab.USERS && isAdmin) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateUserDialog = true },
                    icon = { Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null) },
                    text = { Text("Create User", fontWeight = FontWeight.Bold) },
                    containerColor = gridColors.adminAccent,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_create_user_fab")
                )
            } else {
                ExtendedFloatingActionButton(
                    onClick = { showAddFeederDialog = true },
                    icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(
                            text = stringResource(R.string.add_new_feeder),
                            fontWeight = FontWeight.Bold
                        )
                    },
                    containerColor = gridColors.operatorAccent,
                    contentColor = Color(0xFF2B1802),
                    modifier = Modifier.testTag("add_feeder_fab")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
            ) {
                SubstationTopHeader(
                    substationName = substationName,
                    role = session.role,
                    subtitle = "${session.displayName} • ID: ${session.loginId}",
                    isDarkTheme = isDarkTheme,
                    isRefreshing = false,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = { showSettingsDialog = true },
                    onOpenDailyReport = { showDailyReportDialog = true },
                    onRefresh = null,
                    onLogout = onLogout,
                    extraContent = if (isAdmin) {
                        {
                            // Admin-only Tab Switcher: Feeders vs User Management
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val feedersSelected = effectiveTab == AdminTab.FEEDERS
                                Button(
                                    onClick = { onSelectAdminTab(AdminTab.FEEDERS) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (feedersSelected) gridColors.operatorAccent else gridColors.elevatedSurface,
                                        contentColor = if (feedersSelected) Color(0xFF2B1802) else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_tab_feeders")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Feeders", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { onSelectAdminTab(AdminTab.USERS) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!feedersSelected) gridColors.adminAccent else gridColors.elevatedSurface,
                                        contentColor = if (!feedersSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("admin_tab_users")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Group,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Users ($managedUserCount)",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    }
                )

                if (isAdmin && effectiveTab == AdminTab.USERS) {
                    AdminUserManagementSection(
                        usersState = managedUsersState,
                        isBusy = isBusy,
                        onRequestCreateUser = { showCreateUserDialog = true },
                        onRequestEditUser = { editingUser = it },
                        onRequestDeleteUser = { deletingUser = it }
                    )
                } else {
                    FeederDashboardBody(
                        feedersState = feedersState,
                        fallbackSubstationName = substationName,
                        selectedFilter = selectedFilter,
                        selectedVoltageFilter = selectedVoltageFilter,
                        selectedSubstationFilter = selectedSubstationFilter,
                        searchQuery = searchQuery,
                        canEditFeeders = true,
                        onFilterChange = onFilterChange,
                        onVoltageFilterChange = onVoltageFilterChange,
                        onSubstationFilterChange = onSubstationFilterChange,
                        onSearchChange = onSearchChange,
                        onClearAllFilters = onClearAllFilters,
                        onAddFirstFeeder = { showAddFeederDialog = true },
                        feederCard = { feeder ->
                            OperatorFeederCard(
                                feeder = feeder,
                                fallbackSubstationName = substationName,
                                isBusy = isBusy,
                                onRequestToggle = { newPowerOn ->
                                    if (newPowerOn) {
                                        onToggleFeederPower(feeder, true, "", "")
                                    } else {
                                        outageDialogFeeder = feeder
                                    }
                                },
                                onEditOutageNote = { outageDialogFeeder = feeder },
                                onEditDetails = { editingFeeder = feeder },
                                onDelete = { deletingFeeder = feeder }
                            )
                        }
                    )
                }
            }
        }
    }

    val existingSubstationNames = remember(feedersState, substationName) {
        val fromFeeders = (feedersState as? UiState.Success)?.data.orEmpty()
            .map { it.resolvedSubstation(substationName) }
            .filter { it.isNotBlank() }
        (listOf(substationName) + fromFeeders).distinct()
    }

    // Feeder Dialogs
    if (showAddFeederDialog) {
        AddEditFeederDialog(
            existingFeeder = null,
            defaultSubstationName = substationName,
            existingSubstationNames = existingSubstationNames,
            onDismiss = { showAddFeederDialog = false },
            onSave = { name, code, area, feederSubstation, powerOn, reason, eta ->
                onAddFeeder(name, code, area, feederSubstation, powerOn, reason, eta) {
                    showAddFeederDialog = false
                }
            }
        )
    }

    editingFeeder?.let { feeder ->
        AddEditFeederDialog(
            existingFeeder = feeder,
            defaultSubstationName = substationName,
            existingSubstationNames = existingSubstationNames,
            onDismiss = { editingFeeder = null },
            onSave = { name, code, area, feederSubstation, _, _, _ ->
                onUpdateFeederDetails(feeder, name, code, area, feederSubstation) {
                    editingFeeder = null
                }
            }
        )
    }

    outageDialogFeeder?.let { feeder ->
        OutageReasonDialog(
            feeder = feeder,
            onDismiss = { outageDialogFeeder = null },
            onConfirmShutdown = { reason, eta ->
                onToggleFeederPower(feeder, false, reason, eta)
                outageDialogFeeder = null
            }
        )
    }

    deletingFeeder?.let { feeder ->
        DeleteFeederConfirmDialog(
            feeder = feeder,
            onDismiss = { deletingFeeder = null },
            onConfirmDelete = {
                onDeleteFeeder(feeder)
                deletingFeeder = null
            }
        )
    }

    if (showSettingsDialog) {
        SubstationSettingsDialog(
            config = config,
            onDismiss = { showSettingsDialog = false },
            onSaveSubstationName = onSaveSubstationName
        )
    }

    if (showDailyReportDialog) {
        val currentFeeders = (feedersState as? UiState.Success)?.data.orEmpty()
        DailyReportDialog(
            config = config,
            feeders = currentFeeders,
            session = session,
            onDismiss = { showDailyReportDialog = false },
            onReportExported = onShowMessage
        )
    }

    // Admin-Only User Management Dialogs
    if (isAdmin && showCreateUserDialog) {
        CreateEditUserDialog(
            existingAccount = null,
            onDismiss = { showCreateUserDialog = false },
            onSave = { displayName, loginId, password, role, onError ->
                onCreateManagedUser(displayName, loginId, password, role, onError) {
                    showCreateUserDialog = false
                }
            }
        )
    }

    if (isAdmin) {
        editingUser?.let { account ->
            CreateEditUserDialog(
                existingAccount = account,
                onDismiss = { editingUser = null },
                onSave = { displayName, _, password, role, onError ->
                    onUpdateManagedUser(account, displayName, password, role, onError) {
                        editingUser = null
                    }
                }
            )
        }

        deletingUser?.let { account ->
            DeleteUserConfirmDialog(
                account = account,
                onDismiss = { deletingUser = null },
                onConfirmDelete = {
                    onDeleteManagedUser(account)
                    deletingUser = null
                }
            )
        }
    }
}

@Composable
fun ViewerDashboardScreen(
    session: LoggedInSession,
    config: SubstationConfig?,
    feedersState: UiState<List<Feeder>>,
    selectedFilter: FeederFilter,
    selectedVoltageFilter: VoltageLevelFilter,
    selectedSubstationFilter: String?,
    searchQuery: String,
    isRefreshing: Boolean,
    lastManualRefreshMillis: Long?,
    isDarkTheme: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleTheme: () -> Unit,
    onFilterChange: (FeederFilter) -> Unit,
    onVoltageFilterChange: (VoltageLevelFilter) -> Unit,
    onSubstationFilterChange: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onRefreshStatus: () -> Unit,
    onLogout: () -> Unit
) {
    BackHandler { onLogout() }

    val substationName = config?.substationName ?: SubstationConstraints.DEFAULT_SUBSTATION_NAME
    val subtitle = buildString {
        append("${session.displayName} • ID: ${session.loginId}")
        if (lastManualRefreshMillis != null) {
            append(" • Synced ${formatEpochTimestamp(lastManualRefreshMillis)}")
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 1120.dp)
                    .fillMaxSize()
            ) {
                SubstationTopHeader(
                    substationName = substationName,
                    role = AccessRole.VIEWER,
                    subtitle = subtitle,
                    isDarkTheme = isDarkTheme,
                    isRefreshing = isRefreshing,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = null,
                    onOpenDailyReport = null,
                    onRefresh = onRefreshStatus,
                    onLogout = onLogout,
                    extraContent = null
                )

                FeederDashboardBody(
                    feedersState = feedersState,
                    fallbackSubstationName = substationName,
                    selectedFilter = selectedFilter,
                    selectedVoltageFilter = selectedVoltageFilter,
                    selectedSubstationFilter = selectedSubstationFilter,
                    searchQuery = searchQuery,
                    canEditFeeders = false,
                    onFilterChange = onFilterChange,
                    onVoltageFilterChange = onVoltageFilterChange,
                    onSubstationFilterChange = onSubstationFilterChange,
                    onSearchChange = onSearchChange,
                    onClearAllFilters = onClearAllFilters,
                    onAddFirstFeeder = null,
                    feederCard = { feeder ->
                        ViewerFeederCard(
                            feeder = feeder,
                            fallbackSubstationName = substationName
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun SubstationTopHeader(
    substationName: String,
    role: AccessRole,
    subtitle: String,
    isDarkTheme: Boolean,
    isRefreshing: Boolean,
    onToggleTheme: () -> Unit,
    onOpenSettings: (() -> Unit)?,
    onOpenDailyReport: (() -> Unit)?,
    onRefresh: (() -> Unit)?,
    onLogout: () -> Unit,
    extraContent: (@Composable () -> Unit)?
) {
    val gridColors = LocalGridPulseColors.current
    val badgeBg = when (role) {
        AccessRole.ADMIN -> gridColors.adminContainer
        AccessRole.OPERATOR -> gridColors.operatorContainer
        else -> gridColors.viewerContainer
    }
    val badgeText = when (role) {
        AccessRole.ADMIN -> gridColors.adminText
        AccessRole.OPERATOR -> gridColors.operatorText
        else -> gridColors.viewerText
    }
    val badgeBorder = when (role) {
        AccessRole.ADMIN -> gridColors.adminAccent
        AccessRole.OPERATOR -> gridColors.operatorAccent
        else -> gridColors.viewerAccent
    }
    val badgeIcon = when (role) {
        AccessRole.ADMIN -> Icons.Filled.Shield
        AccessRole.OPERATOR -> Icons.Filled.AdminPanelSettings
        else -> Icons.Filled.Visibility
    }
    val badgeLabel = when (role) {
        AccessRole.ADMIN -> stringResource(R.string.mode_admin)
        AccessRole.OPERATOR -> stringResource(R.string.mode_operator)
        else -> stringResource(R.string.mode_viewer)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, gridColors.cardBorder),
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeBorder.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeText,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeText
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dashboard_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme)
                        )
                    }
                    if (onOpenSettings != null) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("substation_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_edit_substation),
                                tint = gridColors.operatorText
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, gridColors.powerOffAccent.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("dashboard_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = gridColors.powerOffText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.logout_button),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = gridColors.powerOffText
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, gridColors.cardBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_gazole_ccc_logo),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = substationName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = gridColors.mutedText
                    )
                }
            }

            if (onRefresh != null) {
                Button(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = gridColors.powerOnAccent,
                        contentColor = Color(0xFF022C22)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("refresh_status_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF022C22)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.refresh_status),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onOpenDailyReport != null) {
                OutlinedButton(
                    onClick = onOpenDailyReport,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, gridColors.powerOnAccent.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = gridColors.powerOnContainer.copy(alpha = 0.45f),
                        contentColor = gridColors.powerOnText
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_daily_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Summarize,
                        contentDescription = stringResource(R.string.cd_daily_report),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.daily_report_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            extraContent?.invoke()
        }
    }
}

@Composable
private fun FeederDashboardBody(
    feedersState: UiState<List<Feeder>>,
    fallbackSubstationName: String,
    selectedFilter: FeederFilter,
    selectedVoltageFilter: VoltageLevelFilter,
    selectedSubstationFilter: String?,
    searchQuery: String,
    canEditFeeders: Boolean,
    onFilterChange: (FeederFilter) -> Unit,
    onVoltageFilterChange: (VoltageLevelFilter) -> Unit,
    onSubstationFilterChange: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    onAddFirstFeeder: (() -> Unit)?,
    feederCard: @Composable (Feeder) -> Unit
) {
    val gridColors = LocalGridPulseColors.current

    when (feedersState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = gridColors.powerOnAccent)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Syncing live feeder status...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = gridColors.mutedText
                    )
                }
            }
        }

        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = gridColors.powerOffContainer,
                    border = BorderStroke(1.dp, gridColors.powerOffAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = gridColors.powerOffText,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "Unable to Sync Live Status",
                            style = MaterialTheme.typography.titleMedium,
                            color = gridColors.powerOffText
                        )
                        Text(
                            text = feedersState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        is UiState.Success -> {
            val allFeeders = feedersState.data
            val onCount = allFeeders.count { it.powerOn }
            val offCount = allFeeders.count { !it.powerOn }
            val kv33Count = allFeeders.count { it.detectedVoltageLevel() == VoltageLevelFilter.KV_33 }
            val kv11Count = allFeeders.count { it.detectedVoltageLevel() == VoltageLevelFilter.KV_11 }

            val availableSubstations = remember(allFeeders, fallbackSubstationName) {
                val counts = linkedMapOf<String, Int>()
                allFeeders.forEach { feeder ->
                    val name = feeder.resolvedSubstation(fallbackSubstationName)
                    if (name.isNotBlank()) {
                        counts[name] = (counts[name] ?: 0) + 1
                    }
                }
                counts.entries.map { it.key to it.value }.sortedBy { it.first.lowercase() }
            }

            val filtered = remember(
                allFeeders,
                fallbackSubstationName,
                selectedFilter,
                selectedVoltageFilter,
                selectedSubstationFilter,
                searchQuery
            ) {
                val query = searchQuery.trim()
                allFeeders.filter { feeder ->
                    val resolvedSubstation = feeder.resolvedSubstation(fallbackSubstationName)
                    val matchesStatus = when (selectedFilter) {
                        FeederFilter.ALL -> true
                        FeederFilter.ON -> feeder.powerOn
                        FeederFilter.OFF -> !feeder.powerOn
                    }
                    val matchesVoltage = when (selectedVoltageFilter) {
                        VoltageLevelFilter.ALL -> true
                        else -> feeder.detectedVoltageLevel() == selectedVoltageFilter
                    }
                    val matchesSubstation = selectedSubstationFilter == null ||
                        resolvedSubstation.equals(selectedSubstationFilter, ignoreCase = true)

                    val statusKeywords = if (feeder.powerOn) "on power available energized" else "off shutdown outage"
                    val matchesSearch = query.isEmpty() ||
                        feeder.name.contains(query, ignoreCase = true) ||
                        feeder.code.contains(query, ignoreCase = true) ||
                        feeder.voltageTag().contains(query, ignoreCase = true) ||
                        resolvedSubstation.contains(query, ignoreCase = true) ||
                        feeder.area.contains(query, ignoreCase = true) ||
                        feeder.outageReason.contains(query, ignoreCase = true) ||
                        statusKeywords.contains(query, ignoreCase = true)

                    matchesStatus && matchesVoltage && matchesSubstation && matchesSearch
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = when {
                    maxWidth >= 960.dp -> 3
                    maxWidth >= 600.dp -> 2
                    else -> 1
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 16.dp,
                        bottom = if (canEditFeeders) 96.dp else 28.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        SubstationSummaryPanel(
                            totalCount = allFeeders.size,
                            filteredCount = filtered.size,
                            onCount = onCount,
                            offCount = offCount,
                            kv33Count = kv33Count,
                            kv11Count = kv11Count,
                            availableSubstations = availableSubstations,
                            selectedFilter = selectedFilter,
                            selectedVoltageFilter = selectedVoltageFilter,
                            selectedSubstationFilter = selectedSubstationFilter,
                            searchQuery = searchQuery,
                            onFilterChange = onFilterChange,
                            onVoltageFilterChange = onVoltageFilterChange,
                            onSubstationFilterChange = onSubstationFilterChange,
                            onSearchChange = onSearchChange,
                            onClearAllFilters = onClearAllFilters
                        )
                    }

                    if (filtered.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, gridColors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Bolt,
                                        contentDescription = null,
                                        tint = gridColors.mutedText,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Text(
                                        text = if (allFeeders.isEmpty()) {
                                            stringResource(R.string.no_feeders_title)
                                        } else {
                                            "No Matching Feeders"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when {
                                            allFeeders.isNotEmpty() -> "Try clearing your search or adjusting the status, voltage, or substation filters."
                                            canEditFeeders -> stringResource(R.string.no_feeders_operator_hint)
                                            else -> stringResource(R.string.no_feeders_viewer_hint)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = gridColors.mutedText,
                                        textAlign = TextAlign.Center
                                    )
                                    if (allFeeders.isNotEmpty()) {
                                        Spacer(Modifier.height(4.dp))
                                        OutlinedButton(
                                            onClick = onClearAllFilters,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("empty_clear_filters_button")
                                        ) {
                                            Text(
                                                text = stringResource(R.string.clear_filters_button),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    } else if (canEditFeeders && onAddFirstFeeder != null) {
                                        Spacer(Modifier.height(4.dp))
                                        Button(
                                            onClick = onAddFirstFeeder,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = gridColors.operatorAccent,
                                                contentColor = Color(0xFF2B1802)
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.add_new_feeder), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = filtered,
                            key = { it.id }
                        ) { feeder ->
                            feederCard(feeder)
                        }
                    }
                }
            }
        }
    }
}
