package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ManagedUser
import com.example.data.ManagedUserRole
import com.example.data.SubstationConstraints
import com.example.data.UiState
import com.example.ui.theme.LocalGridPulseColors

@Composable
fun AdminUserManagementSection(
    usersState: UiState<List<ManagedUser>>,
    isBusy: Boolean,
    onRequestCreateUser: () -> Unit,
    onRequestEditUser: (ManagedUser) -> Unit,
    onRequestDeleteUser: (ManagedUser) -> Unit
) {
    val gridColors = LocalGridPulseColors.current

    when (usersState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = gridColors.adminAccent)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Loading user accounts...",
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
                            text = "Unable to Load User Directory",
                            style = MaterialTheme.typography.titleMedium,
                            color = gridColors.powerOffText
                        )
                        Text(
                            text = usersState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        is UiState.Success -> {
            val users = usersState.data
            val operatorCount = users.count { it.parsedRole() == ManagedUserRole.OPERATOR }
            val viewerCount = users.count { it.parsedRole() == ManagedUserRole.VIEWER }

            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    // User Directory Summary Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UserStatTile(
                            label = "OPERATORS",
                            value = operatorCount.toString(),
                            accent = gridColors.operatorAccent,
                            container = gridColors.operatorContainer,
                            textColor = gridColors.operatorText,
                            modifier = Modifier.weight(1f)
                        )
                        UserStatTile(
                            label = "VIEWERS",
                            value = viewerCount.toString(),
                            accent = gridColors.viewerAccent,
                            container = gridColors.viewerContainer,
                            textColor = gridColors.viewerText,
                            modifier = Modifier.weight(1f)
                        )
                        UserStatTile(
                            label = "TOTAL IDS",
                            value = users.size.toString(),
                            accent = gridColors.adminAccent,
                            container = gridColors.adminContainer,
                            textColor = gridColors.adminText,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, gridColors.adminAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Manage Substation Accounts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Create Operator or Viewer IDs so authorized staff & consumers can sign in.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gridColors.mutedText
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = onRequestCreateUser,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = gridColors.adminAccent,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_create_user_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Add User", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (users.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, gridColors.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = null,
                                    tint = gridColors.mutedText,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = "No User Accounts Created Yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Nobody can access Operator or Viewer mode until you issue them a User ID and Password here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = gridColors.mutedText,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Button(
                                    onClick = onRequestCreateUser,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = gridColors.adminAccent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Create First Account", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(items = users, key = { it.id }) { account ->
                        ManagedUserCard(
                            account = account,
                            isBusy = isBusy,
                            onEdit = { onRequestEditUser(account) },
                            onDelete = { onRequestDeleteUser(account) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserStatTile(
    label: String,
    value: String,
    accent: Color,
    container: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.85f),
                maxLines = 1
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ManagedUserCard(
    account: ManagedUser,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    val role = account.parsedRole()
    val isOperator = role == ManagedUserRole.OPERATOR
    val roleAccent = if (isOperator) gridColors.operatorAccent else gridColors.viewerAccent
    val roleContainer = if (isOperator) gridColors.operatorContainer else gridColors.viewerContainer
    val roleText = if (isOperator) gridColors.operatorText else gridColors.viewerText

    var showPassword by remember(account.id) { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, roleAccent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("managed_user_card_${account.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(roleContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isOperator) Icons.Filled.AdminPanelSettings else Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = roleAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = account.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = roleContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = role.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = roleText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onEdit,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_managed_user_${account.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_user),
                            tint = gridColors.operatorText
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_managed_user_${account.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_user),
                            tint = gridColors.powerOffText
                        )
                    }
                }
            }

            // Credentials Strip: User ID + Password with Show/Hide toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = gridColors.elevatedSurface,
                border = BorderStroke(1.dp, gridColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "User ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = gridColors.mutedText
                        )
                        Text(
                            text = account.loginId,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Password",
                            style = MaterialTheme.typography.labelSmall,
                            color = gridColors.mutedText
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (showPassword) account.password else "•".repeat(account.password.length.coerceIn(6, 12)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("toggle_user_password_${account.id}")
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = stringResource(R.string.cd_toggle_password_visibility),
                                    tint = gridColors.mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditUserDialog(
    existingAccount: ManagedUser?,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        loginId: String,
        password: String,
        role: ManagedUserRole,
        onError: (String) -> Unit
    ) -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    val isEditing = existingAccount != null

    var displayName by remember(existingAccount?.id) { mutableStateOf(existingAccount?.displayName ?: "") }
    var loginId by remember(existingAccount?.id) { mutableStateOf(existingAccount?.loginId ?: "") }
    var password by remember(existingAccount?.id) { mutableStateOf(existingAccount?.password ?: "") }
    var selectedRole by remember(existingAccount?.id) {
        mutableStateOf(existingAccount?.parsedRole() ?: ManagedUserRole.OPERATOR)
    }
    var passwordVisible by remember { mutableStateOf(false) }
    var roleDropdownExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = if (isEditing) Icons.Filled.Edit else Icons.Filled.PersonAdd,
                contentDescription = null,
                tint = gridColors.adminAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isEditing) "Edit User Account" else "Create User Account",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_USER_DISPLAY_NAME) {
                            displayName = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Name / Label *") },
                    placeholder = { Text("e.g., Substation Operator 1") },
                    leadingIcon = { Icon(Icons.Filled.PersonOutline, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_user_name_input")
                )

                OutlinedTextField(
                    value = loginId,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_LOGIN_ID) {
                            loginId = it
                            errorMessage = null
                        }
                    },
                    enabled = !isEditing,
                    label = { Text("Unique User ID *") },
                    placeholder = { Text("e.g., operator1 or viewer1") },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_user_id_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_PASSWORD_LENGTH) {
                            password = it
                            errorMessage = null
                        }
                    },
                    label = { Text("Password (4–64 chars) *") },
                    placeholder = { Text("Enter login password") },
                    leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { passwordVisible = !passwordVisible },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = stringResource(R.string.cd_toggle_password_visibility)
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_user_password_input")
                )

                // Role Selection Dropdown (Operator or Viewer)
                ExposedDropdownMenuBox(
                    expanded = roleDropdownExpanded,
                    onExpandedChange = { roleDropdownExpanded = !roleDropdownExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedRole.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Role *") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleDropdownExpanded)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("create_user_role_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = roleDropdownExpanded,
                        onDismissRequest = { roleDropdownExpanded = false }
                    ) {
                        ManagedUserRole.entries.forEach { roleOption ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = roleOption.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (roleOption == ManagedUserRole.OPERATOR) {
                                                "Can toggle feeders ON/OFF, add outage reasons, add & edit feeders"
                                            } else {
                                                "Strictly read-only access to live ON/OFF feeder status"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = gridColors.mutedText
                                        )
                                    }
                                },
                                onClick = {
                                    selectedRole = roleOption
                                    roleDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Surface(
                        color = gridColors.powerOffContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = gridColors.powerOffText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = gridColors.powerOffText
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(displayName, loginId, password, selectedRole) { err ->
                        errorMessage = err
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = gridColors.adminAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_managed_user_button")
            ) {
                Text(if (isEditing) "Save Changes" else "Create Account", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun DeleteUserConfirmDialog(
    account: ManagedUser,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                tint = gridColors.powerOffAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = { Text("Delete '${account.loginId}'?") },
        text = {
            Text(
                text = "User '${account.displayName}' (${account.parsedRole().label}) will immediately lose login access to Gazole CCC.",
                style = MaterialTheme.typography.bodyMedium,
                color = gridColors.mutedText
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(
                    containerColor = gridColors.powerOffAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_delete_user_button")
            ) {
                Text("Delete User", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
