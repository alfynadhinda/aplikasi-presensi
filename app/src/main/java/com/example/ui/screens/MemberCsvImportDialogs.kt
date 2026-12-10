package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.CsvImportParseResult
import com.example.viewmodel.CsvImportProgress
import com.example.viewmodel.CsvImportReport

@Composable
fun CsvImportPreviewDialog(
    fileName: String,
    parseResult: CsvImportParseResult,
    importProgress: CsvImportProgress?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onStartImport: (fallbackPassword: String) -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var fallbackPassword by rememberSaveable(fileName) { mutableStateOf("bamper08") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val rowsWithoutPassword = parseResult.validRows.count { it.passwordFromCsv.isNullOrBlank() }
    val isImporting = importProgress != null

    AlertDialog(
        onDismissRequest = { if (!isImporting && !isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.UploadFile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Pratinjau Impor CSV") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "File: $fileName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = bamperColors.income.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bamperColors.income.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${parseResult.validRows.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = bamperColors.income
                            )
                            Text("Siap Diimpor", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = bamperColors.warning.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, bamperColors.warning.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${parseResult.skippedRows.size}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = bamperColors.warning
                            )
                            Text("Dilewati", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (parseResult.validRows.isNotEmpty()) {
                    OutlinedTextField(
                        value = fallbackPassword,
                        onValueChange = { fallbackPassword = it; localError = null },
                        enabled = !isImporting,
                        label = { Text("Password Default Cadangan (min. 6)") },
                        supportingText = {
                            Text(
                                if (rowsWithoutPassword > 0) {
                                    "Dipakai untuk $rowsWithoutPassword baris dengan kolom password_sementara kosong."
                                } else {
                                    "Semua baris valid sudah memiliki password masing-masing di CSV."
                                }
                            )
                        },
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { passwordVisible = !passwordVisible },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (passwordVisible) "Sembunyikan sandi" else "Tampilkan sandi"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("csv_default_password_input")
                    )
                }

                if (isImporting && importProgress != null) {
                    val progressFraction = if (importProgress.total > 0) {
                        importProgress.processed.toFloat() / importProgress.total.toFloat()
                    } else 0f
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Membuat akun ${importProgress.processed}/${importProgress.total}: @${importProgress.currentUsername}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (parseResult.validRows.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Daftar Akun Siap Diimpor",
                        style = MaterialTheme.typography.labelLarge
                    )
                    parseResult.validRows.take(15).forEach { row ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = row.fullName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${row.username} • ${if (row.passwordFromCsv != null) "Sandi CSV" else "Sandi Default"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                RoleBadgeChip(role = row.role)
                            }
                        }
                    }
                    if (parseResult.validRows.size > 15) {
                        Text(
                            text = "... dan ${parseResult.validRows.size - 15} akun valid lainnya.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (parseResult.skippedRows.isNotEmpty()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "Baris Dilewati (${parseResult.skippedRows.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = bamperColors.warning
                    )
                    parseResult.skippedRows.take(15).forEach { skipped ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bamperColors.warning.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, bamperColors.warning.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Baris ${skipped.rowNumber} (@${skipped.username})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = skipped.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (parseResult.skippedRows.size > 15) {
                        Text(
                            text = "... dan ${parseResult.skippedRows.size - 15} baris dilewati lainnya.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = fallbackPassword.trim()
                    if (rowsWithoutPassword > 0 && trimmed.length < 6) {
                        localError = "Password default minimal 6 karakter."
                    } else {
                        onStartImport(trimmed)
                    }
                },
                enabled = !isBusy && !isImporting && parseResult.validRows.isNotEmpty(),
                modifier = Modifier.testTag("confirm_csv_import_button")
            ) {
                Text(if (isImporting) "Mengimpor..." else "Impor ${parseResult.validRows.size} Akun")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy && !isImporting
            ) { Text("Batal") }
        }
    )
}

@Composable
fun CsvImportResultDialog(
    report: CsvImportReport,
    onDismiss: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val allSucceeded = report.skippedRows.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (allSucceeded) Icons.Filled.CheckCircleOutline else Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = if (allSucceeded) bamperColors.income else bamperColors.warning,
                modifier = Modifier.size(30.dp)
            )
        },
        title = { Text("Ringkasan Impor CSV") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${report.createdCount} akun baru berhasil dibuat (wajib ganti sandi saat login pertama).",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = bamperColors.income
                )
                if (report.skippedRows.isEmpty()) {
                    Text(
                        text = "Seluruh baris pada file CSV berhasil diproses tanpa kendala.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "${report.skippedRows.size} baris dilewati / gagal:",
                        style = MaterialTheme.typography.labelLarge,
                        color = bamperColors.warning
                    )
                    report.skippedRows.forEach { skipped ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = bamperColors.warning.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, bamperColors.warning.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Baris ${skipped.rowNumber} (@${skipped.username})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = skipped.reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_csv_import_report_button")
            ) {
                Text("Tutup")
            }
        }
    )
}
