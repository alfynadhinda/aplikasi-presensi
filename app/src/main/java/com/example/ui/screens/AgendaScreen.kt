package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AgendaAttendanceRepository
import com.example.model.Agenda
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.ExportFormat
import com.example.model.RosterAttendanceItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.RoleBadgeChip
import com.example.ui.theme.LocalBamperColors
import com.example.util.formatDateTime
import com.example.util.generateQrBitmap
import java.util.Calendar

@Composable
fun AgendaScreen(
    profile: UserProfile,
    agendasState: UiState<List<Agenda>>,
    selectedAgendaForRoster: Agenda?,
    rosterAttendanceState: UiState<List<RosterAttendanceItem>>,
    allUsersState: UiState<List<UserProfile>>,
    auditLogsState: UiState<List<AuditLog>>,
    isBusy: Boolean,
    onCreateAgenda: (
        title: String,
        description: String,
        locationName: String,
        eventAtMillis: Long,
        qrActive: Boolean,
        onSuccess: (Agenda) -> Unit
    ) -> Unit,
    onToggleQrActive: (Agenda, Boolean) -> Unit,
    onRegenerateQrToken: (Agenda) -> Unit,
    onDeleteAgenda: (Agenda, onSuccess: () -> Unit) -> Unit,
    onOpenRoster: (Agenda?) -> Unit,
    onUpdateManualAttendance: (
        agenda: Agenda,
        targetMember: UserProfile,
        status: AttendanceStatus,
        note: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onCreateMemberAccount: (
        username: String,
        fullName: String,
        role: UserRole,
        temporaryPassword: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateUserRoleAndStatus: (
        targetUser: UserProfile,
        newRole: UserRole,
        active: Boolean,
        requirePasswordChange: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteUserAccount: (
        targetUser: UserProfile,
        onSuccess: () -> Unit
    ) -> Unit,
    onSaveAttendanceExport: (ExportFormat, Agenda) -> Unit,
    onShareAttendanceExport: (ExportFormat, Agenda) -> Unit
) {
    val role = profile.parsedRole
    val showAdminTab = role.canManageUsers || role.canViewAuditLogs
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Agenda & Presensi, 1 = Super Admin & Audit
    val effectiveSubTab = if (showAdminTab) subTab else 0

    var showCreateAgendaDialog by remember { mutableStateOf(false) }
    var qrPreviewAgendaId by remember { mutableStateOf<String?>(null) }
    var exportAgenda by remember { mutableStateOf<Agenda?>(null) }
    var deletingAgenda by remember { mutableStateOf<Agenda?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingUser by remember { mutableStateOf<UserProfile?>(null) }

    val agendas = (agendasState as? UiState.Success)?.data ?: emptyList()
    val qrPreviewAgenda = agendas.firstOrNull { it.id == qrPreviewAgendaId }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 116.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (effectiveSubTab == 0) "Agenda Rapat & Presensi" else "Panel Super Admin & Audit",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.semantics { heading() }
                    )
                    if (showAdminTab) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = effectiveSubTab == 0,
                                onClick = { subTab = 0 },
                                label = { Text("Agenda & QR") },
                                leadingIcon = {
                                    Icon(Icons.Filled.EventNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("subtab_agenda")
                            )
                            FilterChip(
                                selected = effectiveSubTab == 1,
                                onClick = { subTab = 1 },
                                label = { Text("Super Admin") },
                                leadingIcon = {
                                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("subtab_super_admin")
                            )
                        }
                    }
                }
            }

            if (effectiveSubTab == 0) {
                when (agendasState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            EmptyStateCard(
                                icon = Icons.Filled.EventNote,
                                title = "Gagal Memuat Agenda",
                                subtitle = agendasState.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (agendas.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.EventNote,
                                    title = "Belum Ada Agenda Rapat",
                                    subtitle = "Sekretaris, Ketua, atau Super Admin dapat membuat agenda beserta QR presensi di sini."
                                )
                            }
                        } else {
                            items(agendas, key = { it.id }) { agenda ->
                                AgendaCard(
                                    agenda = agenda,
                                    canManageQr = role.canManageAgendasAndQr,
                                    canEditRoster = role.canEditManualAttendance,
                                    canDelete = role.canDeleteAgendas,
                                    onShowQr = { qrPreviewAgendaId = agenda.id },
                                    onOpenRoster = { onOpenRoster(agenda) },
                                    onOpenExport = { exportAgenda = agenda },
                                    onDelete = { deletingAgenda = agenda }
                                )
                            }
                        }
                    }
                }
            } else {
                // Super Admin User Management & Audit Feed
                if (role.canManageUsers) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Manajemen Akun Anggota & Pengurus",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Button(
                                onClick = { showCreateUserDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("add_user_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tambah Akun")
                            }
                        }
                    }

                    when (allUsersState) {
                        UiState.Loading -> item { CircularProgressIndicator() }
                        is UiState.Error -> {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Filled.Group,
                                    title = "Gagal Memuat Daftar Akun",
                                    subtitle = allUsersState.message
                                )
                            }
                        }
                        is UiState.Success -> {
                            items(allUsersState.data, key = { it.id }) { user ->
                                val isSelf = user.id == profile.id
                                val canDeleteUser = !isSelf && user.parsedRole != UserRole.SUPER_ADMIN
                                UserAdminCard(
                                    user = user,
                                    isSelf = isSelf,
                                    canDelete = canDeleteUser,
                                    onEdit = { editingUser = user },
                                    onDelete = { deletingUser = user }
                                )
                            }
                        }
                    }
                }

                if (role.canViewAuditLogs) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Audit Log Aktivitas Penting",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                    when (auditLogsState) {
                        UiState.Loading -> item { CircularProgressIndicator() }
                        is UiState.Error -> {
                            item {
                                Text(auditLogsState.message, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        is UiState.Success -> {
                            if (auditLogsState.data.isEmpty()) {
                                item {
                                    EmptyStateCard(
                                        icon = Icons.Filled.History,
                                        title = "Belum Ada Catatan Audit",
                                        subtitle = "Setiap pembuatan akun, perubahan kas, QR, dan edit presensi tercatat di sini."
                                    )
                                }
                            } else {
                                items(auditLogsState.data, key = { it.id }) { log ->
                                    AuditLogCard(log = log)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (effectiveSubTab == 0 && role.canManageAgendasAndQr) {
            FloatingActionButton(
                onClick = { showCreateAgendaDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 104.dp)
                    .testTag("add_agenda_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Buat agenda rapat baru")
            }
        }
    }

    if (showCreateAgendaDialog) {
        CreateAgendaDialog(
            isBusy = isBusy,
            onDismiss = { showCreateAgendaDialog = false },
            onCreate = { title, desc, loc, millis, qrActive ->
                onCreateAgenda(title, desc, loc, millis, qrActive) { created ->
                    showCreateAgendaDialog = false
                    qrPreviewAgendaId = created.id
                }
            }
        )
    }

    qrPreviewAgenda?.let { agenda ->
        QrGeneratorDialog(
            agenda = agenda,
            onDismiss = { qrPreviewAgendaId = null },
            onToggleActive = { active -> onToggleQrActive(agenda, active) },
            onRegenerateToken = { onRegenerateQrToken(agenda) }
        )
    }

    selectedAgendaForRoster?.let { agenda ->
        RosterAttendanceSheet(
            agenda = agenda,
            rosterState = rosterAttendanceState,
            isBusy = isBusy,
            onDismiss = { onOpenRoster(null) },
            onUpdateMemberStatus = { targetMember, status, note, done ->
                onUpdateManualAttendance(agenda, targetMember, status, note, done)
            },
            onOpenExport = { exportAgenda = agenda }
        )
    }

    exportAgenda?.let { agenda ->
        ExportReportSheet(
            title = "Ekspor Rekap Presensi",
            subtitle = "Agenda: ${agenda.title}",
            onDismiss = { exportAgenda = null },
            onSave = { format -> onSaveAttendanceExport(format, agenda) },
            onShare = { format -> onShareAttendanceExport(format, agenda) }
        )
    }

    if (showCreateUserDialog) {
        CreateUserDialog(
            isBusy = isBusy,
            onDismiss = { showCreateUserDialog = false },
            onCreate = { username, fullName, userRole, tempPass ->
                onCreateMemberAccount(username, fullName, userRole, tempPass) {
                    showCreateUserDialog = false
                }
            }
        )
    }

    editingUser?.let { user ->
        val canDeleteUser = user.id != profile.id && user.parsedRole != UserRole.SUPER_ADMIN
        EditUserRoleDialog(
            targetUser = user,
            canDelete = canDeleteUser,
            isBusy = isBusy,
            onDismiss = { editingUser = null },
            onSave = { newRole, active, requirePassChange ->
                onUpdateUserRoleAndStatus(user, newRole, active, requirePassChange) {
                    editingUser = null
                }
            },
            onRequestDelete = {
                editingUser = null
                deletingUser = user
            }
        )
    }

    deletingUser?.let { user ->
        DeleteUserConfirmationDialog(
            targetUser = user,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) deletingUser = null },
            onConfirmDelete = {
                onDeleteUserAccount(user) {
                    deletingUser = null
                }
            }
        )
    }

    deletingAgenda?.let { agenda ->
        DeleteAgendaConfirmationDialog(
            agenda = agenda,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) deletingAgenda = null },
            onConfirmDelete = {
                onDeleteAgenda(agenda) {
                    if (qrPreviewAgendaId == agenda.id) qrPreviewAgendaId = null
                    if (exportAgenda?.id == agenda.id) exportAgenda = null
                    deletingAgenda = null
                }
            }
        )
    }
}

