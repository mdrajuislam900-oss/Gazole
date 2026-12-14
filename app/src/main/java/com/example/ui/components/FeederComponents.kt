package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAltOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Feeder
import com.example.data.FeederFilter
import com.example.data.VoltageLevelFilter
import com.example.ui.theme.LocalGridPulseColors
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatFeederTimestamp(updatedAt: Timestamp?, createdAt: Timestamp?): String {
    val date: Date = (updatedAt ?: createdAt ?: Timestamp.now()).toDate()
    val formatter = SimpleDateFormat("MMM dd, yyyy • hh:mm:ss a", Locale.getDefault())
    return formatter.format(date)
}

fun formatEpochTimestamp(millis: Long): String {
    val formatter = SimpleDateFormat("hh:mm:ss a", Locale.getDefault())
    return formatter.format(Date(millis))
}

@Composable
fun LivePulseDot(
    color: Color,
    modifier: Modifier = Modifier.size(10.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        drawCircle(
            color = color.copy(alpha = 0.30f),
            radius = radius * pulseScale
        )
        drawCircle(
            color = color,
            radius = radius * 0.52f
        )
    }
}

@Composable
fun SubstationSummaryPanel(
    totalCount: Int,
    filteredCount: Int,
    onCount: Int,
    offCount: Int,
    kv33Count: Int,
    kv11Count: Int,
    availableSubstations: List<Pair<String, Int>>,
    selectedFilter: FeederFilter,
    selectedVoltageFilter: VoltageLevelFilter,
    selectedSubstationFilter: String?,
    searchQuery: String,
    onFilterChange: (FeederFilter) -> Unit,
    onVoltageFilterChange: (VoltageLevelFilter) -> Unit,
    onSubstationFilterChange: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onClearAllFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
    var substationMenuExpanded by remember { mutableStateOf(false) }

    val hasActiveFilters = selectedFilter != FeederFilter.ALL ||
        selectedVoltageFilter != VoltageLevelFilter.ALL ||
        selectedSubstationFilter != null ||
        searchQuery.isNotBlank()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // High-Contrast KPI Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiStatTile(
                label = "POWER ON",
                value = onCount.toString(),
                accent = gridColors.powerOnAccent,
                container = gridColors.powerOnContainer,
                textColor = gridColors.powerOnText,
                modifier = Modifier.weight(1f)
            )
            KpiStatTile(
                label = "POWER OFF",
                value = offCount.toString(),
                accent = gridColors.powerOffAccent,
                container = gridColors.powerOffContainer,
                textColor = gridColors.powerOffText,
                modifier = Modifier.weight(1f)
            )
            KpiStatTile(
                label = "FEEDERS",
                value = totalCount.toString(),
                accent = MaterialTheme.colorScheme.outline,
                container = MaterialTheme.colorScheme.surface,
                textColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        // Search Bar (Name, Voltage, Substation, Area, Reason)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = {
                Text(
                    text = stringResource(R.string.search_feeders_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_clear_search)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("feeder_search_input")
        )

        // Status Filter Row (ALL / ON / OFF)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedFilter == FeederFilter.ALL,
                onClick = { onFilterChange(FeederFilter.ALL) },
                label = { Text("All ($totalCount)") },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_all_chip")
            )
            FilterChip(
                selected = selectedFilter == FeederFilter.ON,
                onClick = { onFilterChange(FeederFilter.ON) },
                label = { Text("ON ($onCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = gridColors.powerOnContainer,
                    selectedLabelColor = gridColors.powerOnText
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_on_chip")
            )
            FilterChip(
                selected = selectedFilter == FeederFilter.OFF,
                onClick = { onFilterChange(FeederFilter.OFF) },
                label = { Text("OFF ($offCount)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = gridColors.powerOffContainer,
                    selectedLabelColor = gridColors.powerOffText
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_off_chip")
            )
        }

        // Voltage Level Filter Row (All Voltages / 33 kV / 11 kV)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = selectedVoltageFilter == VoltageLevelFilter.ALL,
                onClick = { onVoltageFilterChange(VoltageLevelFilter.ALL) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(stringResource(R.string.filter_voltage_all)) },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_voltage_all")
            )
            FilterChip(
                selected = selectedVoltageFilter == VoltageLevelFilter.KV_33,
                onClick = { onVoltageFilterChange(VoltageLevelFilter.KV_33) },
                label = { Text("33 kV ($kv33Count)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = gridColors.operatorContainer,
                    selectedLabelColor = gridColors.operatorText
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_voltage_33kv")
            )
            FilterChip(
                selected = selectedVoltageFilter == VoltageLevelFilter.KV_11,
                onClick = { onVoltageFilterChange(VoltageLevelFilter.KV_11) },
                label = { Text("11 kV ($kv11Count)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = gridColors.viewerContainer,
                    selectedLabelColor = gridColors.viewerText
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("filter_voltage_11kv")
            )
        }

        // Substation Name Filter Selector
        Box(modifier = Modifier.fillMaxWidth()) {
            val activeSubstationLabel = selectedSubstationFilter
                ?: stringResource(R.string.filter_substation_all)
            OutlinedButton(
                onClick = { substationMenuExpanded = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedSubstationFilter != null) {
                        gridColors.adminAccent.copy(alpha = 0.7f)
                    } else {
                        gridColors.cardBorder
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("filter_substation_dropdown")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Domain,
                            contentDescription = stringResource(R.string.cd_filter_substation),
                            tint = if (selectedSubstationFilter != null) {
                                gridColors.adminText
                            } else {
                                gridColors.mutedText
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${stringResource(R.string.substation_filter_prefix)}: $activeSubstationLabel",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selectedSubstationFilter != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                gridColors.mutedText
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ArrowDropDown,
                        contentDescription = null,
                        tint = gridColors.mutedText
                    )
                }
            }

            DropdownMenu(
                expanded = substationMenuExpanded,
                onDismissRequest = { substationMenuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "${stringResource(R.string.filter_substation_all)} ($totalCount)",
                            fontWeight = if (selectedSubstationFilter == null) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    trailingIcon = {
                        if (selectedSubstationFilter == null) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = gridColors.powerOnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = {
                        onSubstationFilterChange(null)
                        substationMenuExpanded = false
                    },
                    modifier = Modifier.testTag("substation_option_all")
                )

                availableSubstations.forEachIndexed { idx, (substationName, count) ->
                    val isSelected = selectedSubstationFilter.equals(substationName, ignoreCase = true)
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "$substationName ($count)",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = gridColors.powerOnAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        onClick = {
                            onSubstationFilterChange(substationName)
                            substationMenuExpanded = false
                        },
                        modifier = Modifier.testTag("substation_option_$idx")
                    )
                }
            }
        }

        // Active Filter Summary & Quick Reset Bar
        if (hasActiveFilters) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Showing $filteredCount of $totalCount feeders",
                    style = MaterialTheme.typography.labelMedium,
                    color = gridColors.mutedText
                )
                TextButton(
                    onClick = onClearAllFilters,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("clear_all_filters_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FilterAltOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.clear_filters_button),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun KpiStatTile(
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
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.Start
        ) {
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
fun OperatorFeederCard(
    feeder: Feeder,
    fallbackSubstationName: String,
    isBusy: Boolean,
    onRequestToggle: (Boolean) -> Unit,
    onEditOutageNote: () -> Unit,
    onEditDetails: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
    val resolvedSubstation = feeder.resolvedSubstation(fallbackSubstationName)
    val is33Kv = feeder.detectedVoltageLevel() == VoltageLevelFilter.KV_33
    val statusAccent by animateColorAsState(
        targetValue = if (feeder.powerOn) gridColors.powerOnAccent else gridColors.powerOffAccent,
        label = "operator_accent"
    )
    val statusContainer by animateColorAsState(
        targetValue = if (feeder.powerOn) gridColors.powerOnContainer else gridColors.powerOffContainer,
        label = "operator_container"
    )
    val statusText by animateColorAsState(
        targetValue = if (feeder.powerOn) gridColors.powerOnText else gridColors.powerOffText,
        label = "operator_text"
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, statusAccent.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // High-visibility left status rail
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .fillMaxHeight()
                    .background(statusAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header row: Voltage Pill + Code + Name + Substation + Area + Large ON/OFF Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (is33Kv) gridColors.operatorContainer else gridColors.viewerContainer,
                                border = BorderStroke(
                                    1.dp,
                                    (if (is33Kv) gridColors.operatorAccent else gridColors.viewerAccent).copy(alpha = 0.55f)
                                )
                            ) {
                                Text(
                                    text = feeder.voltageTag(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (is33Kv) gridColors.operatorText else gridColors.viewerText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (feeder.code.isNotBlank()) {
                                Text(
                                    text = feeder.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gridColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = feeder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (resolvedSubstation.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Domain,
                                    contentDescription = null,
                                    tint = gridColors.adminText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = resolvedSubstation,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = gridColors.adminText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (feeder.area.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = gridColors.mutedText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = feeder.area,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gridColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    // Tactile Power Switch with clear ON/OFF label
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val toggleLabel = if (feeder.powerOn) {
                            "Turn ${feeder.name} OFF"
                        } else {
                            "Turn ${feeder.name} ON"
                        }
                        Switch(
                            checked = feeder.powerOn,
                            onCheckedChange = { checked ->
                                if (!isBusy) onRequestToggle(checked)
                            },
                            enabled = !isBusy,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = gridColors.powerOnAccent,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = gridColors.powerOffAccent,
                                uncheckedBorderColor = gridColors.powerOffAccent
                            ),
                            modifier = Modifier
                                .semantics { contentDescription = toggleLabel }
                                .testTag("feeder_toggle_${feeder.id}")
                        )
                        Text(
                            text = if (feeder.powerOn) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusText
                        )
                    }
                }

                // Prominent Status Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusContainer,
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (feeder.powerOn) {
                            LivePulseDot(color = gridColors.powerOnAccent)
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = statusText,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.PowerOff,
                                contentDescription = null,
                                tint = statusText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = if (feeder.powerOn) {
                                stringResource(R.string.status_power_on)
                            } else {
                                stringResource(R.string.status_power_off)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusText
                        )
                    }
                }

                // Outage Reason & ETA Box (when OFF)
                if (!feeder.powerOn) {
                    OutageInfoBox(
                        reason = feeder.outageReason,
                        estimatedRestoration = feeder.estimatedRestoration,
                        editable = true,
                        onEditReasonClick = onEditOutageNote
                    )
                }

                // Footer: Last Updated + Edit/Delete Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = gridColors.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = formatFeederTimestamp(feeder.updatedAt, feeder.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = gridColors.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onEditDetails,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_feeder_${feeder.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = stringResource(R.string.cd_edit_feeder),
                                tint = gridColors.operatorText
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("delete_feeder_${feeder.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_feeder),
                                tint = gridColors.powerOffText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ViewerFeederCard(
    feeder: Feeder,
    fallbackSubstationName: String,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
    val resolvedSubstation = feeder.resolvedSubstation(fallbackSubstationName)
    val is33Kv = feeder.detectedVoltageLevel() == VoltageLevelFilter.KV_33
    val statusAccent = if (feeder.powerOn) gridColors.powerOnAccent else gridColors.powerOffAccent
    val statusContainer = if (feeder.powerOn) gridColors.powerOnContainer else gridColors.powerOffContainer
    val statusText = if (feeder.powerOn) gridColors.powerOnText else gridColors.powerOffText

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, statusAccent.copy(alpha = 0.6f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("viewer_feeder_card_${feeder.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(statusAccent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (is33Kv) gridColors.operatorContainer else gridColors.viewerContainer,
                                border = BorderStroke(
                                    1.dp,
                                    (if (is33Kv) gridColors.operatorAccent else gridColors.viewerAccent).copy(alpha = 0.55f)
                                )
                            ) {
                                Text(
                                    text = feeder.voltageTag(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (is33Kv) gridColors.operatorText else gridColors.viewerText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            if (feeder.code.isNotBlank()) {
                                Text(
                                    text = feeder.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = gridColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = feeder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (resolvedSubstation.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Domain,
                                    contentDescription = null,
                                    tint = gridColors.adminText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = resolvedSubstation,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = gridColors.adminText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (feeder.area.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = gridColors.mutedText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = feeder.area,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = gridColors.mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    // Big Glanceable ON / OFF Pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = statusAccent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (feeder.powerOn) Icons.Filled.Bolt else Icons.Filled.PowerOff,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (feeder.powerOn) "ON" else "OFF",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Status Detail Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = statusContainer,
                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (feeder.powerOn) {
                            LivePulseDot(color = gridColors.powerOnAccent)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(gridColors.powerOffAccent)
                            )
                        }
                        Text(
                            text = if (feeder.powerOn) {
                                "Power Supply Normal & Energized"
                            } else {
                                "Power Cut / Feeder Shutdown Active"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = statusText
                        )
                    }
                }

                // Outage Reason & ETA (Strictly Read-Only)
                if (!feeder.powerOn) {
                    OutageInfoBox(
                        reason = feeder.outageReason,
                        estimatedRestoration = feeder.estimatedRestoration,
                        editable = false,
                        onEditReasonClick = {}
                    )
                }

                // Last Updated Timestamp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccessTime,
                        contentDescription = null,
                        tint = gridColors.mutedText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.last_updated_prefix)}: ${
                            formatFeederTimestamp(feeder.updatedAt, feeder.createdAt)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = gridColors.mutedText
                    )
                }
            }
        }
    }
}

@Composable
private fun OutageInfoBox(
    reason: String,
    estimatedRestoration: String,
    editable: Boolean,
    onEditReasonClick: () -> Unit
) {
    val gridColors = LocalGridPulseColors.current
    val modifier = if (editable) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onEditReasonClick)
    } else {
        Modifier.fillMaxWidth()
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = gridColors.powerOffContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, gridColors.powerOffAccent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = gridColors.powerOffText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.outage_reason_label),
                        style = MaterialTheme.typography.labelSmall,
                        color = gridColors.powerOffText
                    )
                }
                if (editable) {
                    Text(
                        text = "Tap to edit",
                        style = MaterialTheme.typography.labelSmall,
                        color = gridColors.operatorText
                    )
                }
            }

            Text(
                text = reason.ifBlank { "No reason specified by substation operator" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (estimatedRestoration.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = gridColors.powerOffText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${stringResource(R.string.eta_label)}: $estimatedRestoration",
                        style = MaterialTheme.typography.labelMedium,
                        color = gridColors.powerOffText
                    )
                }
            }
        }
    }
}
