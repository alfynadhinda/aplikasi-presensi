package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AppUpdateConfig
import com.example.model.AuditLog
import com.example.model.PasswordResetRequest
import com.example.model.ResetRequestStatus
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.formatDateTime

enum class AuditCategoryFilter(val labelId: String) {
    ALL("Semua"),
    ACCOUNTS("Akun & Reset"),
    FINANCE("Keuangan"),
    AGENDA("Agenda & QR"),
    POLL_INFO("Polling & Info");

    fun matches(actionRaw: String): Boolean {
        if (this == ALL) return true
        val act = actionRaw.uppercase()
        return when (this) {
            ALL -> true
            ACCOUNTS -> act.contains("USER") || act.contains("ROLE") || act.contains("RESET") || act.contains("APP_UPDATE")
            FINANCE -> act.contains("TRANSACTION") || act.contains("FINANCE") || act.contains("KAS")
            AGENDA -> act.contains("AGENDA") || act.contains("QR") || act.contains("ATTENDANCE")
            POLL_INFO -> act.contains("POLL") || act.contains("ANNOUNCEMENT") || act.contains("NOTIF")
        }
    }
}

fun LazyListScope.superAdminAccountsSection(
    currentProfile: UserProfile,
    allUsersState: UiState<List<UserProfile>>,
    passwordResetRequestsState: UiState<List<PasswordResetRequest>>,
    appUpdateConfig: AppUpdateConfig?,
    appUpdateNotificationCount: Int = 0,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedRoleFilter: UserRole?,
    onRoleFilterChange: (UserRole?) -> Unit,
    onOpenCreateUser: () -> Unit,
    onOpenManageAppUpdate: () -> Unit,
    onRequestClearAppUpdate: () -> Unit = {},
    onOpenExportMembers: (List<UserProfile>, String) -> Unit,
    onOpenDownloadCsvTemplate: () -> Unit,
    onOpenImportCsv: () -> Unit,
    onEditUser: (UserProfile) -> Unit,
    onResetPassword: (UserProfile) -> Unit,
    onDeleteUser: (UserProfile) -> Unit,
    onResolveResetRequest: (PasswordResetRequest) -> Unit,
    onDeleteResetRequest: (PasswordResetRequest) -> Unit,
    onRequestDatabaseReset: () -> Unit,
    isBusy: Boolean
) {
    val users = (allUsersState as? UiState.Success)?.data ?: emptyList()
    val resetRequests = (passwordResetRequestsState as? UiState.Success)?.data ?: emptyList()
    val pendingResetCount = resetRequests.count { it.parsedStatus == ResetRequestStatus.PENDING }
    val filteredUsers = users.filter { user ->
        val matchesRole = selectedRoleFilter == null || user.parsedRole == selectedRoleFilter
        val matchesQuery = searchQuery.isBlank() ||
            user.fullName.contains(searchQuery, ignoreCase = true) ||
            user.username.contains(searchQuery, ignoreCase = true)
        matchesRole && matchesQuery
    }
    val exportFilterLabel = buildString {
        append(selectedRoleFilter?.labelId ?: "Semua Jabatan")
        if (searchQuery.isNotBlank()) append(" • \"${searchQuery.trim()}\"")
    }

    // 1. Summary Overview Card
    item(key = "admin_summary_card") {
        AdminAccountsSummaryCard(
            totalUsers = users.size,
            activeUsers = users.count { it.active },
            pendingPasswordChange = users.count { it.mustChangePassword },
            pendingResetRequests = pendingResetCount
        )
    }

    // 1b. App Update Publisher Card (Google Drive APK)
    item(key = "admin_app_update_card") {
        AdminAppUpdateCard(
            config = appUpdateConfig,
            appUpdateNotificationCount = appUpdateNotificationCount,
            isBusy = isBusy,
            onOpenManageUpdate = onOpenManageAppUpdate,
            onRequestClearUpdate = onRequestClearAppUpdate
        )
    }

    // 2. Password Reset Requests Queue
    item(key = "reset_requests_header") {
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Permintaan Reset Password",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            if (pendingResetCount > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = "$pendingResetCount Menunggu",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }

    when (passwordResetRequestsState) {
        UiState.Loading -> {
            item(key = "reset_loading") { CircularProgressIndicator() }
        }
        is UiState.Error -> {
            item(key = "reset_error") {
                EmptyStateCard(
                    icon = Icons.Filled.Key,
                    title = "Gagal Memuat Permintaan Reset",
                    subtitle = passwordResetRequestsState.message
                )
            }
        }
        is UiState.Success -> {
            if (resetRequests.isEmpty()) {
                item(key = "reset_empty") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada permintaan lupa password dari anggota atau pengurus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(resetRequests, key = { "reset_${it.id}" }) { req ->
                    val matchedUser = users.firstOrNull {
                        it.username.equals(req.username, ignoreCase = true)
                    }
                    val canResetMatched = matchedUser != null &&
                        matchedUser.id != currentProfile.id &&
                        matchedUser.parsedRole != UserRole.SUPER_ADMIN
                    PasswordResetRequestCard(
                        request = req,
                        canResetInApp = canResetMatched,
                        isBusy = isBusy,
                        onResetPassword = { if (canResetMatched && matchedUser != null) onResetPassword(matchedUser) },
                        onResolve = { onResolveResetRequest(req) },
                        onDelete = { onDeleteResetRequest(req) }
                    )
                }
            }
        }
    }

    // 3. User Management Header + Search + Role Filters
    item(key = "users_section_header") {
        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Filled.ManageAccounts,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Daftar Akun (${users.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            Button(
                onClick = onOpenCreateUser,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_user_button")
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tambah Akun")
            }
        }
        Spacer(Modifier.height(8.dp))
        val exportableUsers = filteredUsers.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onOpenExportMembers(exportableUsers, exportFilterLabel) },
                enabled = !isBusy && exportableUsers.isNotEmpty(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("download_members_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unduh Daftar (${exportableUsers.size})")
            }
            OutlinedButton(
                onClick = onOpenDownloadCsvTemplate,
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("download_member_csv_template_button")
            ) {
                Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Template CSV")
            }
            OutlinedButton(
                onClick = onOpenImportCsv,
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("import_members_csv_button")
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Impor CSV")
            }
        }
    }

    item(key = "users_search_and_filter") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Cari nama atau username...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = BamperTextFieldShape,
                colors = bamperOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_input")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedRoleFilter == null,
                    onClick = { onRoleFilterChange(null) },
                    label = { Text("Semua (${users.size})") }
                )
                UserRole.entries.forEach { roleItem ->
                    val count = users.count { it.parsedRole == roleItem }
                    FilterChip(
                        selected = selectedRoleFilter == roleItem,
                        onClick = {
                            onRoleFilterChange(if (selectedRoleFilter == roleItem) null else roleItem)
                        },
                        label = { Text("${roleItem.labelId} ($count)") }
                    )
                }
            }
        }
    }

    when (allUsersState) {
        UiState.Loading -> item(key = "users_loading") { CircularProgressIndicator() }
        is UiState.Error -> {
            item(key = "users_error") {
                EmptyStateCard(
                    icon = Icons.Filled.Group,
                    title = "Gagal Memuat Daftar Akun",
                    subtitle = allUsersState.message
                )
            }
        }
        is UiState.Success -> {
            if (filteredUsers.isEmpty()) {
                item(key = "users_filtered_empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.Group,
                        title = "Tidak Ada Akun Cocok",
                        subtitle = "Ubah kata kunci pencarian atau filter jabatan di atas."
                    )
                }
            } else {
                items(filteredUsers, key = { "user_${it.id}" }) { user ->
                    val isSelf = user.id == currentProfile.id
                    val canManageAccount = !isSelf && user.parsedRole != UserRole.SUPER_ADMIN
                    UserAdminCard(
                        user = user,
                        isSelf = isSelf,
                        canResetPassword = canManageAccount,
                        canDelete = canManageAccount,
                        isBusy = isBusy,
                        onEdit = { onEditUser(user) },
                        onResetPassword = { onResetPassword(user) },
                        onDelete = { onDeleteUser(user) }
                    )
                }
            }
        }
    }

    // 4. Danger Zone: Full Organization Database Cleanup (Keeping Super Admin)
    item(key = "admin_danger_zone_card") {
        Spacer(Modifier.height(8.dp))
        SuperAdminDangerZoneCard(
            isBusy = isBusy,
            onClickReset = onRequestDatabaseReset
        )
    }
}

