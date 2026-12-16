package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HowToVote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AuthRepository
import com.example.model.Agenda
import com.example.model.Announcement
import com.example.model.AppNotification
import com.example.model.AppUpdateConfig
import com.example.model.FinanceSummary
import com.example.model.FinanceTransaction
import com.example.model.MainTab
import com.example.model.Poll
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.BamperEmblemImage
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FinanceWaveChart
import com.example.ui.components.RoleBadgeChip
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.theme.LocalBamperColors
import com.example.util.AppUpdateHelper
import com.example.util.formatDateTime
import com.example.util.formatRupiah

@Composable
fun HomeScreen(
    profile: UserProfile,
    themeMode: ThemeMode,
    financeSummaryState: UiState<FinanceSummary>,
    transactionsState: UiState<List<FinanceTransaction>>,
    agendasState: UiState<List<Agenda>>,
    pollsState: UiState<List<Poll>>,
    notificationsState: UiState<List<AppNotification>>,
    announcementsState: UiState<List<Announcement>>,
    isBusy: Boolean,
    isProfileBusy: Boolean = false,
    appUpdateConfig: AppUpdateConfig? = null,
    dismissedAppUpdateVersionKey: String? = null,
    isCheckingAppUpdate: Boolean = false,
    onNavigateTab: (MainTab) -> Unit,
    onOpenScanQr: () -> Unit,
    onOpenMembersDirectory: () -> Unit = {},
    onOpenChangePassword: () -> Unit,
    onUpdateOwnProfile: (newName: String, newUsername: String?, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onCheckAppUpdate: () -> Unit = {},
    onOpenAppUpdateDetails: () -> Unit = {},
    onDismissAppUpdateBanner: (AppUpdateConfig) -> Unit = {},
    onOpenDriveUrl: (String) -> Unit = {},
    onOpenManageAppUpdate: () -> Unit = {},
    onChangeThemeMode: (ThemeMode) -> Unit,
    onCreateAnnouncement: (title: String, body: String, pinned: Boolean, onSuccess: () -> Unit) -> Unit,
    onToggleAnnouncementPinned: (Announcement, Boolean) -> Unit,
    onDeleteAnnouncement: (Announcement) -> Unit,
    onRemoveNotification: (AppNotification) -> Unit,
    onClearAllNotifications: (List<AppNotification>, onSuccess: () -> Unit) -> Unit,
    onNotificationClick: (AppNotification) -> Unit,
    focusedAnnouncementId: String? = null,
    onClearFocusedAnnouncement: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    var showAllAnnouncementsSheet by remember { mutableStateOf(false) }
    var showCreateAnnouncementDialog by remember { mutableStateOf(false) }
    var detailAnnouncement by remember { mutableStateOf<Announcement?>(null) }

    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()
    val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
    val summary = (financeSummaryState as? UiState.Success)?.data ?: FinanceSummary()
    val transactions = (transactionsState as? UiState.Success)?.data ?: emptyList()
    val agendas = (agendasState as? UiState.Success)?.data ?: emptyList()
    val polls = (pollsState as? UiState.Success)?.data ?: emptyList()

    LaunchedEffect(focusedAnnouncementId, announcements) {
        val targetId = focusedAnnouncementId ?: return@LaunchedEffect
        val match = announcements.firstOrNull { it.id == targetId }
        if (match != null) {
            detailAnnouncement = match
            onClearFocusedAnnouncement()
        }
    }

    val upcomingAgenda = agendas.firstOrNull { it.qrActive } ?: agendas.firstOrNull()
    val activePoll = polls.firstOrNull { it.active } ?: polls.firstOrNull()
    val canCreateAnnouncements = profile.parsedRole.canCreateAnnouncements
    val canScanQr = profile.parsedRole.canScanQrForSelf

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = navBarBottom + 116.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Brand & Profile Bar
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = bamperColors.cardShadowElevation,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BamperEmblemImage(size = 54.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = profile.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            RoleBadgeChip(role = profile.parsedRole)
                        }

                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notifications_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notifications.isNotEmpty()) {
                                        Badge { Text("${notifications.size.coerceAtMost(99)}") }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = stringResource(R.string.cd_notifications)
                                )
                            }
                        }

                        IconButton(
                            onClick = { showProfileSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("profile_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = stringResource(R.string.cd_profile_settings)
                            )
                        }
                    }
                }
            }

            // First-login / Password Change Alert Banner
            if (profile.mustChangePassword) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = bamperColors.warning.copy(alpha = if (bamperColors.isDark) 0.16f else 0.10f),
                        border = BorderStroke(1.dp, bamperColors.warning)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = bamperColors.warning
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ganti Password Awal",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Password sementara dari Admin belum diganti.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(onClick = onOpenChangePassword) {
                                Text("Ganti")
                            }
                        }
                    }
                }
            }

            // App Update Available Banner (Google Drive)
            if (
                AppUpdateHelper.isUpdateBannerVisible(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    remote = appUpdateConfig,
                    dismissedVersionKey = dismissedAppUpdateVersionKey
                ) && appUpdateConfig != null
            ) {
                item(key = "app_update_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAppUpdateDetails)
                            .testTag("home_app_update_banner")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 10.dp, end = 6.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Update v${appUpdateConfig.latestVersionName} Tersedia",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = appUpdateConfig.releaseNotes.ifBlank {
                                            "Unduh APK terbaru resmi melalui Google Drive."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onDismissAppUpdateBanner(appUpdateConfig) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dismiss_app_update_banner_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Tutup banner pembaruan",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(end = 8.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = onOpenAppUpdateDetails,
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Lihat Detail")
                                }
                                Spacer(Modifier.width(6.dp))
                                Button(
                                    onClick = { onOpenDriveUrl(appUpdateConfig.driveUrl) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("banner_download_update_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudDownload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Unduh APK")
                                }
                            }
                        }
                    }
                }
            }

            // Role Portal Quick Actions
            item {
                Text(
                    text = "Akses Cepat ${profile.parsedRole.labelId}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(8.dp))
                if (!canScanQr) {
                    // Super Admin: 2x2 grid without Scan QR
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionCard(
                                icon = Icons.Filled.Campaign,
                                title = "Pengumuman",
                                subtitle = "Siarkan info",
                                onClick = { showCreateAnnouncementDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionCard(
                                icon = Icons.Filled.QrCode2,
                                title = "QR & Hadir",
                                subtitle = "Buat QR rapat",
                                onClick = { onNavigateTab(MainTab.AGENDA) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionCard(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "Kelola Kas",
                                subtitle = "Catat mutasi",
                                onClick = { onNavigateTab(MainTab.FINANCE) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionCard(
                                icon = Icons.Filled.AdminPanelSettings,
                                title = "Super Admin",
                                subtitle = "Akun & Audit",
                                onClick = { onNavigateTab(MainTab.AGENDA) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else if (profile.parsedRole.canViewMembersDirectory) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionCard(
                                icon = Icons.Filled.QrCodeScanner,
                                title = "Scan QR",
                                subtitle = "Presensi rapat",
                                onClick = onOpenScanQr,
                                modifier = Modifier.weight(1f)
                            )
                            if (profile.parsedRole.canRecordFinance) {
                                QuickActionCard(
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    title = "Kelola Kas",
                                    subtitle = "Catat mutasi",
                                    onClick = { onNavigateTab(MainTab.FINANCE) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                QuickActionCard(
                                    icon = Icons.Filled.QrCode2,
                                    title = "QR & Hadir",
                                    subtitle = "Kelola rapat",
                                    onClick = { onNavigateTab(MainTab.AGENDA) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionCard(
                                icon = Icons.Filled.Campaign,
                                title = "Pengumuman",
                                subtitle = "Kirim info",
                                onClick = { showCreateAnnouncementDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                            QuickActionCard(
                                icon = Icons.Filled.Group,
                                title = "Daftar Anggota",
                                subtitle = "Lihat & unduh",
                                onClick = onOpenMembersDirectory,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_action_members_directory")
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionCard(
                            icon = Icons.Filled.QrCodeScanner,
                            title = "Scan QR",
                            subtitle = "Presensi rapat",
                            onClick = onOpenScanQr,
                            modifier = Modifier.weight(1f)
                        )
                        if (profile.parsedRole.canRecordFinance) {
                            QuickActionCard(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "Kelola Kas",
                                subtitle = "Catat mutasi",
                                onClick = { onNavigateTab(MainTab.FINANCE) },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (profile.parsedRole.canManageAgendasAndQr) {
                            QuickActionCard(
                                icon = Icons.Filled.QrCode2,
                                title = "QR & Hadir",
                                subtitle = "Kelola rapat",
                                onClick = { onNavigateTab(MainTab.AGENDA) },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            QuickActionCard(
                                icon = Icons.Filled.HowToVote,
                                title = "Polling",
                                subtitle = "Beri suara",
                                onClick = { onNavigateTab(MainTab.POLLS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (canCreateAnnouncements) {
                            QuickActionCard(
                                icon = Icons.Filled.Campaign,
                                title = "Pengumuman",
                                subtitle = "Kirim info",
                                onClick = { showCreateAnnouncementDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Organizational Announcements Section (Visible to all active users)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pengumuman Organisasi",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (announcements.isNotEmpty()) {
                            TextButton(
                                onClick = { showAllAnnouncementsSheet = true },
                                modifier = Modifier.testTag("view_all_announcements_button")
                            ) {
                                Text("Semua (${announcements.size})")
                            }
                        }
                        if (canCreateAnnouncements) {
                            OutlinedButton(
                                onClick = { showCreateAnnouncementDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("create_announcement_button")
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Buat")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                when (announcementsState) {
                    UiState.Loading -> {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = bamperColors.cardShadowElevation,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            }
                        }
                    }
                    is UiState.Error -> {
                        EmptyStateCard(
                            icon = Icons.Filled.Campaign,
                            title = "Gagal Memuat Pengumuman",
                            subtitle = announcementsState.message
                        )
                    }
                    is UiState.Success -> {
                        if (announcements.isEmpty()) {
                            EmptyStateCard(
                                icon = Icons.Filled.Campaign,
                                title = "Belum Ada Pengumuman",
                                subtitle = "Pengumuman resmi dari Super Admin, Ketua, Wakil Ketua, Sekretaris, Bendahara, atau Bendahara RT akan tampil langsung di sini."
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                announcements.take(2).forEach { ann ->
                                    AnnouncementCard(
                                        announcement = ann,
                                        canModify = profile.parsedRole == UserRole.SUPER_ADMIN || ann.authorUid == profile.id,
                                        maxBodyLines = 3,
                                        onClick = { detailAnnouncement = ann },
                                        onTogglePin = { onToggleAnnouncementPinned(ann, !ann.pinned) },
                                        onDelete = { onDeleteAnnouncement(ann) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Finance Transparency Hero Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shadowElevation = bamperColors.cardShadowElevation,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateTab(MainTab.FINANCE) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Transparansi Kas Organisasi",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Lihat Semua →",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatRupiah(summary.balance),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        FinanceWaveChart(transactions = transactions)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Total Masuk", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(summary.totalIncome), style = MaterialTheme.typography.titleSmall, color = bamperColors.income)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Keluar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(summary.totalExpense), style = MaterialTheme.typography.titleSmall, color = bamperColors.expense)
                            }
                        }
                    }
                }
            }

            // Upcoming Agenda Spotlight
            item {
                Text(
                    text = "Agenda & Pengingat Rapat",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(8.dp))
                if (upcomingAgenda == null) {
                    EmptyStateCard(
                        icon = Icons.Filled.EventAvailable,
                        title = "Belum Ada Agenda Rapat",
                        subtitle = "Agenda yang dibuat oleh Sekretaris, Wakil Ketua, atau Ketua akan muncul di sini beserta pengingat otomatis."
                    )
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shadowElevation = bamperColors.cardShadowElevation,
                        border = BorderStroke(
                            1.dp,
                            if (upcomingAgenda.qrActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTab(MainTab.AGENDA) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = upcomingAgenda.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (upcomingAgenda.qrActive) {
                                        bamperColors.income.copy(alpha = if (bamperColors.isDark) 0.2f else 0.12f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = if (upcomingAgenda.qrActive) "QR Aktif" else "Terjadwal",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (upcomingAgenda.qrActive) bamperColors.income else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = "${formatDateTime(upcomingAgenda.eventAt?.toDate()?.time ?: 0L)} • ${upcomingAgenda.locationName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${upcomingAgenda.attendanceCount} anggota tercatat hadir",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Open Poll Spotlight
            item {
                Text(
                    text = "Polling Terbuka Terbaru",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() }
                )
                Spacer(Modifier.height(8.dp))
                if (activePoll == null) {
                    EmptyStateCard(
                        icon = Icons.Filled.HowToVote,
                        title = "Belum Ada Polling Aktif",
                        subtitle = "Suara dan komentar anggota akan ditampilkan secara terbuka saat polling dibuat."
                    )
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shadowElevation = bamperColors.cardShadowElevation,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTab(MainTab.POLLS) }
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(activePoll.question, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${activePoll.totalVotes} suara terkumpul • ${if (activePoll.active) "Sedang Berlangsung" else "Selesai"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAllAnnouncementsSheet) {
        AnnouncementsBottomSheet(
            announcements = announcements,
            currentProfile = profile,
            onDismiss = { showAllAnnouncementsSheet = false },
            onOpenCreate = {
                showAllAnnouncementsSheet = false
                showCreateAnnouncementDialog = true
            },
            onOpenDetail = { ann ->
                showAllAnnouncementsSheet = false
                detailAnnouncement = ann
            },
            onTogglePin = { ann, pinned -> onToggleAnnouncementPinned(ann, pinned) },
            onDelete = { ann -> onDeleteAnnouncement(ann) }
        )
    }

    detailAnnouncement?.let { ann ->
        val canModify = profile.parsedRole == UserRole.SUPER_ADMIN || ann.authorUid == profile.id
        AnnouncementDetailDialog(
            announcement = ann,
            canModify = canModify,
            onDismiss = { detailAnnouncement = null },
            onTogglePin = {
                val nextPinned = !ann.pinned
                onToggleAnnouncementPinned(ann, nextPinned)
                detailAnnouncement = ann.copy(pinned = nextPinned)
            },
            onDelete = {
                onDeleteAnnouncement(ann)
                detailAnnouncement = null
            }
        )
    }

    if (showCreateAnnouncementDialog) {
        CreateAnnouncementDialog(
            isBusy = isBusy,
            onDismiss = { showCreateAnnouncementDialog = false },
            onCreate = { title, body, pinned ->
                onCreateAnnouncement(title, body, pinned) {
                    showCreateAnnouncementDialog = false
                }
            }
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = notifications,
            canDeletePermanently = profile.parsedRole.canDeleteNotificationsPermanently,
            isBusy = isBusy,
            onItemClick = { notif ->
                showNotificationsSheet = false
                onNotificationClick(notif)
            },
            onRemoveItem = onRemoveNotification,
            onClearAll = { done -> onClearAllNotifications(notifications, done) },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showProfileSheet) {
        ProfileSettingsSheet(
            profile = profile,
            themeMode = themeMode,
            isProfileBusy = isProfileBusy || isBusy,
            appUpdateConfig = appUpdateConfig,
            isCheckingAppUpdate = isCheckingAppUpdate,
            onDismiss = { showProfileSheet = false },
            onSelectThemeMode = onChangeThemeMode,
            onUpdateOwnProfile = onUpdateOwnProfile,
            onCheckAppUpdate = {
                showProfileSheet = false
                onCheckAppUpdate()
            },
            onOpenManageAppUpdate = {
                showProfileSheet = false
                onOpenManageAppUpdate()
            },
            onOpenChangePassword = {
                showProfileSheet = false
                onOpenChangePassword()
            },
            onSignOut = {
                showProfileSheet = false
                onSignOut()
            }
        )
    }
}

@Composable
private fun AnnouncementCard(
    announcement: Announcement,
    canModify: Boolean,
    maxBodyLines: Int = Int.MAX_VALUE,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(
            1.dp,
            if (announcement.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (announcement.pinned) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bamperColors.warning.copy(alpha = if (bamperColors.isDark) 0.18f else 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = null,
                                    tint = bamperColors.warning,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Penting",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bamperColors.warning
                                )
                            }
                        }
                    }
                    RoleBadgeChip(role = announcement.parsedAuthorRole)
                }

                if (canModify) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onTogglePin,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (announcement.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (announcement.pinned) "Lepas sematan pengumuman" else "Sematkan pengumuman",
                                tint = if (announcement.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Hapus pengumuman ${announcement.title}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = announcement.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = announcement.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = maxBodyLines,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Oleh ${announcement.authorName} • ${formatDateTime(announcement.createdAt?.toDate()?.time ?: 0L)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AnnouncementsBottomSheet(
    announcements: List<Announcement>,
    currentProfile: UserProfile,
    onDismiss: () -> Unit,
    onOpenCreate: () -> Unit,
    onOpenDetail: (Announcement) -> Unit,
    onTogglePin: (Announcement, Boolean) -> Unit,
    onDelete: (Announcement) -> Unit
) {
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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Pengumuman Organisasi", style = MaterialTheme.typography.titleLarge)
                }
                if (currentProfile.parsedRole.canCreateAnnouncements) {
                    Button(onClick = onOpenCreate) {
                        Text("+ Buat")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (announcements.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Campaign,
                    title = "Belum Ada Pengumuman",
                    subtitle = "Informasi resmi dari pengurus akan muncul di sini."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(announcements, key = { it.id }) { ann ->
                        AnnouncementCard(
                            announcement = ann,
                            canModify = currentProfile.parsedRole == UserRole.SUPER_ADMIN || ann.authorUid == currentProfile.id,
                            onClick = { onOpenDetail(ann) },
                            onTogglePin = { onTogglePin(ann, !ann.pinned) },
                            onDelete = { onDelete(ann) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementDetailDialog(
    announcement: Announcement,
    canModify: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Pengumuman") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (announcement.pinned) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = bamperColors.warning.copy(alpha = if (bamperColors.isDark) 0.18f else 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PushPin,
                                    contentDescription = null,
                                    tint = bamperColors.warning,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Penting",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = bamperColors.warning
                                )
                            }
                        }
                    }
                    RoleBadgeChip(role = announcement.parsedAuthorRole)
                }
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = "Oleh ${announcement.authorName} • ${formatDateTime(announcement.createdAt?.toDate()?.time ?: 0L)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = announcement.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (canModify) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onTogglePin,
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text(if (announcement.pinned) "Lepas Semat" else "Sematkan")
                        }
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                        ) {
                            Text("Hapus")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun CreateAnnouncementDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (title: String, body: String, pinned: Boolean) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buat Pengumuman") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pengumuman akan langsung tampil di Beranda dan mengirim notifikasi ke seluruh anggota BAMPER '08.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; localError = null },
                    label = { Text("Judul Pengumuman") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it; localError = null },
                    label = { Text("Isi Pengumuman") },
                    minLines = 3,
                    maxLines = 5,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("announcement_body_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tandai Penting (Sematkan di atas)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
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
                    when {
                        title.trim().length < 3 -> localError = "Judul pengumuman minimal 3 karakter."
                        body.trim().length < 5 -> localError = "Isi pengumuman minimal 5 karakter."
                        else -> onCreate(title.trim(), body.trim(), pinned)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.testTag("save_announcement_button")
            ) {
                Text(if (isBusy) "Mengirim..." else "Kirim Pengumuman")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) { Text("Batal") }
        }
    )
}

@Composable
private fun QuickActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bamperColors = LocalBamperColors.current
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = bamperColors.cardShadowElevation,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationsBottomSheet(
    notifications: List<AppNotification>,
    canDeletePermanently: Boolean,
    isBusy: Boolean,
    onItemClick: (AppNotification) -> Unit,
    onRemoveItem: (AppNotification) -> Unit,
    onClearAll: (onSuccess: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val bamperColors = LocalBamperColors.current
    var showClearAllConfirm by remember { mutableStateOf(false) }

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Pusat Notifikasi",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                if (notifications.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            if (canDeletePermanently) showClearAllConfirm = true
                            else onClearAll {}
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("clear_all_notifications_button")
                    ) {
                        Text(
                            text = "Bersihkan Semua",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            if (notifications.isNotEmpty()) {
                Text(
                    text = if (canDeletePermanently) {
                        "Ketuk notifikasi untuk membuka detail halaman terkait. Menghapus akan menghapus permanen untuk semua anggota."
                    } else {
                        "Ketuk notifikasi untuk membuka detail halaman terkait."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (notifications.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "Belum Ada Aktivitas",
                    subtitle = "Pembaruan agenda, kas, pengumuman, dan polling akan muncul secara real-time di sini."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shadowElevation = bamperColors.cardShadowElevation,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onItemClick(notif) }
                                .testTag("notification_card_${notif.id}")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, end = 6.dp, bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = notif.parsedCategory.labelId,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveItem(notif) },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_notification_button_${notif.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = if (canDeletePermanently) {
                                                "Hapus permanen notifikasi ${notif.title}"
                                            } else {
                                                "Sembunyikan notifikasi ${notif.title}"
                                            },
                                            tint = if (canDeletePermanently) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = formatDateTime(notif.createdAt?.toDate()?.time ?: 0L),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Lihat Detail",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearAllConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isBusy) showClearAllConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("Bersihkan Semua Notifikasi?") },
            text = {
                Text(
                    "Seluruh ${notifications.size} notifikasi organisasi akan dihapus permanen untuk semua anggota. Tindakan ini tidak dapat dibatalkan."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAll { showClearAllConfirm = false }
                    },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_clear_notifications_button")
                ) {
                    Text(if (isBusy) "Menghapus..." else "Hapus Semua")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllConfirm = false }, enabled = !isBusy) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileSettingsSheet(
    profile: UserProfile,
    themeMode: ThemeMode,
    isProfileBusy: Boolean,
    appUpdateConfig: AppUpdateConfig?,
    isCheckingAppUpdate: Boolean,
    onDismiss: () -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onUpdateOwnProfile: (newName: String, newUsername: String?, onSuccess: () -> Unit) -> Unit,
    onCheckAppUpdate: () -> Unit,
    onOpenManageAppUpdate: () -> Unit,
    onOpenChangePassword: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditNameDialog by remember { mutableStateOf(false) }
    val isSuperAdmin = profile.parsedRole == UserRole.SUPER_ADMIN
    val hasNewUpdate = AppUpdateHelper.isUpdateAvailable(
        currentVersionCode = BuildConfig.VERSION_CODE,
        currentVersionName = BuildConfig.VERSION_NAME,
        remote = appUpdateConfig
    )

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                BamperEmblemImage(size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${profile.username} • ${profile.parsedRole.labelId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showEditNameDialog = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_profile_name_icon")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = if (isSuperAdmin) "Ubah nama atau username profil" else "Ubah nama profil",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = profile.parsedRole.badgeDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tampilan Tema", style = MaterialTheme.typography.titleSmall)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        label = { Text(mode.labelId, maxLines = 1) },
                        modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                    )
                }
            }

            OutlinedButton(
                onClick = { showEditNameDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("edit_profile_name_button")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (isSuperAdmin) "Ubah Nama & Username Profil" else "Ubah Nama Profil")
            }

            OutlinedButton(
                onClick = onOpenChangePassword,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Key, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ganti Password Akun")
            }

            OutlinedButton(
                onClick = onCheckAppUpdate,
                enabled = !isCheckingAppUpdate,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("check_app_update_button")
            ) {
                if (isCheckingAppUpdate) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.SystemUpdate, contentDescription = null)
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    when {
                        isCheckingAppUpdate -> "Memeriksa Pembaruan..."
                        hasNewUpdate && appUpdateConfig != null -> "Cek Update Aplikasi (Tersedia v${appUpdateConfig.latestVersionName})"
                        else -> "Cek Update Aplikasi"
                    }
                )
            }

            if (isSuperAdmin) {
                OutlinedButton(
                    onClick = onOpenManageAppUpdate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("manage_app_update_profile_button")
                ) {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Atur Link Update (Google Drive)")
                }
            }

            Button(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Keluar dari Akun")
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("about_app_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${stringResource(R.string.app_name)} • Versi ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(
                            text = stringResource(R.string.app_copyright_label),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Portal organisasi Muda-Mudi BAMPER '08",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showEditNameDialog) {
        EditProfileNameDialog(
            profile = profile,
            isBusy = isProfileBusy,
            onDismiss = { if (!isProfileBusy) showEditNameDialog = false },
            onSave = { newName, newUsername ->
                onUpdateOwnProfile(newName, newUsername) {
                    showEditNameDialog = false
                }
            }
        )
    }
}

@Composable
private fun EditProfileNameDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (newName: String, newUsername: String?) -> Unit
) {
    val canEditUsername = profile.parsedRole == UserRole.SUPER_ADMIN
    var fullName by rememberSaveable(profile.id, profile.fullName) { mutableStateOf(profile.fullName) }
    var usernameInput by rememberSaveable(profile.id, profile.username) { mutableStateOf(profile.username) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("edit_profile_name_dialog"),
        title = { Text(if (canEditUsername) "Ubah Profil Super Admin" else "Ubah Nama Profil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (canEditUsername) {
                        "Anda dapat mengubah nama tampilan serta username akun Super Admin ini."
                    } else {
                        "Anda dapat mengubah nama tampilan kapan saja. Username akun bersifat tetap dan hanya dapat diubah oleh Super Admin."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (canEditUsername) {
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = {
                            if (it.length <= 32) {
                                usernameInput = it.lowercase()
                                localError = null
                            }
                        },
                        singleLine = true,
                        label = { Text("Username (Khusus Super Admin)") },
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_admin_own_username_input")
                    )
                } else {
                    OutlinedTextField(
                        value = "@${profile.username}",
                        onValueChange = {},
                        enabled = false,
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Username (Tetap)") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Username terkunci"
                            )
                        },
                        shape = BamperTextFieldShape,
                        colors = bamperOutlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("locked_username_field")
                    )
                }
                OutlinedTextField(
                    value = fullName,
                    onValueChange = {
                        if (it.length <= 80) {
                            fullName = it
                            localError = null
                        }
                    },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_fullname_input")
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
                    val clean = fullName.trim()
                    val cleanUsername = AuthRepository.normalizeUsername(usernameInput)
                    when {
                        canEditUsername && !AuthRepository.isValidUsername(cleanUsername) ->
                            localError = "Username minimal 3 karakter (huruf kecil, angka, '.', '_', '-')."
                        clean.length !in 2..80 ->
                            localError = "Nama lengkap harus 2 sampai 80 karakter."
                        else -> onSave(clean, if (canEditUsername) cleanUsername else null)
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_profile_name_button")
            ) {
                Text(if (isBusy) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Batal")
            }
        }
    )
}