@Composable
private fun AgendaCard(
    agenda: Agenda,
    canManageQr: Boolean,
    canEditRoster: Boolean,
    canDelete: Boolean,
    onShowQr: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenExport: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(
            1.dp,
            if (agenda.qrActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = agenda.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (agenda.qrActive) {
                            bamperColors.income.copy(alpha = if (bamperColors.isDark) 0.16f else 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (agenda.qrActive) "QR Aktif" else "QR Ditutup",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (agenda.qrActive) bamperColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (canDelete) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_agenda_button_${agenda.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus agenda ${agenda.title}",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            if (agenda.description.isNotBlank()) {
                Text(
                    text = agenda.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${agenda.locationName} • ${formatDateTime(agenda.eventAt?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "${agenda.attendanceCount} anggota hadir • Dibuat oleh ${agenda.createdByName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            if (canManageQr || canEditRoster) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canManageQr) {
                        Button(
                            onClick = onShowQr,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("show_qr_button_${agenda.id}")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Kode QR")
                        }
                    }
                    if (canEditRoster) {
                        OutlinedButton(
                            onClick = onOpenRoster,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("edit_attendance_button_${agenda.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Presensi")
                        }
                    }
                    IconButton(
                        onClick = onOpenExport,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = "Ekspor rekap presensi PDF atau CSV")
                    }
                }
            }
        }
    }
}

@Composable
private fun QrGeneratorDialog(
    agenda: Agenda,
    onDismiss: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onRegenerateToken: () -> Unit
) {
    val payload = AgendaAttendanceRepository.buildQrPayload(agenda.id, agenda.qrToken)
    val qrBitmap: Bitmap? = remember(payload) { generateQrBitmap(payload, 640) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("QR Presensi: ${agenda.title}") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (qrBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Kode QR presensi agenda ${agenda.title}",
                            modifier = Modifier
                                .size(220.dp)
                                .padding(12.dp)
                        )
                    }
                }
                Text(
                    text = "Token: ${agenda.qrToken} • ${agenda.attendanceCount} hadir",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Izinkan scan anggota", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = agenda.qrActive, onCheckedChange = onToggleActive)
                }
                OutlinedButton(
                    onClick = onRegenerateToken,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Buat Token QR Baru")
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RosterAttendanceSheet(
    agenda: Agenda,
    rosterState: UiState<List<RosterAttendanceItem>>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUpdateMemberStatus: (UserProfile, AttendanceStatus, String, () -> Unit) -> Unit,
    onOpenExport: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<RosterAttendanceItem?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Presensi & Edit Manual", style = MaterialTheme.typography.titleLarge)
                    Text(agenda.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Super Admin dikecualikan dari daftar & rekap presensi.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onOpenExport) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ekspor")
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Cari nama atau username...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            when (rosterState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    Text(rosterState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val filtered = rosterState.data.filter {
                        searchQuery.isBlank() ||
                            it.user.fullName.contains(searchQuery, ignoreCase = true) ||
                            it.user.username.contains(searchQuery, ignoreCase = true)
                    }
                    LazyColumn(
                        modifier = Modifier.height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.user.id }) { item ->
                            val status = item.record?.parsedStatus
                            val badgeColor = when (status) {
                                AttendanceStatus.HADIR -> bamperColors.income
                                AttendanceStatus.IZIN -> bamperColors.warning
                                AttendanceStatus.TIDAK_HADIR -> bamperColors.expense
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shadowElevation = bamperColors.cardShadowElevation,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingItem = item }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.user.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "@${item.user.username} • ${item.user.parsedRole.labelId}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        item.record?.let { rec ->
                                            val extra = rec.note?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""
                                            Text(
                                                text = "${rec.parsedMethod.labelId}$extra",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = badgeColor.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = status?.labelId ?: "Belum Hadir",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingItem = item },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit presensi ${item.user.fullName}", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingItem?.let { item ->
        ManualAttendanceDialog(
            member = item.user,
            initialStatus = item.record?.parsedStatus ?: AttendanceStatus.HADIR,
            initialNote = item.record?.note.orEmpty(),
            isBusy = isBusy,
            onDismiss = { editingItem = null },
            onSave = { newStatus, note ->
                onUpdateMemberStatus(item.user, newStatus, note) {
                    editingItem = null
                }
            }
        )
    }
}

@Composable
private fun ManualAttendanceDialog(
    member: UserProfile,
    initialStatus: AttendanceStatus,
    initialNote: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (AttendanceStatus, String) -> Unit
) {
    var status by rememberSaveable { mutableStateOf(initialStatus) }
    var note by rememberSaveable { mutableStateOf(initialNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Koreksi Presensi Manual") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${member.fullName} (@${member.username})", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AttendanceStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.labelId) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Alasan / Catatan (misal: Kamera gagal scan / Izin kuliah)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, note) }, enabled = !isBusy) {
                Text(if (isBusy) "Menyimpan..." else "Simpan Presensi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun CreateAgendaDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, desc: String, loc: String, eventMillis: Long, qrActive: Boolean) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var locationName by rememberSaveable { mutableStateOf("Sekretariat BAMPER '08") }
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    var selectedHour by rememberSaveable { mutableIntStateOf(19) }
    var qrActive by rememberSaveable { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    val dayChoices = listOf(0 to "Hari Ini", 1 to "Besok", 2 to "Lusa", 7 to "+7 Hari")
    val hourChoices = listOf(9, 15, 19, 20)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Agenda & Pengingat") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; localError = null },
                    label = { Text("Judul Rapat / Kegiatan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agenda_title_input")
                )
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it; localError = null },
                    label = { Text("Lokasi Kegiatan") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Agenda Pembahasan") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilih Hari", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayChoices.forEach { (offset, label) ->
                        FilterChip(
                            selected = dayOffset == offset,
                            onClick = { dayOffset = offset },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Jam Mulai", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    hourChoices.forEach { hr ->
                        FilterChip(
                            selected = selectedHour == hr,
                            onClick = { selectedHour = hr },
                            label = { Text("${hr.toString().padStart(2, '0')}:00") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Aktifkan QR presensi langsung", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = qrActive, onCheckedChange = { qrActive = it })
                }
                if (!localError.isNullOrBlank()) {
                    Text(localError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        title.trim().length < 3 -> localError = "Judul agenda minimal 3 karakter."
                        locationName.trim().length < 2 -> localError = "Lokasi wajib diisi."
                        else -> {
                            val cal = Calendar.getInstance().apply {
                                add(Calendar.DAY_OF_YEAR, dayOffset)
                                set(Calendar.HOUR_OF_DAY, selectedHour)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onCreate(title.trim(), description.trim(), locationName.trim(), cal.timeInMillis, qrActive)
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_agenda_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan & Kirim Pengingat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun UserAdminCard(
    user: UserProfile,
    isSelf: Boolean,
    canDelete: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isSelf, onClick = onEdit)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isSelf) "${user.fullName} (Anda)" else user.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@${user.username}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RoleBadgeChip(role = user.parsedRole)
                    if (!user.active) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Nonaktif",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else if (user.mustChangePassword) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bamperColors.warning.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Belum Ganti Password",
                                style = MaterialTheme.typography.labelSmall,
                                color = bamperColors.warning,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            if (!isSelf) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_user_button_${user.username}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit hak akses ${user.fullName}")
                }
            }
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("delete_user_button_${user.username}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Hapus akun ${user.fullName}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(log: AuditLog) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(log.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                RoleBadgeChip(role = log.parsedRole)
            }
            Text(log.targetSummary, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Oleh ${log.actorName} • ${formatDateTime(log.createdAt?.toDate()?.time ?: 0L)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CreateUserDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (username: String, fullName: String, role: UserRole, tempPassword: String) -> Unit
) {
    var username by rememberSaveable { mutableStateOf("") }
    var fullName by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.ANGGOTA) }
    var tempPassword by rememberSaveable { mutableStateOf("bamper08") }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Akun Baru") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; localError = null },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; localError = null },
                    label = { Text("Username (huruf/angka/._)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tempPassword,
                    onValueChange = { tempPassword = it; localError = null },
                    label = { Text("Password Sementara (min. 6)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Pilih Jabatan / Role", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = { selectedRole = r },
                            label = { Text(r.labelId) }
                        )
                    }
                }
                Text(
                    text = selectedRole.badgeDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!localError.isNullOrBlank()) {
                    Text(localError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        fullName.trim().length < 2 -> localError = "Nama minimal 2 karakter."
                        username.trim().length < 3 -> localError = "Username minimal 3 karakter."
                        tempPassword.length < 6 -> localError = "Password sementara minimal 6 karakter."
                        else -> onCreate(username.trim(), fullName.trim(), selectedRole, tempPassword)
                    }
                },
                enabled = !isBusy
            ) { Text(if (isBusy) "Membuat..." else "Buat Akun") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun EditUserRoleDialog(
    targetUser: UserProfile,
    canDelete: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserRole, Boolean, Boolean) -> Unit,
    onRequestDelete: () -> Unit
) {
    var selectedRole by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.parsedRole) }
    var active by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.active) }
    var requirePassChange by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.mustChangePassword) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Akun @${targetUser.username}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(targetUser.fullName, style = MaterialTheme.typography.titleSmall)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Role / Jabatan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = { selectedRole = r },
                            label = { Text(r.labelId) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Akun Aktif", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wajib ganti password", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requirePassChange, onCheckedChange = { requirePassChange = it })
                }
                if (canDelete) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onRequestDelete,
                        enabled = !isBusy,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("edit_dialog_delete_user_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Hapus Akun Permanen")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selectedRole, active, requirePassChange) },
                enabled = !isBusy
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun DeleteUserConfirmationDialog(
    targetUser: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Hapus Akun Permanen?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Anda akan menghapus akun ${targetUser.fullName} (@${targetUser.username}) dengan peran ${targetUser.parsedRole.labelId}.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Semua data milik akun ini akan ikut dihapus permanen: profil, pemetaan username, seluruh catatan presensi rapat, suara polling, transaksi kas yang dicatat oleh akun ini, serta pengumuman dan notifikasi buatannya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_user_button")
            ) {
                Text(if (isBusy) "Menghapus..." else "Hapus Permanen")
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
private fun DeleteAgendaConfirmationDialog(
    agenda: Agenda,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Hapus Agenda Permanen?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = agenda.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Agenda rapat, kode QR presensi, seluruh catatan kehadiran anggota pada rapat ini, serta notifikasinya akan dihapus permanen. Tindakan ini tidak dapat dibatalkan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_agenda_button")
            ) {
                Text(if (isBusy) "Menghapus..." else "Hapus Permanen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}