fun LazyListScope.memberDirectorySection(
    currentProfile: UserProfile,
    allUsersState: UiState<List<UserProfile>>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedRoleFilter: UserRole?,
    onRoleFilterChange: (UserRole?) -> Unit,
    onOpenExportMembers: (List<UserProfile>, String) -> Unit,
    isBusy: Boolean
) {
    val allUsers = (allUsersState as? UiState.Success)?.data ?: emptyList()
    val nonSuperUsers = allUsers.filter { it.parsedRole != UserRole.SUPER_ADMIN }
    val activeRoleFilter = selectedRoleFilter?.takeIf { it != UserRole.SUPER_ADMIN }
    val filteredUsers = nonSuperUsers.filter { user ->
        val matchesRole = activeRoleFilter == null || user.parsedRole == activeRoleFilter
        val matchesQuery = searchQuery.isBlank() ||
            user.fullName.contains(searchQuery, ignoreCase = true) ||
            user.username.contains(searchQuery, ignoreCase = true)
        matchesRole && matchesQuery
    }
    val exportFilterLabel = buildString {
        append(activeRoleFilter?.labelId ?: "Semua Jabatan")
        if (searchQuery.isNotBlank()) append(" • \"${searchQuery.trim()}\"")
    }

    item(key = "directory_summary_card") {
        MemberDirectorySummaryCard(
            totalMembers = nonSuperUsers.size,
            activeMembers = nonSuperUsers.count { it.active },
            inactiveMembers = nonSuperUsers.count { !it.active }
        )
    }

    item(key = "directory_header_and_export") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Daftar Anggota (${nonSuperUsers.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Text(
                    text = "Akun Super Admin dikecualikan secara otomatis dari daftar & unduhan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onOpenExportMembers(filteredUsers, exportFilterLabel) },
                enabled = !isBusy && filteredUsers.isNotEmpty(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("unduh_members_directory_button")
            ) {
                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Unduh (${filteredUsers.size})")
            }
        }
    }

    item(key = "directory_search_and_filter") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                label = { Text("Cari nama atau username...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = BamperTextFieldShape,
                colors = bamperOutlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_directory_search_input")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = activeRoleFilter == null,
                    onClick = { onRoleFilterChange(null) },
                    label = { Text("Semua (${nonSuperUsers.size})") }
                )
                UserRole.entries.filter { it != UserRole.SUPER_ADMIN }.forEach { roleItem ->
                    val count = nonSuperUsers.count { it.parsedRole == roleItem }
                    FilterChip(
                        selected = activeRoleFilter == roleItem,
                        onClick = {
                            onRoleFilterChange(if (activeRoleFilter == roleItem) null else roleItem)
                        },
                        label = { Text("${roleItem.labelId} ($count)") }
                    )
                }
            }
        }
    }

    when (allUsersState) {
        UiState.Loading -> item(key = "directory_loading") { CircularProgressIndicator() }
        is UiState.Error -> {
            item(key = "directory_error") {
                EmptyStateCard(
                    icon = Icons.Filled.Group,
                    title = "Gagal Memuat Daftar Anggota",
                    subtitle = allUsersState.message
                )
            }
        }
        is UiState.Success -> {
            if (filteredUsers.isEmpty()) {
                item(key = "directory_empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.Group,
                        title = "Tidak Ada Anggota Cocok",
                        subtitle = "Ubah kata kunci pencarian atau filter jabatan di atas."
                    )
                }
            } else {
                items(filteredUsers, key = { "dir_${it.id}" }) { user ->
                    MemberDirectoryCard(
                        user = user,
                        isSelf = user.id == currentProfile.id
                    )
                }
            }
        }
    }
}

