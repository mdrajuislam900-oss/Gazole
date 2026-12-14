package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AccessRole
import com.example.data.Feeder
import com.example.data.LoggedInSession
import com.example.data.SubstationConfig
import com.example.report.DailyReportGenerator
import com.example.report.DailyStatusReport
import com.example.ui.theme.LocalGridPulseColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DailyReportDialog(
    config: SubstationConfig?,
    feeders: List<Feeder>,
    session: LoggedInSession,
    onDismiss: () -> Unit,
    onReportExported: (String) -> Unit
) {
    val isAuthorized = session.role == AccessRole.ADMIN || session.role == AccessRole.OPERATOR
    if (!isAuthorized) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val gridColors = LocalGridPulseColors.current

    val report = remember(config, feeders, session) {
        DailyReportGenerator.buildReport(
            config = config,
            feeders = feeders,
            session = session
        )
    }

    var isExporting by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    fun saveToUri(
        uri: Uri,
        formatLabel: String,
        writer: (java.io.OutputStream) -> Unit
    ) {
        scope.launch {
            isExporting = true
            statusBanner = null
            try {
                withContext(Dispatchers.IO) {
                    val stream = context.contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("Unable to open destination file.")
                    stream.use { output ->
                        writer(output)
                        output.flush()
                    }
                }
                val successMsg = "Daily $formatLabel report downloaded successfully."
                statusBanner = true to successMsg
                onReportExported(successMsg)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                val errorMsg = "Could not save $formatLabel report: ${e.localizedMessage ?: "Storage error"}"
                statusBanner = false to errorMsg
                onReportExported(errorMsg)
            } finally {
                isExporting = false
            }
        }
    }

    // Zero-permission Android Storage Access Framework launchers
    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            saveToUri(uri, "PDF") { out ->
                DailyReportGenerator.writePdf(report, out)
            }
        }
    }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            saveToUri(uri, "CSV") { out ->
                out.write(DailyReportGenerator.buildCsv(report).toByteArray(Charsets.UTF_8))
            }
        }
    }

    val txtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            saveToUri(uri, "Text") { out ->
                out.write(DailyReportGenerator.buildPlainText(report).toByteArray(Charsets.UTF_8))
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!isExporting) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, gridColors.cardBorder),
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 620.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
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
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = gridColors.operatorContainer,
                            border = BorderStroke(1.dp, gridColors.operatorAccent.copy(alpha = 0.5f))
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Summarize,
                                    contentDescription = null,
                                    tint = gridColors.operatorText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.daily_report_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = report.reportDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = gridColors.mutedText
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        enabled = !isExporting,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_daily_report_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.cd_close_report)
                        )
                    }
                }

                if (isExporting) {
                    LinearProgressIndicator(
                        color = gridColors.powerOnAccent,
                        trackColor = gridColors.elevatedSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                statusBanner?.let { (isSuccess, message) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSuccess) gridColors.powerOnContainer else gridColors.powerOffContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isSuccess) gridColors.powerOnAccent.copy(alpha = 0.6f)
                            else gridColors.powerOffAccent.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSuccess) gridColors.powerOnText else gridColors.powerOffText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Scrollable Report Preview
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportMetaCard(report = report)
                    ReportKpiStrip(report = report)
                    ReportFeederListSection(report = report)
                }

                HorizontalDivider(color = gridColors.cardBorder)

                // Download & Export Actions
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.daily_report_export_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = gridColors.mutedText
                    )

                    Button(
                        onClick = {
                            pdfLauncher.launch(DailyReportGenerator.suggestedFileName(report, "pdf"))
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("download_report_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.download_pdf_report),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                csvLauncher.launch(DailyReportGenerator.suggestedFileName(report, "csv"))
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, gridColors.cardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_report_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.download_csv_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                txtLauncher.launch(DailyReportGenerator.suggestedFileName(report, "txt"))
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, gridColors.cardBorder),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_report_txt_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Description,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.download_txt_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                val textSummary = DailyReportGenerator.buildPlainText(report)
                                val clipboard = context.getSystemService(ClipboardManager::class.java)
                                clipboard?.setPrimaryClip(
                                    ClipData.newPlainText("Daily 33/11 kV Feeder Report", textSummary)
                                )
                                val copiedMsg = "Daily status summary copied to clipboard."
                                statusBanner = true to copiedMsg
                                onReportExported(copiedMsg)
                            },
                            enabled = !isExporting,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, gridColors.operatorAccent.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_report_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = null,
                                tint = gridColors.operatorText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = stringResource(R.string.copy_summary_short),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = gridColors.operatorText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportMetaCard(report: DailyStatusReport) {
    val gridColors = LocalGridPulseColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = gridColors.elevatedSurface,
        border = BorderStroke(1.dp, gridColors.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = report.substationName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Generated: ${report.generatedAtLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = gridColors.mutedText
            )
            Text(
                text = "Prepared By: ${report.generatedByLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = gridColors.mutedText
            )
        }
    }
}

