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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DatabaseCleanupResult
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors

private const val RESET_CONFIRM_KEYWORD = "BERSIHKAN"

@Composable
fun ResetDatabaseConfirmationDialog(
    superAdminUsername: String,
    cleanupProgress: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    var keywordInput by rememberSaveable { mutableStateOf("") }
    val isKeywordValid = keywordInput.trim().equals(RESET_CONFIRM_KEYWORD, ignoreCase = true)

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Bersihkan Database Sekarang?") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Data Firestore yang dihapus permanen:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "• Seluruh akun anggota & akun Super Admin lain (selain sesi Anda saat ini)\n" +
                                "• Seluruh pemetaan username termasuk dokumen yatim di database\n" +
                                "• Seluruh agenda rapat dan daftar presensi QR\n" +
                                "• Seluruh transaksi kas (saldo & riwayat direset ke Rp 0)\n" +
                                "• Seluruh polling, suara pemilih, pengumuman, notifikasi & permintaan reset sandi\n" +
                                "• Seluruh riwayat Audit Log (dikosongkan hingga 0 catatan)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Tetap dipertahankan:",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Hanya akun Super Admin yang sedang login (@$superAdminUsername), pemetaan login-nya, dan bootstrap aplikasi yang disisakan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Catatan Firebase Authentication: Akun di menu Authentication Firebase Console tidak bisa dihapus langsung dari aplikasi Android. Panduan langkah bersihkannya + identitas aman akun Anda akan ditampilkan setelah proses selesai.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!cleanupProgress.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = cleanupProgress,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = keywordInput,
                        onValueChange = { keywordInput = it },
                        label = { Text("Ketik $RESET_CONFIRM_KEYWORD untuk melanjutkan") },
                        placeholder = { Text(RESET_CONFIRM_KEYWORD) },
                        singleLine = true,
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reset_database_confirm_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmReset,
                enabled = !isBusy && isKeywordValid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_reset_database_button")
            ) {
                Text(if (isBusy) "Membersihkan..." else "Hapus & Reset Sekarang")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Batal")
            }
        }
    )
}

@Composable
fun DatabaseCleanupResultDialog(
    result: DatabaseCleanupResult,
    onDismiss: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copiedNotice by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircleOutline,
                contentDescription = null,
                tint = bamperColors.income
            )
        },
        title = { Text("Database Firestore Bersih") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Seluruh data Firestore telah dibersihkan dan saldo kas kembali ke Rp 0. Verifikasi server memastikan hanya akun Super Admin aktif yang tersisa.",
                    style = MaterialTheme.typography.bodyMedium
                )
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
                        CleanupStatRow("Akun user Firestore dihapus", "${result.deletedUsersCount} akun")
                        CleanupStatRow("Pemetaan username dihapus", "${result.deletedUsernamesCount} dokumen")
                        CleanupStatRow("Agenda & presensi dihapus", "${result.deletedAgendasCount} agenda / ${result.deletedAttendancesCount} presensi")
                        CleanupStatRow("Transaksi kas dihapus", "${result.deletedTransactionsCount} mutasi (Kas: Rp 0)")
                        CleanupStatRow("Polling & suara dihapus", "${result.deletedPollsCount} polling / ${result.deletedVotesCount} suara")
                        CleanupStatRow("Pengumuman & notifikasi", "${result.deletedAnnouncementsCount} info / ${result.deletedNotificationsCount} notif")
                        CleanupStatRow("Permintaan reset sandi", "${result.deletedResetRequestsCount} permintaan")
                        CleanupStatRow("Audit log dihapus", "${result.deletedAuditLogsCount} catatan")
                        CleanupStatRow(
                            "Terverifikasi di server",
                            "${result.remainingUsersCount} akun / ${result.remainingUsernamesCount} username"
                        )
                    }
                }

                if (result.preservedAdminUid.isNotBlank() || result.preservedAdminAuthEmail.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_cleanup_guide_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Panduan Bersihkan Firebase Console → Authentication",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Akun lama yang sudah dihapus dari Firestore tidak dapat masuk/membaca data aplikasi. Jika Anda ingin menghapus daftar akun lama di menu Authentication Firebase Console juga:\n" +
                                    "1. Buka Firebase Console → Authentication → Users.\n" +
                                    "2. Hapus akun lama KECUALI akun Super Admin aktif di bawah ini:\n" +
                                    "• Username: @${result.preservedAdminUsername}\n" +
                                    "• Email Auth: ${result.preservedAdminAuthEmail}\n" +
                                    "• UID Aman: ${result.preservedAdminUid}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (result.preservedAdminAuthEmail.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(result.preservedAdminAuthEmail))
                                            copiedNotice = "Email Auth disalin ke clipboard."
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("copy_admin_auth_email_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin Email")
                                    }
                                }
                                if (result.preservedAdminUid.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(result.preservedAdminUid))
                                            copiedNotice = "UID Super Admin disalin ke clipboard."
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("copy_admin_uid_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salin UID")
                                    }
                                }
                            }
                            if (!copiedNotice.isNullOrBlank()) {
                                Text(
                                    text = copiedNotice.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bamperColors.income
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
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("close_cleanup_result_button")
            ) {
                Spacer(Modifier.width(4.dp))
                Text("Selesai")
            }
        }
    )
}

@Composable
private fun CleanupStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