fun LazyListScope.auditLogsSection(
    auditLogsState: UiState<List<AuditLog>>,
    selectedCategory: AuditCategoryFilter,
    onCategoryChange: (AuditCategoryFilter) -> Unit,
    isBusy: Boolean,
    onOpenExportPdf: (List<AuditLog>, AuditCategoryFilter) -> Unit,
    onDeleteLog: (AuditLog) -> Unit,
    onRequestClearAllLogs: (List<AuditLog>) -> Unit
) {
    val logs = (auditLogsState as? UiState.Success)?.data ?: emptyList()

    item(key = "audit_overview_card") {
        val bamperColors = LocalBamperColors.current
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = bamperColors.cardShadowElevation,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Jejak Audit Organisasi",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${logs.size} catatan aktivitas penting tercatat (pembuatan/hapus akun, kas, QR, presensi, polling, dan reset password).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    item(key = "audit_filter_chips") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AuditCategoryFilter.entries.forEach { category ->
                val count = logs.count { category.matches(it.action) }
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { onCategoryChange(category) },
                    label = { Text("${category.labelId} ($count)") },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("audit_filter_${category.name.lowercase()}")
                )
            }
        }
    }

    when (auditLogsState) {
        UiState.Loading -> item(key = "audit_loading") { CircularProgressIndicator() }
        is UiState.Error -> {
            item(key = "audit_error") {
                EmptyStateCard(
                    icon = Icons.Filled.History,
                    title = "Gagal Memuat Audit Log",
                    subtitle = auditLogsState.message
                )
            }
        }
        is UiState.Success -> {
            val filteredLogs = logs.filter { selectedCategory.matches(it.action) }
            if (logs.isNotEmpty()) {
                item(key = "audit_actions_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenExportPdf(filteredLogs, selectedCategory) },
                            enabled = !isBusy && filteredLogs.isNotEmpty(),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("export_audit_logs_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Ekspor PDF (${filteredLogs.size})")
                        }
                        OutlinedButton(
                            onClick = { onRequestClearAllLogs(logs) },
                            enabled = !isBusy,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("clear_all_audit_logs_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Bersihkan Semua")
                        }
                    }
                }
            }
            if (filteredLogs.isEmpty()) {
                item(key = "audit_empty") {
                    EmptyStateCard(
                        icon = Icons.Filled.History,
                        title = "Belum Ada Catatan Audit",
                        subtitle = if (selectedCategory == AuditCategoryFilter.ALL) {
                            "Setiap pembuatan akun, perubahan kas, QR, dan edit presensi tercatat otomatis di sini."
                        } else {
                            "Tidak ada catatan audit pada kategori ${selectedCategory.labelId}."
                        }
                    )
                }
            } else {
                items(filteredLogs, key = { "audit_${it.id}" }) { log ->
                    AuditLogCard(
                        log = log,
                        isBusy = isBusy,
                        onDelete = { onDeleteLog(log) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAccountsSummaryCard(
    totalUsers: Int,
    activeUsers: Int,
    pendingPasswordChange: Int,
    pendingResetRequests: Int
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Ringkasan Pengelolaan Akun",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile(
                    label = "Total Akun",
                    value = totalUsers.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Aktif",
                    value = activeUsers.toString(),
                    accent = bamperColors.income,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Ganti Sandi",
                    value = pendingPasswordChange.toString(),
                    accent = bamperColors.warning,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Lupa Sandi",
                    value = pendingResetRequests.toString(),
                    accent = if (pendingResetRequests > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PasswordResetRequestCard(
    request: PasswordResetRequest,
    canResetInApp: Boolean,
    isBusy: Boolean,
    onResetPassword: () -> Unit,
    onResolve: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val isPending = request.parsedStatus == ResetRequestStatus.PENDING
    val statusColor = if (isPending) bamperColors.warning else bamperColors.income

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(
            1.dp,
            if (isPending) bamperColors.warning.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("password_reset_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.requesterName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "@${request.username} • ${formatDateTime(request.createdAt?.toDate()?.time ?: 0L)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = request.parsedStatus.labelId,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_reset_request_${request.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus permintaan reset ${request.username}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (request.contactOrNote.isNotBlank()) {
                Text(
                    text = "Catatan/Kontak: ${request.contactOrNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isPending) {
                Text(
                    text = if (canResetInApp) {
                        "Klik Reset Password untuk langsung mengganti sandi sementara akun @${request.username} di aplikasi."
                    } else {
                        "Akun @${request.username} tidak tersedia untuk reset otomatis atau merupakan akun Super Admin."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canResetInApp) {
                        Button(
                            onClick = onResetPassword,
                            enabled = !isBusy,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("reset_password_from_request_${request.id}")
                        ) {
                            Icon(Icons.Filled.LockReset, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Reset Password")
                        }
                    }
                    OutlinedButton(
                        onClick = onResolve,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("resolve_reset_request_${request.id}")
                    ) {
                        Icon(Icons.Filled.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tandai Selesai")
                    }
                }
            } else {
                Text(
                    text = "Ditindaklanjuti oleh ${request.resolvedByName ?: "Super Admin"} • ${formatDateTime(request.resolvedAt?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = bamperColors.income
                )
            }
        }
    }
}

@Composable
private fun UserAdminCard(
    user: UserProfile,
    isSelf: Boolean,
    canResetPassword: Boolean,
    canDelete: Boolean,
    isBusy: Boolean,
    onEdit: () -> Unit,
    onResetPassword: () -> Unit,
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
            .clickable(enabled = !isBusy, onClick = onEdit)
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
            if (canResetPassword) {
                IconButton(
                    onClick = onResetPassword,
                    enabled = !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reset_password_button_${user.username}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.LockReset,
                        contentDescription = "Reset password ${user.fullName}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            IconButton(
                onClick = onEdit,
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("edit_user_button_${user.username}")
            ) {
                Icon(
                    Icons.Filled.Edit,
                    contentDescription = if (isSelf) "Ubah username ${user.fullName}" else "Edit akun & username ${user.fullName}"
                )
            }
            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    enabled = !isBusy,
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
private fun MemberDirectorySummaryCard(
    totalMembers: Int,
    activeMembers: Int,
    inactiveMembers: Int
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Ringkasan Daftar Anggota",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricTile(
                    label = "Total Anggota",
                    value = totalMembers.toString(),
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Aktif",
                    value = activeMembers.toString(),
                    accent = bamperColors.income,
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricTile(
                    label = "Nonaktif",
                    value = inactiveMembers.toString(),
                    accent = if (inactiveMembers > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MemberDirectoryCard(
    user: UserProfile,
    isSelf: Boolean
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("member_directory_card_${user.username}")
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (user.active) {
                            bamperColors.income.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                        }
                    ) {
                        Text(
                            text = if (user.active) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (user.active) bamperColors.income else MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(
    log: AuditLog,
    isBusy: Boolean,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val actionColor = when {
        log.action.contains("DELETE", ignoreCase = true) -> MaterialTheme.colorScheme.error
        log.action.contains("CREATE", ignoreCase = true) -> bamperColors.income
        log.action.contains("RESET", ignoreCase = true) -> bamperColors.warning
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = actionColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = log.action,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = actionColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoleBadgeChip(role = log.parsedRole)
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_audit_log_${log.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus audit log ${log.action}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            Text(
                text = log.targetSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Oleh ${log.actorName} • ${formatDateTime(log.createdAt?.toDate()?.time ?: 0L)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SuperAdminDangerZoneCard(
    isBusy: Boolean,
    onClickReset: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("super_admin_danger_zone_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Zona Berbahaya • Reset Database",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = "Khusus Super Admin untuk membersihkan data uji coba",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = "Menghapus tuntas seluruh akun lain (termasuk Super Admin lama non-aktif & pemetaan username yatim), agenda & presensi, transaksi kas (saldo Rp 0), polling, pengumuman, notifikasi, permintaan reset sandi, dan Audit Log. Hanya akun Super Admin yang sedang login yang dipertahankan.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onClickReset,
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_reset_database_dialog_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Bersihkan Database (Sisakan Super Admin)")
            }
        }
    }
}

@Composable
private fun AdminAppUpdateCard(
    config: AppUpdateConfig?,
    appUpdateNotificationCount: Int,
    isBusy: Boolean,
    onOpenManageUpdate: () -> Unit,
    onRequestClearUpdate: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    val hasConfiguredUpdate = config != null && config.latestVersionCode > 0L
    val hasClearableUpdate = hasConfiguredUpdate || appUpdateNotificationCount > 0
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_app_update_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Pembaruan Aplikasi (Google Drive)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = when {
                            hasConfiguredUpdate ->
                                "Terdaftar: v${config!!.latestVersionName} (Build ${config.latestVersionCode}) • Terpasang: v${BuildConfig.VERSION_NAME}"
                            appUpdateNotificationCount > 0 ->
                                "Info rilis kosong, namun masih ada $appUpdateNotificationCount notifikasi update di lonceng."
                            else ->
                                "Belum diatur • Versi terpasang saat ini v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenManageUpdate,
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("open_app_update_admin_button")
            ) {
                Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (hasConfiguredUpdate) "Perbarui Versi & Link Drive" else "Atur Link Update Google Drive")
            }
            if (hasClearableUpdate) {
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
                        .testTag("clear_app_update_admin_button")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Info & Notifikasi Update")
                }
            }
        }
    }
}