@Composable
private fun ReportKpiStrip(report: DailyStatusReport) {
    val gridColors = LocalGridPulseColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ReportKpiTile(
            label = "TOTAL",
            value = report.totalFeeders.toString(),
            containerColor = gridColors.elevatedSurface,
            valueColor = MaterialTheme.colorScheme.onSurface,
            borderColor = gridColors.cardBorder,
            modifier = Modifier.weight(1f)
        )
        ReportKpiTile(
            label = "ON",
            value = report.onCount.toString(),
            containerColor = gridColors.powerOnContainer,
            valueColor = gridColors.powerOnText,
            borderColor = gridColors.powerOnAccent.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f)
        )
        ReportKpiTile(
            label = "OFF",
            value = report.offCount.toString(),
            containerColor = gridColors.powerOffContainer,
            valueColor = gridColors.powerOffText,
            borderColor = gridColors.powerOffAccent.copy(alpha = 0.5f),
            modifier = Modifier.weight(1f)
        )
        ReportKpiTile(
            label = "UPTIME",
            value = "${report.availabilityPercent}%",
            containerColor = gridColors.elevatedSurface,
            valueColor = MaterialTheme.colorScheme.onSurface,
            borderColor = gridColors.cardBorder,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ReportKpiTile(
    label: String,
    value: String,
    containerColor: Color,
    valueColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    val gridColors = LocalGridPulseColors.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = gridColors.mutedText,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReportFeederListSection(report: DailyStatusReport) {
    val gridColors = LocalGridPulseColors.current

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "FEEDER STATUS BREAKDOWN (${report.feeders.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = gridColors.mutedText
        )

        if (report.feeders.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = gridColors.elevatedSurface,
                border = BorderStroke(1.dp, gridColors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No feeders are currently configured for this substation. You can still export a nil report.",
                    style = MaterialTheme.typography.bodySmall,
                    color = gridColors.mutedText,
                    modifier = Modifier.padding(14.dp)
                )
            }
        } else {
            report.feeders.forEachIndexed { index, feeder ->
                val isOn = feeder.powerOn
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isOn) gridColors.elevatedSurface else gridColors.powerOffContainer.copy(alpha = 0.45f),
                    border = BorderStroke(
                        1.dp,
                        if (isOn) gridColors.cardBorder else gridColors.powerOffAccent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${index + 1}. ${feeder.name}" +
                                    if (feeder.code.isNotBlank()) " [${feeder.code}]" else "",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isOn) gridColors.powerOnContainer else gridColors.powerOffContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (isOn) gridColors.powerOnAccent else gridColors.powerOffAccent
                                )
                            ) {
                                Text(
                                    text = if (isOn) "ON" else "OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isOn) gridColors.powerOnText else gridColors.powerOffText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val metaLine = buildString {
                            if (feeder.area.isNotBlank()) {
                                append("Area: ${feeder.area} • ")
                            }
                            append("Updated: ${formatFeederTimestamp(feeder.updatedAt, feeder.createdAt)}")
                        }
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = gridColors.mutedText
                        )

                        if (!isOn) {
                            val outageLine = buildString {
                                append("Reason: ${feeder.outageReason.ifBlank { "Not specified" }}")
                                if (feeder.estimatedRestoration.isNotBlank()) {
                                    append(" • ETA: ${feeder.estimatedRestoration}")
                                }
                            }
                            Text(
                                text = outageLine,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = gridColors.powerOffText
                            )
                        }
                    }
                }
            }
        }
    }
}
