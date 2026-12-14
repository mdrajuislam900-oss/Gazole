package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Feeder
import com.example.data.SubstationConfig
import com.example.data.SubstationConstraints
import com.example.ui.theme.LocalGridPulseColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OutageReasonDialog(
    feeder: Feeder,
    onDismiss: () -> Unit,
    onConfirmShutdown: (reason: String, estimatedRestoration: String) -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    var reason by remember(feeder.id) { mutableStateOf(feeder.outageReason) }
    var eta by remember(feeder.id) { mutableStateOf(feeder.estimatedRestoration) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.PowerOff,
                contentDescription = null,
                tint = gridColors.powerOffAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Mark ${feeder.name} OFF",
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
                Text(
                    text = "Select a quick reason or type a custom note for consumers (optional).",
                    style = MaterialTheme.typography.bodySmall,
                    color = gridColors.mutedText
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SubstationConstraints.OUTAGE_REASON_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = reason == preset,
                            onClick = { reason = if (reason == preset) "" else preset },
                            label = { Text(preset, style = MaterialTheme.typography.bodySmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = gridColors.powerOffContainer,
                                selectedLabelColor = gridColors.powerOffText
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { if (it.length <= SubstationConstraints.MAX_OUTAGE_REASON) reason = it },
                    label = { Text("Outage Reason / Note") },
                    placeholder = { Text("e.g., 11 kV insulator replacement") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outage_reason_input")
                )

                Text(
                    text = "Estimated Restoration Time (Optional)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SubstationConstraints.RESTORATION_ETA_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = eta == preset,
                            onClick = { eta = if (eta == preset) "" else preset },
                            label = { Text(preset, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = eta,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_ESTIMATED_RESTORATION) eta = it
                    },
                    label = { Text("Estimated Restoration") },
                    placeholder = { Text("e.g., Today, 06:30 PM") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outage_eta_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmShutdown(reason, eta) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = gridColors.powerOffAccent,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_shutdown_button")
            ) {
                Text("Confirm OFF", fontWeight = FontWeight.Bold)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditFeederDialog(
    existingFeeder: Feeder?,
    defaultSubstationName: String,
    existingSubstationNames: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        area: String,
        substationName: String,
        powerOn: Boolean,
        outageReason: String,
        estimatedRestoration: String
    ) -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    val isEditing = existingFeeder != null

    var name by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.name ?: "") }
    var code by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.code ?: "11 kV") }
    var area by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.area ?: "") }
    var substationName by remember(existingFeeder?.id, defaultSubstationName) {
        mutableStateOf(
            existingFeeder?.substationName?.ifBlank { defaultSubstationName } ?: defaultSubstationName
        )
    }
    var initialPowerOn by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.powerOn ?: true) }
    var outageReason by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.outageReason ?: "") }
    var eta by remember(existingFeeder?.id) { mutableStateOf(existingFeeder?.estimatedRestoration ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val selectedVoltage33 = Regex("\\b33\\s*k\\s*v\\b", RegexOption.IGNORE_CASE).containsMatchIn(code)

    fun applyVoltagePrefix(targetVoltage: String) {
        val stripped = code
            .replace(Regex("\\b(33|11)\\s*k\\s*v\\b\\s*[•\\-:]?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
        code = if (stripped.isEmpty()) targetVoltage else "$targetVoltage • $stripped"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = gridColors.operatorAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = if (isEditing) stringResource(R.string.edit_feeder) else stringResource(R.string.add_new_feeder),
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
                    value = name,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_FEEDER_NAME) {
                            name = it
                            validationError = null
                        }
                    },
                    label = { Text("Feeder Name *") },
                    placeholder = { Text("e.g., Babupur Feeder, Deotala Feeder") },
                    singleLine = true,
                    isError = validationError != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feeder_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Voltage Level",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = selectedVoltage33,
                            onClick = { applyVoltagePrefix("33 kV") },
                            label = { Text("33 kV", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = gridColors.operatorContainer,
                                selectedLabelColor = gridColors.operatorText
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("feeder_voltage_33kv_chip")
                        )
                        FilterChip(
                            selected = !selectedVoltage33,
                            onClick = { applyVoltagePrefix("11 kV") },
                            label = { Text("11 kV", fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = gridColors.viewerContainer,
                                selectedLabelColor = gridColors.viewerText
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("feeder_voltage_11kv_chip")
                        )
                    }
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_FEEDER_CODE) code = it
                    },
                    label = { Text("Feeder Code / Voltage") },
                    placeholder = { Text("e.g., 11 kV • F-05 or 33 kV • INC-02") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feeder_code_input")
                )

                OutlinedTextField(
                    value = substationName,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_SUBSTATION_NAME) substationName = it
                    },
                    label = { Text("Substation Name") },
                    placeholder = { Text("e.g., Gazole 33/11 kV S/S") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feeder_substation_input")
                )

                if (existingSubstationNames.size > 1) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        existingSubstationNames.take(5).forEach { suggestion ->
                            FilterChip(
                                selected = substationName.trim().equals(suggestion, ignoreCase = true),
                                onClick = { substationName = suggestion },
                                label = { Text(suggestion, style = MaterialTheme.typography.bodySmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = area,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_FEEDER_AREA) area = it
                    },
                    label = { Text("Coverage Area / Locality") },
                    placeholder = { Text("e.g., North Market & Station Road") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feeder_area_input")
                )

                if (!isEditing) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (initialPowerOn) gridColors.powerOnContainer else gridColors.powerOffContainer,
                        border = BorderStroke(
                            1.dp,
                            (if (initialPowerOn) gridColors.powerOnAccent else gridColors.powerOffAccent).copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Initial Power Status",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (initialPowerOn) "ON (Power Available)" else "OFF (Shutdown)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (initialPowerOn) gridColors.powerOnText else gridColors.powerOffText
                                )
                            }
                            Switch(
                                checked = initialPowerOn,
                                onCheckedChange = { initialPowerOn = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = gridColors.powerOnAccent,
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = gridColors.powerOffAccent
                                ),
                                modifier = Modifier.testTag("new_feeder_initial_power_switch")
                            )
                        }
                    }

                    AnimatedVisibility(visible = !initialPowerOn) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = outageReason,
                                onValueChange = {
                                    if (it.length <= SubstationConstraints.MAX_OUTAGE_REASON) outageReason = it
                                },
                                label = { Text("Outage Reason (Optional)") },
                                placeholder = { Text("e.g., Scheduled Maintenance") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = eta,
                                onValueChange = {
                                    if (it.length <= SubstationConstraints.MAX_ESTIMATED_RESTORATION) eta = it
                                },
                                label = { Text("Est. Restoration (Optional)") },
                                placeholder = { Text("e.g., ~1 hour") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = gridColors.powerOffText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = name.trim()
                    if (trimmedName.isEmpty()) {
                        validationError = "Please enter a feeder name."
                    } else {
                        onSave(
                            trimmedName,
                            code.trim(),
                            area.trim(),
                            substationName.trim(),
                            initialPowerOn,
                            outageReason.trim(),
                            eta.trim()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = gridColors.operatorAccent,
                    contentColor = Color(0xFF2B1802)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_feeder_button")
            ) {
                Text(if (isEditing) "Save Changes" else "Add Feeder", fontWeight = FontWeight.Bold)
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
fun DeleteFeederConfirmDialog(
    feeder: Feeder,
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
        title = { Text("Delete ${feeder.name}?") },
        text = {
            Text(
                text = "This feeder will be permanently removed from Admin, Operator, and Viewer dashboards.",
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
                    .testTag("confirm_delete_feeder_button")
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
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
fun SubstationSettingsDialog(
    config: SubstationConfig?,
    onDismiss: () -> Unit,
    onSaveSubstationName: (String, onSuccess: () -> Unit) -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    var substationName by remember(config?.substationName) {
        mutableStateOf(config?.substationName ?: SubstationConstraints.DEFAULT_SUBSTATION_NAME)
    }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = null,
                tint = gridColors.operatorAccent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.substation_settings),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Update the substation banner title displayed across all dashboards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = gridColors.mutedText
                )
                OutlinedTextField(
                    value = substationName,
                    onValueChange = {
                        if (it.length <= SubstationConstraints.MAX_SUBSTATION_NAME) {
                            substationName = it
                            nameError = null
                        }
                    },
                    label = { Text("Substation Name") },
                    singleLine = true,
                    isError = nameError != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("substation_name_input")
                )
                AnimatedVisibility(visible = nameError != null) {
                    Text(
                        text = nameError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = gridColors.powerOffText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val clean = substationName.trim()
                    if (clean.isEmpty()) {
                        nameError = "Substation name cannot be empty."
                    } else {
                        onSaveSubstationName(clean) {
                            nameError = null
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = gridColors.powerOnAccent,
                    contentColor = Color(0xFF022C22)
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("save_substation_name_button")
            ) {
                Text("Save Title", fontWeight = FontWeight.Bold)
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
