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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
    onCount: Int,
    offCount: Int,
    selectedFilter: FeederFilter,
    searchQuery: String,
    onFilterChange: (FeederFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Search & Filter Controls
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search feeder name, code, or area...") },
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
    isBusy: Boolean,
    onRequestToggle: (Boolean) -> Unit,
    onEditOutageNote: () -> Unit,
    onEditDetails: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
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
                // Header row: Name + Code + Large ON/OFF Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (feeder.code.isNotBlank()) {
                            Text(
                                text = feeder.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = gridColors.mutedText
                            )
                        }
                        Text(
                            text = feeder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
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
                        if (feeder.code.isNotBlank()) {
                            Text(
                                text = feeder.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = gridColors.mutedText
                            )
                        }
                        Text(
                            text = feeder.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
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
