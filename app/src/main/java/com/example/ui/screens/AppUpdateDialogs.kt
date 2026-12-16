package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppUpdateConfig
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.AppUpdateHelper
import com.example.util.formatDateTime

@Composable
fun AppUpdateStatusDialog(
    config: AppUpdateConfig?,
    checkedFromServer: Boolean,
    isSuperAdmin: Boolean,
    appUpdateNotificationCount: Int = 0,
    onDismiss: () -> Unit,
    onOpenDriveUrl: (String) -> Unit,
    onOpenManageUpdate: () -> Unit,
    onRequestClearUpdate: (() -> Unit)? = null
) {
    val bamperColors = LocalBamperColors.current
    val updateAvailable = AppUpdateHelper.isUpdateAvailable(
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME,
        remote = config
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("app_update_status_dialog"),
        icon = {
            Icon(
                imageVector = if (updateAvailable) Icons.Filled.SystemUpdate else Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (updateAvailable) MaterialTheme.colorScheme.primary else bamperColors.income
            )
        },
        title = {
            Text(
                text = when {
                    updateAvailable -> "Pembaruan Aplikasi Tersedia"
                    config == null -> "Cek Pembaruan Aplikasi"
                    else -> "Aplikasi Sudah Terbaru"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Versi Terpasang: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (config != null && config.latestVersionCode > 0L) {
                            Text(
                                text = "Versi Server: v${config.latestVersionName} (Build ${config.latestVersionCode})",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (updateAvailable) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Text(
                                text = "Belum ada rilis terbaru yang dipublikasikan oleh Super Admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (updateAvailable && config != null) {
                    Text(
                        text = "Unduh APK versi terbaru melalui tautan Google Drive resmi organisasi berikut, lalu pasang pembaruan di perangkat Anda.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (config.releaseNotes.isNotBlank()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Catatan Pembaruan",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = config.releaseNotes,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    val updatedMillis = config.updatedAt?.toDate()?.time ?: 0L
                    if (updatedMillis > 0L || config.updatedByName.isNotBlank()) {
                        Text(
                            text = buildString {
                                if (config.updatedByName.isNotBlank()) append("Dipublikasikan oleh ${config.updatedByName}")
                                if (updatedMillis > 0L) {
                                    if (isNotEmpty()) append(" • ")
                                    append(formatDateTime(updatedMillis))
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (config != null) {
                    Text(
                        text = if (checkedFromServer) {
                            "Anda sudah menggunakan versi aplikasi terbaru yang terdaftar di server."
                        } else {
                            "Versi terpasang sudah sama atau lebih baru dari versi server."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isSuperAdmin) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onOpenManageUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("open_manage_update_from_status_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Atur Versi & Link Google Drive")
                    }
                    val hasActiveUpdateOrNotifs =
                        (config != null && config.latestVersionCode > 0L) || appUpdateNotificationCount > 0
                    if (hasActiveUpdateOrNotifs && onRequestClearUpdate != null) {
                        OutlinedButton(
                            onClick = onRequestClearUpdate,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("status_dialog_clear_app_update_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Hapus Info & Notifikasi Update")
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (updateAvailable && config != null) {
                Button(
                    onClick = { onOpenDriveUrl(config.driveUrl) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("download_update_drive_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudDownload,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Unduh di Google Drive")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Tutup")
                }
            }
        },
        dismissButton = {
            if (updateAvailable) {
                TextButton(onClick = onDismiss) {
                    Text("Nanti")
                }
            }
        }
    )
}

@Composable
fun ManageAppUpdateDialog(
    existingConfig: AppUpdateConfig?,
    isBusy: Boolean,
    appUpdateNotificationCount: Int = 0,
    onDismiss: () -> Unit,
    onPublish: (
        versionCode: Long,
        versionName: String,
        driveUrl: String,
        releaseNotes: String,
        notifyMembers: Boolean
    ) -> Unit,
    onRequestClearUpdate: (() -> Unit)? = null
) {
    var versionName by rememberSaveable(existingConfig?.latestVersionName) {
        mutableStateOf(
            existingConfig?.latestVersionName?.takeIf { it.isNotBlank() } ?: BuildConfig.VERSION_NAME
        )
    }
    var versionCodeText by rememberSaveable(existingConfig?.latestVersionCode) {
        mutableStateOf(
            existingConfig?.latestVersionCode?.takeIf { it > 0L }?.toString()
                ?: (BuildConfig.VERSION_CODE + 1).toString()
        )
    }
    var driveUrl by rememberSaveable(existingConfig?.driveUrl) {
        mutableStateOf(existingConfig?.driveUrl.orEmpty())
    }
    var releaseNotes by rememberSaveable(existingConfig?.releaseNotes) {
        mutableStateOf(existingConfig?.releaseNotes.orEmpty())
    }
    var notifyMembers by rememberSaveable { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("manage_app_update_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Atur Pembaruan Aplikasi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Versi terpasang saat ini: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}). Unggah APK terbaru ke Google Drive lalu tempel tautannya di sini agar anggota mendapat notifikasi & banner update.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = versionName,
                        onValueChange = {
                            if (it.length <= 32) {
                                versionName = it
                                localError = null
                            }
                        },
                        label = { Text("Nama Versi") },
                        placeholder = { Text("1.1.0") },
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manage_update_version_name_input")
                    )
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { input ->
                            val digits = input.filter { it.isDigit() }.take(6)
                            versionCodeText = digits
                            localError = null
                        },
                        label = { Text("Kode Build") },
                        placeholder = { Text("2") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manage_update_version_code_input")
                    )
                }
                OutlinedTextField(
                    value = driveUrl,
                    onValueChange = {
                        if (it.length <= 500) {
                            driveUrl = it
                            localError = null
                        }
                    },
                    label = { Text("Tautan Google Drive APK") },
                    placeholder = { Text("https://drive.google.com/...") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_update_drive_url_input")
                )
                OutlinedTextField(
                    value = releaseNotes,
                    onValueChange = {
                        if (it.length <= 500) {
                            releaseNotes = it
                            localError = null
                        }
                    },
                    label = { Text("Catatan Rilis (Opsional)") },
                    placeholder = { Text("Perbaikan bug & penambahan fitur baru...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manage_update_notes_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kirim notifikasi ke anggota",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = notifyMembers,
                        onCheckedChange = { notifyMembers = it }
                    )
                }
                val hasActiveUpdateOrNotifs =
                    (existingConfig != null && existingConfig.latestVersionCode > 0L) || appUpdateNotificationCount > 0
                if (hasActiveUpdateOrNotifs && onRequestClearUpdate != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onRequestClearUpdate,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("manage_dialog_clear_app_update_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Hapus Info & Notifikasi Update")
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
                    val parsedCode = versionCodeText.trim().toLongOrNull()
                    val cleanName = versionName.trim()
                    val cleanUrl = driveUrl.trim()
                    when {
                        cleanName.isEmpty() || cleanName.length > 32 ->
                            localError = "Nama versi wajib diisi (1–32 karakter)."
                        parsedCode == null || parsedCode !in 1L..999999L ->
                            localError = "Kode build harus angka 1 sampai 999999."
                        !AppUpdateHelper.isValidUpdateUrl(cleanUrl) ->
                            localError = "Masukkan URL Google Drive yang valid (diawali https://)."
                        else -> onPublish(
                            parsedCode,
                            cleanName,
                            cleanUrl,
                            releaseNotes.trim(),
                            notifyMembers
                        )
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_app_update_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Publikasikan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun ClearAppUpdateConfirmationDialog(
    existingConfig: AppUpdateConfig?,
    appUpdateNotificationCount: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        modifier = Modifier.testTag("clear_app_update_confirm_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Hapus Info & Notifikasi Update?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val versionLabel = if (existingConfig != null && existingConfig.latestVersionCode > 0L) {
                    "v${existingConfig.latestVersionName} (Build ${existingConfig.latestVersionCode})"
                } else {
                    "yang tersisa"
                }
                Text(
                    text = "Tindakan ini akan membersihkan pembaruan aplikasi $versionLabel secara menyeluruh:",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Menghilangkan banner update di Beranda seluruh anggota\n" +
                        "• Menghapus status pembaruan di menu Cek Update Aplikasi\n" +
                        "• Menghapus ${if (appUpdateNotificationCount > 0) "$appUpdateNotificationCount notifikasi" else "seluruh notifikasi"} update di daftar lonceng",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_clear_app_update_button")
            ) {
                Text(if (isBusy) "Menghapus..." else "Hapus Sekarang")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
