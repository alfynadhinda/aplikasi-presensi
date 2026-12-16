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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.util.CsvImportParseResult
import com.example.util.CsvSkippedRow
import com.example.util.CsvValidMemberRow
import com.example.util.MemberCsvParser
import com.example.viewmodel.CsvImportProgress
import com.example.viewmodel.CsvImportReport
import com.example.data.AgendaAttendanceRepository
import com.example.data.AuthRepository
import com.example.data.DatabaseCleanupResult
import com.example.model.Agenda
import com.example.model.AppUpdateConfig
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.ExportFormat
import com.example.model.PasswordResetRequest
import com.example.model.ResetRequestStatus
import com.example.model.RosterAttendanceItem
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BamperDatePickerDialog
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.BamperTimePickerDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ExportReportSheet
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.LocalDateSelection
import com.example.util.ScheduleDateTimeHelper
import com.example.util.formatDateTime
import com.example.util.generateQrBitmap

@Composable
fun AgendaScreen(
    profile: UserProfile,
    agendasState: UiState<List<Agenda>>,
    selectedAgendaForRoster: Agenda?,
    rosterAttendanceState: UiState<List<RosterAttendanceItem>>,
    allUsersState: UiState<List<UserProfile>>,
    auditLogsState: UiState<List<AuditLog>>,
    passwordResetRequestsState: UiState<List<PasswordResetRequest>>,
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
    onUpdateUserAccount: (
        targetUser: UserProfile,
        newUsername: String,
        newRole: UserRole,
        active: Boolean,
        requirePasswordChange: Boolean,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteUserAccount: (
        targetUser: UserProfile,
        onSuccess: () -> Unit
    ) -> Unit,
    onResetMemberPassword: (
        targetUser: UserProfile,
        newTemporaryPassword: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onResolvePasswordResetRequest: (PasswordResetRequest) -> Unit,
    onDeletePasswordResetRequest: (PasswordResetRequest) -> Unit,
    onDeleteAuditLog: (log: AuditLog, onSuccess: () -> Unit) -> Unit,
    onClearAllAuditLogs: (logs: List<AuditLog>, onSuccess: () -> Unit) -> Unit,
    onSaveAuditLogsPdf: (logs: List<AuditLog>, filterLabel: String) -> Unit,
    onShareAuditLogsPdf: (logs: List<AuditLog>, filterLabel: String) -> Unit,
    onSaveAttendanceExport: (ExportFormat, Agenda) -> Unit,
    onShareAttendanceExport: (ExportFormat, Agenda) -> Unit,
    csvImportProgress: CsvImportProgress? = null,
    csvImportReport: CsvImportReport? = null,
    onSaveMembersExport: (ExportFormat, List<UserProfile>, String) -> Unit = { _, _, _ -> },
    onShareMembersExport: (ExportFormat, List<UserProfile>, String) -> Unit = { _, _, _ -> },
    onSaveMemberCsvTemplate: () -> Unit = {},
    onShareMemberCsvTemplate: () -> Unit = {},
    onImportMembersFromCsv: (
        validRows: List<CsvValidMemberRow>,
        preSkipped: List<CsvSkippedRow>,
        fallbackPassword: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onDismissCsvImportReport: () -> Unit = {},
    databaseCleanupProgress: String? = null,
    databaseCleanupResult: DatabaseCleanupResult? = null,
    onResetOrganizationDatabase: (onSuccess: () -> Unit) -> Unit = {},
    onDismissDatabaseCleanupResult: () -> Unit = {},
    appUpdateConfig: AppUpdateConfig? = null,
    appUpdateNotificationCount: Int = 0,
    onOpenManageAppUpdate: () -> Unit = {},
    onRequestClearAppUpdate: () -> Unit = {},
    focusedAgendaId: String? = null,
    onClearFocusedAgenda: () -> Unit = {},
    requestedSubTab: Int? = null,
    onClearRequestedSubTab: () -> Unit = {},
    onOpenScanQr: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val role = profile.parsedRole
    val showManageUsersTab = role.canManageUsers
    val showAuditLogTab = role.canViewAuditLogs
    val showMembersDirectoryTab = role.canViewMembersDirectory && !role.canManageUsers
    val showAdminChips = showManageUsersTab || showAuditLogTab || showMembersDirectoryTab
    var subTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Agenda, 1 = Kelola Akun, 2 = Audit Log, 3 = Daftar Anggota
    val effectiveSubTab = when {
        subTab == 1 && showManageUsersTab -> 1
        subTab == 2 && showAuditLogTab -> 2
        subTab == 3 && showMembersDirectoryTab -> 3
        else -> 0
    }

    var showCreateAgendaDialog by remember { mutableStateOf(false) }
    var detailAgendaId by remember { mutableStateOf<String?>(null) }
    var qrPreviewAgendaId by remember { mutableStateOf<String?>(null) }
    var exportAgenda by remember { mutableStateOf<Agenda?>(null) }
    var deletingAgenda by remember { mutableStateOf<Agenda?>(null) }
    var showCreateUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    var resettingPasswordUser by remember { mutableStateOf<UserProfile?>(null) }
    var deletingUser by remember { mutableStateOf<UserProfile?>(null) }
    var exportAuditLogsRequest by remember { mutableStateOf<Pair<List<AuditLog>, String>?>(null) }
    var deletingAuditLog by remember { mutableStateOf<AuditLog?>(null) }
    var clearingAuditLogs by remember { mutableStateOf<List<AuditLog>?>(null) }
    var exportMembersRequest by remember { mutableStateOf<Pair<List<UserProfile>, String>?>(null) }
    var showMemberTemplateSheet by remember { mutableStateOf(false) }
    var csvParsePreview by remember { mutableStateOf<Pair<String, CsvImportParseResult>?>(null) }
    var csvReadError by remember { mutableStateOf<String?>(null) }
    var showResetDatabaseDialog by remember { mutableStateOf(false) }
    var userSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedRoleFilter by rememberSaveable { mutableStateOf<UserRole?>(null) }
    var selectedAuditCategory by rememberSaveable { mutableStateOf(AuditCategoryFilter.ALL) }

    val existingUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val displayName = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) c.getString(0) else null
                    } ?: "daftar_anggota.csv"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.readBytes()
                    } ?: throw IllegalStateException("Gagal membaca isi file CSV.")
                    if (bytes.size > 2 * 1024 * 1024) {
                        throw IllegalArgumentException("Ukuran file CSV maksimal 2 MB.")
                    }
                    val text = bytes.toString(Charsets.UTF_8)
                    val existingSet = existingUsers.map { it.username }.toSet()
                    displayName to MemberCsvParser.parse(text, existingSet)
                }
            }
            loaded.onSuccess { (fileName, parsed) ->
                if (!parsed.headerError.isNullOrBlank()) {
                    csvReadError = parsed.headerError
                } else if (parsed.validRows.isEmpty() && parsed.skippedRows.isEmpty()) {
                    csvReadError = "File CSV tidak memiliki baris data anggota."
                } else {
                    csvParsePreview = fileName to parsed
                }
            }.onFailure { err ->
                csvReadError = err.message ?: "Gagal membaca file CSV."
            }
        }
    }

    val agendas = (agendasState as? UiState.Success)?.data ?: emptyList()
    val detailAgenda = agendas.firstOrNull { it.id == detailAgendaId }
    val qrPreviewAgenda = agendas.firstOrNull { it.id == qrPreviewAgendaId }
    val pendingResetCount = ((passwordResetRequestsState as? UiState.Success)?.data ?: emptyList())
        .count { it.parsedStatus == ResetRequestStatus.PENDING }

    LaunchedEffect(focusedAgendaId, agendas) {
        val targetId = focusedAgendaId ?: return@LaunchedEffect
        if (agendas.any { it.id == targetId }) {
            subTab = 0
            detailAgendaId = targetId
            onClearFocusedAgenda()
        }
    }

    LaunchedEffect(requestedSubTab, showManageUsersTab, showMembersDirectoryTab, showAuditLogTab) {
        val target = requestedSubTab ?: return@LaunchedEffect
        when (target) {
            1 -> if (showManageUsersTab) subTab = 1
            2 -> if (showAuditLogTab) subTab = 2
            3 -> if (showMembersDirectoryTab) subTab = 3 else if (showManageUsersTab) subTab = 1
            else -> subTab = 0
        }
        onClearRequestedSubTab()
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val showCreateAgendaFab = effectiveSubTab == 0 && role.canManageAgendasAndQr

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = navBarBottom + if (showCreateAgendaFab) 180.dp else 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when (effectiveSubTab) {
                                1 -> "Kelola Akun"
                                2 -> "Audit Log"
                                3 -> "Daftar Anggota"
                                else -> "Agenda & Presensi"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = when (effectiveSubTab) {
                                1 -> "Atur akun anggota & reset password"
                                2 -> "Riwayat aktivitas organisasi"
                                3 -> "Lihat & unduh daftar anggota (PDF / Excel)"
                                else -> "Jadwal rapat & rekap kehadiran"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (showAdminChips) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = effectiveSubTab == 0,
                                onClick = { subTab = 0 },
                                label = { Text("Agenda") },
                                leadingIcon = {
                                    Icon(Icons.Filled.EventNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("subtab_agenda")
                            )
                            if (showMembersDirectoryTab) {
                                FilterChip(
                                    selected = effectiveSubTab == 3,
                                    onClick = { subTab = 3 },
                                    label = { Text("Daftar Anggota") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_members_directory")
                                )
                            }
                            if (showManageUsersTab) {
                                FilterChip(
                                    selected = effectiveSubTab == 1,
                                    onClick = { subTab = 1 },
                                    label = {
                                        Text(
                                            if (pendingResetCount > 0) "Kelola Akun ($pendingResetCount)"
                                            else "Kelola Akun"
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Filled.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_super_admin")
                                )
                            }
                            if (showAuditLogTab) {
                                FilterChip(
                                    selected = effectiveSubTab == 2,
                                    onClick = { subTab = 2 },
                                    label = { Text("Audit Log") },
                                    leadingIcon = {
                                        Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("subtab_audit_log")
                                )
                            }
                        }
                    }
                }
            }

            when (effectiveSubTab) {
                0 -> {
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
                                        subtitle = "Sekretaris, Wakil Ketua, Ketua, atau Super Admin dapat membuat agenda beserta QR presensi di sini."
                                    )
                                }
                            } else {
                                items(agendas, key = { it.id }) { agenda ->
                                    AgendaCard(
                                        agenda = agenda,
                                        canManageQr = role.canManageAgendasAndQr,
                                        canEditRoster = role.canEditManualAttendance,
                                        canDelete = role.canDeleteAgendas,
                                        onClick = { detailAgendaId = agenda.id },
                                        onShowQr = { qrPreviewAgendaId = agenda.id },
                                        onOpenRoster = { onOpenRoster(agenda) },
                                        onOpenExport = { exportAgenda = agenda },
                                        onDelete = { deletingAgenda = agenda }
                                    )
                                }
                            }
                        }
                    }
                }
                1 -> {
                    superAdminAccountsSection(
                        currentProfile = profile,
                        allUsersState = allUsersState,
                        passwordResetRequestsState = passwordResetRequestsState,
                        appUpdateConfig = appUpdateConfig,
                        appUpdateNotificationCount = appUpdateNotificationCount,
                        searchQuery = userSearchQuery,
                        onSearchQueryChange = { userSearchQuery = it },
                        selectedRoleFilter = selectedRoleFilter,
                        onRoleFilterChange = { selectedRoleFilter = it },
                        onOpenCreateUser = { showCreateUserDialog = true },
                        onOpenManageAppUpdate = onOpenManageAppUpdate,
                        onRequestClearAppUpdate = onRequestClearAppUpdate,
                        onOpenExportMembers = { usersList, label ->
                            exportMembersRequest = usersList to label
                        },
                        onOpenDownloadCsvTemplate = { showMemberTemplateSheet = true },
                        onOpenImportCsv = {
                            csvPickerLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "application/csv",
                                    "text/plain",
                                    "*/*"
                                )
                            )
                        },
                        onEditUser = { editingUser = it },
                        onResetPassword = { resettingPasswordUser = it },
                        onDeleteUser = { deletingUser = it },
                        onResolveResetRequest = onResolvePasswordResetRequest,
                        onDeleteResetRequest = onDeletePasswordResetRequest,
                        onRequestDatabaseReset = { showResetDatabaseDialog = true },
                        isBusy = isBusy
                    )
                }
                2 -> {
                    auditLogsSection(
                        auditLogsState = auditLogsState,
                        selectedCategory = selectedAuditCategory,
                        onCategoryChange = { selectedAuditCategory = it },
                        isBusy = isBusy,
                        onOpenExportPdf = { filteredLogs, category ->
                            exportAuditLogsRequest = filteredLogs to category.labelId
                        },
                        onDeleteLog = { deletingAuditLog = it },
                        onRequestClearAllLogs = { allLogs -> clearingAuditLogs = allLogs }
                    )
                }
                3 -> {
                    memberDirectorySection(
                        currentProfile = profile,
                        allUsersState = allUsersState,
                        searchQuery = userSearchQuery,
                        onSearchQueryChange = { userSearchQuery = it },
                        selectedRoleFilter = selectedRoleFilter,
                        onRoleFilterChange = { selectedRoleFilter = it },
                        onOpenExportMembers = { usersList, label ->
                            exportMembersRequest = usersList to label
                        },
                        isBusy = isBusy
                    )
                }
            }
        }

        if (showCreateAgendaFab) {
            FloatingActionButton(
                onClick = { showCreateAgendaDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 20.dp, bottom = 108.dp)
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

    detailAgenda?.let { agenda ->
        AgendaDetailBottomSheet(
            agenda = agenda,
            canManageQr = role.canManageAgendasAndQr,
            canEditRoster = role.canEditManualAttendance,
            canDelete = role.canDeleteAgendas,
            canScanQr = role.canScanQrForSelf,
            onDismiss = { detailAgendaId = null },
            onShowQr = {
                detailAgendaId = null
                qrPreviewAgendaId = agenda.id
            },
            onOpenRoster = {
                detailAgendaId = null
                onOpenRoster(agenda)
            },
            onOpenExport = {
                detailAgendaId = null
                exportAgenda = agenda
            },
            onOpenScanQr = {
                detailAgendaId = null
                onOpenScanQr()
            },
            onDelete = {
                detailAgendaId = null
                deletingAgenda = agenda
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
        val canManageTarget = user.id != profile.id && user.parsedRole != UserRole.SUPER_ADMIN
        EditUserRoleDialog(
            targetUser = user,
            canManageTarget = canManageTarget,
            isBusy = isBusy,
            onDismiss = { editingUser = null },
            onSave = { newUsername, newRole, active, requirePassChange ->
                onUpdateUserAccount(user, newUsername, newRole, active, requirePassChange) {
                    editingUser = null
                }
            },
            onRequestResetPassword = {
                editingUser = null
                resettingPasswordUser = user
            },
            onRequestDelete = {
                editingUser = null
                deletingUser = user
            }
        )
    }

    resettingPasswordUser?.let { user ->
        ResetUserPasswordDialog(
            targetUser = user,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) resettingPasswordUser = null },
            onConfirmReset = { newTempPassword ->
                onResetMemberPassword(user, newTempPassword) {
                    resettingPasswordUser = null
                }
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

    exportAuditLogsRequest?.let { (logsToExport, filterLabel) ->
        ExportReportSheet(
            title = "Ekspor PDF Audit Log",
            subtitle = "Filter aktif: $filterLabel (${logsToExport.size} catatan)",
            showCsvOptions = false,
            onDismiss = { exportAuditLogsRequest = null },
            onSave = { onSaveAuditLogsPdf(logsToExport, filterLabel) },
            onShare = { onShareAuditLogsPdf(logsToExport, filterLabel) }
        )
    }

    deletingAuditLog?.let { log ->
        DeleteAuditLogConfirmationDialog(
            log = log,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) deletingAuditLog = null },
            onConfirmDelete = {
                onDeleteAuditLog(log) {
                    deletingAuditLog = null
                }
            }
        )
    }

    clearingAuditLogs?.let { logs ->
        ClearAllAuditLogsConfirmationDialog(
            totalCount = logs.size,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) clearingAuditLogs = null },
            onConfirmClear = {
                onClearAllAuditLogs(logs) {
                    clearingAuditLogs = null
                }
            }
        )
    }

    exportMembersRequest?.let { (usersToExport, filterLabel) ->
        val sanitizedUsers = usersToExport.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        ExportReportSheet(
            title = "Unduh Daftar Anggota",
            subtitle = "Filter: $filterLabel (${sanitizedUsers.size} anggota, tanpa Super Admin)",
            showPdfOptions = true,
            showCsvOptions = false,
            showXlsxOptions = true,
            onDismiss = { exportMembersRequest = null },
            onSave = { format -> onSaveMembersExport(format, sanitizedUsers, filterLabel) },
            onShare = { format -> onShareMembersExport(format, sanitizedUsers, filterLabel) }
        )
    }

    if (showMemberTemplateSheet) {
        ExportReportSheet(
            title = "Template CSV Impor Anggota",
            subtitle = "Kolom wajib: username, nama_lengkap, role (opsional), password_sementara (opsional). Role valid: ANGGOTA, BENDAHARA_RT, BENDAHARA, SEKRETARIS, WAKIL_KETUA, KETUA.",
            showPdfOptions = false,
            showCsvOptions = true,
            onDismiss = { showMemberTemplateSheet = false },
            onSave = { onSaveMemberCsvTemplate() },
            onShare = { onShareMemberCsvTemplate() }
        )
    }

    csvParsePreview?.let { (fileName, parseResult) ->
        CsvImportPreviewDialog(
            fileName = fileName,
            parseResult = parseResult,
            importProgress = csvImportProgress,
            isBusy = isBusy,
            onDismiss = { csvParsePreview = null },
            onStartImport = { fallbackPassword ->
                onImportMembersFromCsv(
                    parseResult.validRows,
                    parseResult.skippedRows,
                    fallbackPassword
                ) {
                    csvParsePreview = null
                }
            }
        )
    }

    csvImportReport?.let { report ->
        CsvImportResultDialog(
            report = report,
            onDismiss = onDismissCsvImportReport
        )
    }

    csvReadError?.let { errMsg ->
        AlertDialog(
            onDismissRequest = { csvReadError = null },
            title = { Text("File CSV Tidak Valid") },
            text = { Text(errMsg, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(onClick = { csvReadError = null }) { Text("Tutup") }
            }
        )
    }

    if (showResetDatabaseDialog) {
        ResetDatabaseConfirmationDialog(
            superAdminUsername = profile.username,
            cleanupProgress = databaseCleanupProgress,
            isBusy = isBusy,
            onDismiss = { if (!isBusy) showResetDatabaseDialog = false },
            onConfirmReset = {
                onResetOrganizationDatabase {
                    showResetDatabaseDialog = false
                }
            }
        )
    }

    databaseCleanupResult?.let { cleanupResult ->
        DatabaseCleanupResultDialog(
            result = cleanupResult,
            onDismiss = onDismissDatabaseCleanupResult
        )
    }
}

@Composable
private fun AgendaCard(
    agenda: Agenda,
    canManageQr: Boolean,
    canEditRoster: Boolean,
    canDelete: Boolean,
    onClick: () -> Unit,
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
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                shape = BamperTextFieldShape,
                colors = bamperOutlinedTextFieldColors(),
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
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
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

    val initialDate = remember { ScheduleDateTimeHelper.addDaysToToday(0) }
    var selectedYear by rememberSaveable { mutableIntStateOf(initialDate.year) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(initialDate.month0Based) }
    var selectedDay by rememberSaveable { mutableIntStateOf(initialDate.dayOfMonth) }
    var selectedHour by rememberSaveable { mutableIntStateOf(19) }
    var selectedMinute by rememberSaveable { mutableIntStateOf(0) }
    var qrActive by rememberSaveable { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val currentDate = LocalDateSelection(selectedYear, selectedMonth, selectedDay)
    val dayOffset = ScheduleDateTimeHelper.dayOffsetFromToday(currentDate)
    val dayChoices = listOf(0 to "Hari Ini", 1 to "Besok", 2 to "Lusa", 7 to "+7 Hari")
    val quickTimes = listOf(
        9 to 0,
        15 to 0,
        19 to 0,
        19 to 30,
        20 to 0
    )
    val isCustomDate = dayOffset !in dayChoices.map { it.first }
    val isCustomTime = (selectedHour to selectedMinute) !in quickTimes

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
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agenda_title_input")
                )
                OutlinedTextField(
                    value = locationName,
                    onValueChange = { locationName = it; localError = null },
                    label = { Text("Lokasi Kegiatan") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Agenda Pembahasan") },
                    maxLines = 2,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tanggal Kegiatan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayChoices.forEach { (offset, label) ->
                        FilterChip(
                            selected = dayOffset == offset,
                            onClick = {
                                val nextDate = ScheduleDateTimeHelper.addDaysToToday(offset)
                                selectedYear = nextDate.year
                                selectedMonth = nextDate.month0Based
                                selectedDay = nextDate.dayOfMonth
                            },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    FilterChip(
                        selected = isCustomDate,
                        onClick = { showDatePicker = true },
                        label = { Text("Kalender") },
                        leadingIcon = {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("agenda_custom_date_chip")
                    )
                }
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("agenda_pick_date_button")
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = ScheduleDateTimeHelper.formatDateWithDay(currentDate),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Ubah",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Jam Mulai", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${ScheduleDateTimeHelper.formatClockTime(selectedHour, selectedMinute)} WIB",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickTimes.forEach { (hr, min) ->
                        FilterChip(
                            selected = selectedHour == hr && selectedMinute == min,
                            onClick = {
                                selectedHour = hr
                                selectedMinute = min
                            },
                            label = { Text(ScheduleDateTimeHelper.formatClockTime(hr, min)) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                    FilterChip(
                        selected = isCustomTime,
                        onClick = { showTimePicker = true },
                        label = { Text("Jam Bebas") },
                        leadingIcon = {
                            Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("agenda_custom_time_chip")
                    )
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("agenda_pick_time_button")
                ) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Atur Jam & Menit (${ScheduleDateTimeHelper.formatClockTime(selectedHour, selectedMinute)})",
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Atur",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Jadwal Terpilih",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = ScheduleDateTimeHelper.formatAgendaSchedulePreview(
                                date = currentDate,
                                hour = selectedHour,
                                minute = selectedMinute
                            ),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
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
                            val eventMillis = ScheduleDateTimeHelper.combineLocalDateAndTime(
                                date = currentDate,
                                hour = selectedHour,
                                minute = selectedMinute
                            )
                            onCreate(title.trim(), description.trim(), locationName.trim(), eventMillis, qrActive)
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

    if (showDatePicker) {
        BamperDatePickerDialog(
            initialDate = currentDate,
            onDismiss = { showDatePicker = false },
            onConfirm = { picked ->
                selectedYear = picked.year
                selectedMonth = picked.month0Based
                selectedDay = picked.dayOfMonth
                showDatePicker = false
            }
        )
    }

    if (showTimePicker) {
        BamperTimePickerDialog(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            onDismiss = { showTimePicker = false },
            onConfirm = { hr, min ->
                selectedHour = hr
                selectedMinute = min
                showTimePicker = false
            }
        )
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
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it; localError = null },
                    label = { Text("Username (huruf/angka/._)") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tempPassword,
                    onValueChange = { tempPassword = it; localError = null },
                    label = { Text("Password Sementara (min. 6)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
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
    canManageTarget: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, UserRole, Boolean, Boolean) -> Unit,
    onRequestResetPassword: () -> Unit,
    onRequestDelete: () -> Unit
) {
    var usernameInput by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.username) }
    var selectedRole by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.parsedRole) }
    var active by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.active) }
    var requirePassChange by rememberSaveable(targetUser.id) { mutableStateOf(targetUser.mustChangePassword) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("edit_user_dialog"),
        title = { Text("Edit Akun @${targetUser.username}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(targetUser.fullName, style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = usernameInput,
                    onValueChange = {
                        if (it.length <= 32) {
                            usernameInput = it.lowercase()
                            localError = null
                        }
                    },
                    label = { Text("Username (Khusus Super Admin)") },
                    supportingText = {
                        Text("Login tetap memakai password pengguna saat ini; pemetaan username otomatis dipindahkan.")
                    },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_user_username_input")
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text("Role / Jabatan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UserRole.entries.forEach { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = { if (canManageTarget) selectedRole = r },
                            enabled = canManageTarget || selectedRole == r,
                            label = { Text(r.labelId) }
                        )
                    }
                }
                if (!canManageTarget) {
                    Text(
                        text = "Jabatan dan status aktif akun Super Admin ini terkunci demi keamanan sistem.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Akun Aktif", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = active,
                        onCheckedChange = { if (canManageTarget) active = it },
                        enabled = canManageTarget
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Wajib ganti password", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = requirePassChange, onCheckedChange = { requirePassChange = it })
                }
                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (canManageTarget) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    OutlinedButton(
                        onClick = onRequestResetPassword,
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("edit_dialog_reset_password_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LockReset,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Password Akun")
                    }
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
                onClick = {
                    val cleanUsername = AuthRepository.normalizeUsername(usernameInput)
                    if (!AuthRepository.isValidUsername(cleanUsername)) {
                        localError = "Username minimal 3 karakter (huruf kecil, angka, '.', '_', '-')."
                    } else {
                        val effectiveRole = if (canManageTarget) selectedRole else targetUser.parsedRole
                        val effectiveActive = if (canManageTarget) active else targetUser.active
                        onSave(cleanUsername, effectiveRole, effectiveActive, requirePassChange)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_edit_user_button")
            ) { Text("Simpan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun ResetUserPasswordDialog(
    targetUser: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmReset: (String) -> Unit
) {
    var temporaryPassword by rememberSaveable(targetUser.id) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Reset Password @${targetUser.username}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${targetUser.fullName} (${targetUser.parsedRole.labelId})",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Masukkan sandi sementara baru. Akun, jabatan, dan seluruh riwayat presensi/polling tetap tersimpan, dan pengguna wajib mengganti sandi saat login berikutnya.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = temporaryPassword,
                    onValueChange = { temporaryPassword = it; localError = null },
                    label = { Text("Password Sementara Baru (min. 6)") },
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
                        .testTag("reset_user_temp_password_input")
                )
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
                    val trimmed = temporaryPassword.trim()
                    if (trimmed.length < 6) {
                        localError = "Password sementara minimal 6 karakter."
                    } else {
                        onConfirmReset(trimmed)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("confirm_reset_user_password_button")
            ) {
                Text(if (isBusy) "Mereset..." else "Simpan Sandi Baru")
            }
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

@Composable
private fun DeleteAuditLogConfirmationDialog(
    log: AuditLog,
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
        title = { Text("Hapus Catatan Audit?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = log.action,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = log.targetSummary,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Catatan audit ini akan dihapus permanen dari database dan tidak dapat dikembalikan.",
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
                modifier = Modifier.testTag("confirm_delete_audit_log_button")
            ) {
                Text(if (isBusy) "Menghapus..." else "Hapus")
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
private fun ClearAllAuditLogsConfirmationDialog(
    totalCount: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmClear: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.DeleteSweep,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Bersihkan Semua Audit Log?") },
        text = {
            Text(
                text = "Seluruh $totalCount catatan audit log yang tersimpan akan dihapus permanen dari database. Pastikan Anda sudah mengekspor laporan PDF terlebih dahulu jika masih diperlukan.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmClear,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_clear_all_audit_logs_button")
            ) {
                Text(if (isBusy) "Membersihkan..." else "Bersihkan Semua")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgendaDetailBottomSheet(
    agenda: Agenda,
    canManageQr: Boolean,
    canEditRoster: Boolean,
    canDelete: Boolean,
    canScanQr: Boolean,
    onDismiss: () -> Unit,
    onShowQr: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenExport: () -> Unit,
    onOpenScanQr: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detail Agenda Rapat",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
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
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (agenda.qrActive) bamperColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = agenda.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Waktu: ${formatDateTime(agenda.eventAt?.toDate()?.time ?: 0L)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Lokasi: ${agenda.locationName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Kehadiran: ${agenda.attendanceCount} anggota hadir",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Dibuat oleh: ${agenda.createdByName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Pembahasan & Keterangan",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = agenda.description.ifBlank { "Tidak ada keterangan pembahasan tambahan." },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (canScanQr && agenda.qrActive) {
                Button(
                    onClick = onOpenScanQr,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan QR Presensi Sekarang")
                }
            }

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
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Daftar Hadir")
                        }
                    }
                }
                if (canEditRoster) {
                    OutlinedButton(
                        onClick = onOpenExport,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ekspor Rekap Presensi (PDF / CSV)")
                    }
                }
            }

            if (canDelete) {
                OutlinedButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Agenda Permanen")
                }
            }
        }
    }
}

