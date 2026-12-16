package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AgendaAttendanceRepository
import com.example.data.AnnouncementRepository
import com.example.data.AuthRepository
import com.example.data.FinanceRepository
import com.example.data.FirestoreClientProvider
import com.example.data.PollNotificationRepository
import com.example.data.PreferencesRepository
import com.example.data.SuperAdminRepository
import com.example.model.ExportFormat
import com.example.model.FinanceSummary
import com.example.model.MainTab
import com.example.model.NotificationCategory
import com.example.model.NotificationDeepLink
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.service.NotificationHelper
import com.example.service.ReportExportService
import com.example.ui.components.BamperEmblemImage
import com.example.ui.components.BamperTextFieldShape
import com.example.ui.components.CapsuleDockBar
import com.example.ui.components.bamperOutlinedTextFieldColors
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.AppUpdateStatusDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChangePasswordDialog
import com.example.ui.screens.ClearAppUpdateConfirmationDialog
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.FirstLoginPasswordAlertDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ManageAppUpdateDialog
import com.example.ui.screens.PollScreen
import com.example.ui.screens.ScanQrScreen
import com.example.ui.theme.Bamper08Theme
import com.example.ui.theme.LocalBamperColors
import com.example.util.formatDateTime
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.ProfileLoadState
import com.example.viewmodel.MainFeatureViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val systemNotificationDeepLink = MutableStateFlow<NotificationDeepLink?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationHelper.parseDeepLink(intent)?.let {
            systemNotificationDeepLink.value = it
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.parseDeepLink(intent)?.let {
            systemNotificationDeepLink.value = it
        }

        val appCtx = applicationContext
        val db = FirestoreClientProvider.getDatabase(appCtx)
        val authRepo = AuthRepository(appCtx, db)
        val prefsRepo = PreferencesRepository(appCtx)

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = viewModelFactory {
                    initializer { AuthViewModel(authRepo, prefsRepo) }
                }
            )

            val themeMode by authViewModel.themeMode.collectAsStateWithLifecycle()
            val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
            val profileState by authViewModel.profileState.collectAsStateWithLifecycle()
            val isBootstrapped by authViewModel.isBootstrapped.collectAsStateWithLifecycle()
            val authBusy by authViewModel.authBusy.collectAsStateWithLifecycle()
            val authError by authViewModel.authError.collectAsStateWithLifecycle()
            val passwordChangeMessage by authViewModel.passwordChangeMessage.collectAsStateWithLifecycle()
            val resetRequestSuccess by authViewModel.resetRequestSuccess.collectAsStateWithLifecycle()

            Bamper08Theme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when (val session = sessionState) {
                        AuthSessionState.Loading -> {
                            FullScreenStatusCard(
                                title = "Memuat Sesi BAMPER '08...",
                                subtitle = "Menghubungkan sinkronisasi data organisasi.",
                                showSpinner = true,
                                onSignOut = null
                            )
                        }

                        AuthSessionState.Unauthenticated -> {
                            AuthScreen(
                                isBootstrapped = isBootstrapped,
                                isBusy = authBusy,
                                errorMessage = authError,
                                resetRequestSuccessMessage = resetRequestSuccess,
                                onSignIn = { username, password ->
                                    authViewModel.signIn(username, password)
                                },
                                onBootstrapSuperAdmin = { username, fullName, password ->
                                    authViewModel.bootstrapSuperAdmin(username, fullName, password)
                                },
                                onSubmitPasswordResetRequest = { username, reqName, contactOrNote, done ->
                                    authViewModel.submitPasswordResetRequest(username, reqName, contactOrNote, done)
                                },
                                onClearError = { authViewModel.clearMessages() }
                            )
                        }

                        is AuthSessionState.Authenticated -> {
                            when (val prof = profileState) {
                                ProfileLoadState.Loading -> {
                                    FullScreenStatusCard(
                                        title = "Memuat Profil Pengguna...",
                                        subtitle = "Memverifikasi peran dan hak akses dari server.",
                                        showSpinner = true,
                                        onSignOut = { authViewModel.signOut() },
                                        onRetry = { authViewModel.retryProfileLoad() }
                                    )
                                }

                                ProfileLoadState.InactiveAccount -> {
                                    FullScreenStatusCard(
                                        title = "Akun Dinonaktifkan",
                                        subtitle = "Akun Anda saat ini nonaktif oleh Super Admin. Hubungi pengurus organisasi untuk informasi lebih lanjut.",
                                        showSpinner = false,
                                        onSignOut = { authViewModel.signOut() }
                                    )
                                }

                                ProfileLoadState.MissingProfile -> {
                                    if (isBootstrapped == false) {
                                        CompleteBootstrapRecoveryCard(
                                            isBusy = authBusy,
                                            errorMessage = authError,
                                            onComplete = { fullName ->
                                                authViewModel.completeBootstrapForCurrentUser(fullName)
                                            },
                                            onSignOut = { authViewModel.signOut() }
                                        )
                                    } else {
                                        FullScreenStatusCard(
                                            title = "Profil Tidak Ditemukan",
                                            subtitle = "Data profil Anda belum terdaftar di database organisasi. Coba muat ulang atau hubungi Super Admin.",
                                            showSpinner = false,
                                            onSignOut = { authViewModel.signOut() },
                                            onRetry = { authViewModel.retryProfileLoad() }
                                        )
                                    }
                                }

                                is ProfileLoadState.Error -> {
                                    FullScreenStatusCard(
                                        title = "Gagal Memuat Profil",
                                        subtitle = prof.message,
                                        showSpinner = false,
                                        onSignOut = { authViewModel.signOut() },
                                        onRetry = { authViewModel.retryProfileLoad() }
                                    )
                                }

                                is ProfileLoadState.Ready -> {
                                    val incomingDeepLink by systemNotificationDeepLink.collectAsStateWithLifecycle()
                                    key(session.uid) {
                                        AuthenticatedPortal(
                                            uid = session.uid,
                                            profile = prof.profile,
                                            themeMode = themeMode,
                                            authBusy = authBusy,
                                            authError = authError,
                                            passwordChangeMessage = passwordChangeMessage,
                                            authRepository = authRepo,
                                            preferencesRepository = prefsRepo,
                                            externalDeepLink = incomingDeepLink,
                                            onConsumeExternalDeepLink = { systemNotificationDeepLink.value = null },
                                            onChangeThemeMode = { authViewModel.setThemeMode(it) },
                                            onChangeOwnPassword = { newPass, done ->
                                                authViewModel.changeOwnPassword(newPass, done)
                                            },
                                            onUpdateOwnName = { newName, done ->
                                                authViewModel.updateOwnName(newName, done)
                                            },
                                            onClearAuthMessages = { authViewModel.clearMessages() },
                                            onSignOut = { authViewModel.signOut() }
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
}

@Composable
private fun AuthenticatedPortal(
    uid: String,
    profile: UserProfile,
    themeMode: ThemeMode,
    authBusy: Boolean,
    authError: String?,
    passwordChangeMessage: String?,
    authRepository: AuthRepository,
    preferencesRepository: PreferencesRepository,
    externalDeepLink: NotificationDeepLink?,
    onConsumeExternalDeepLink: () -> Unit,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeOwnPassword: (String, () -> Unit) -> Unit,
    onUpdateOwnName: (String, () -> Unit) -> Unit,
    onClearAuthMessages: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val db = remember { FirestoreClientProvider.getDatabase(context.applicationContext) }
    val profileFlow = remember { MutableStateFlow<UserProfile?>(profile) }
    LaunchedEffect(profile) {
        profileFlow.value = profile
    }

    val mainViewModel: MainFeatureViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                MainFeatureViewModel(
                    appContext = context.applicationContext,
                    currentUserId = uid,
                    currentProfileFlow = profileFlow,
                    authRepository = authRepository,
                    superAdminRepository = SuperAdminRepository(db),
                    financeRepository = FinanceRepository(db),
                    agendaRepository = AgendaAttendanceRepository(db),
                    pollRepository = PollNotificationRepository(db),
                    announcementRepository = AnnouncementRepository(db),
                    preferencesRepository = preferencesRepository,
                    exportService = ReportExportService(context.applicationContext)
                )
            }
        }
    )

    val financeSummaryState by mainViewModel.financeSummaryState.collectAsStateWithLifecycle()
    val transactionsState by mainViewModel.transactionsState.collectAsStateWithLifecycle()
    val financeFilter by mainViewModel.financeFilter.collectAsStateWithLifecycle()
    val agendasState by mainViewModel.agendasState.collectAsStateWithLifecycle()
    val selectedAgendaForRoster by mainViewModel.selectedAgendaForRoster.collectAsStateWithLifecycle()
    val rosterAttendanceState by mainViewModel.rosterAttendanceState.collectAsStateWithLifecycle()
    val pollsState by mainViewModel.pollsState.collectAsStateWithLifecycle()
    val myPollVotes by mainViewModel.myPollVotesState.collectAsStateWithLifecycle()
    val selectedPollForDetail by mainViewModel.selectedPollForDetail.collectAsStateWithLifecycle()
    val selectedPollVotesState by mainViewModel.selectedPollVotesState.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by mainViewModel.announcementsState.collectAsStateWithLifecycle()
    val allUsersState by mainViewModel.allUsersState.collectAsStateWithLifecycle()
    val auditLogsState by mainViewModel.auditLogsState.collectAsStateWithLifecycle()
    val passwordResetRequestsState by mainViewModel.passwordResetRequestsState.collectAsStateWithLifecycle()
    val actionBusy by mainViewModel.actionBusy.collectAsStateWithLifecycle()
    val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val scanResultMessage by mainViewModel.scanResultMessage.collectAsStateWithLifecycle()
    val shareUriEvent by mainViewModel.shareUriEvent.collectAsStateWithLifecycle()
    val pendingSafExport by mainViewModel.pendingSafExport.collectAsStateWithLifecycle()
    val csvImportProgress by mainViewModel.csvImportProgress.collectAsStateWithLifecycle()
    val csvImportReport by mainViewModel.csvImportReport.collectAsStateWithLifecycle()
    val databaseCleanupProgress by mainViewModel.databaseCleanupProgress.collectAsStateWithLifecycle()
    val databaseCleanupResult by mainViewModel.databaseCleanupResult.collectAsStateWithLifecycle()
    val appUpdateConfig by mainViewModel.appUpdateConfigState.collectAsStateWithLifecycle()
    val dismissedAppUpdateKey by mainViewModel.dismissedAppUpdateKeyState.collectAsStateWithLifecycle()
    val appUpdateCheckBusy by mainViewModel.appUpdateCheckBusy.collectAsStateWithLifecycle()
    val appUpdateDialogState by mainViewModel.appUpdateDialogState.collectAsStateWithLifecycle()
    val appUpdateNotificationCount = remember(notificationsState) {
        ((notificationsState as? UiState.Success)?.data ?: emptyList())
            .count { it.referenceId == "app_update" }
    }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showScanScreen by rememberSaveable { mutableStateOf(false) }
    var showOptionalPasswordDialog by rememberSaveable { mutableStateOf(false) }
    var showManageAppUpdateDialog by rememberSaveable { mutableStateOf(false) }
    var showClearAppUpdateConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeepLink by remember { mutableStateOf<NotificationDeepLink?>(null) }
    var focusedAgendaId by rememberSaveable { mutableStateOf<String?>(null) }
    var requestedAgendaSubTab by rememberSaveable { mutableStateOf<Int?>(null) }
    var focusedAnnouncementId by rememberSaveable { mutableStateOf<String?>(null) }
    var focusedTransactionId by rememberSaveable { mutableStateOf<String?>(null) }
    var fallbackNotificationDetail by remember { mutableStateOf<NotificationDeepLink?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val openDriveUrl: (String) -> Unit = { rawUrl ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl))
            context.startActivity(intent)
        }.onFailure {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Tidak dapat membuka tautan Google Drive di perangkat ini.")
            }
        }
    }

    LaunchedEffect(externalDeepLink) {
        val link = externalDeepLink ?: return@LaunchedEffect
        pendingDeepLink = link
        onConsumeExternalDeepLink()
    }

    LaunchedEffect(
        pendingDeepLink,
        agendasState,
        pollsState,
        announcementsState,
        transactionsState
    ) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        val targetLoaded = when (link.category) {
            NotificationCategory.AGENDA -> agendasState !is UiState.Loading
            NotificationCategory.POLL -> pollsState !is UiState.Loading
            NotificationCategory.ANNOUNCEMENT -> announcementsState !is UiState.Loading
            NotificationCategory.FINANCE -> transactionsState !is UiState.Loading
            NotificationCategory.SYSTEM -> true
        }
        if (!targetLoaded) return@LaunchedEffect

        showScanScreen = false
        when (link.category) {
            NotificationCategory.AGENDA -> {
                selectedTab = MainTab.AGENDA
                val agendas = (agendasState as? UiState.Success)?.data ?: emptyList()
                if (link.referenceId.isNotBlank() && agendas.any { it.id == link.referenceId }) {
                    focusedAgendaId = link.referenceId
                } else {
                    fallbackNotificationDetail = link
                }
            }
            NotificationCategory.POLL -> {
                selectedTab = MainTab.POLLS
                val polls = (pollsState as? UiState.Success)?.data ?: emptyList()
                val match = polls.firstOrNull { it.id == link.referenceId }
                if (match != null) {
                    mainViewModel.selectPollForDetail(match)
                } else {
                    fallbackNotificationDetail = link
                }
            }
            NotificationCategory.ANNOUNCEMENT -> {
                selectedTab = MainTab.HOME
                val announcements = (announcementsState as? UiState.Success)?.data ?: emptyList()
                if (link.referenceId.isNotBlank() && announcements.any { it.id == link.referenceId }) {
                    focusedAnnouncementId = link.referenceId
                } else {
                    fallbackNotificationDetail = link
                }
            }
            NotificationCategory.FINANCE -> {
                selectedTab = MainTab.FINANCE
                val txs = (transactionsState as? UiState.Success)?.data ?: emptyList()
                if (link.referenceId.isNotBlank() && txs.any { it.id == link.referenceId }) {
                    focusedTransactionId = link.referenceId
                } else {
                    fallbackNotificationDetail = link
                }
            }
            NotificationCategory.SYSTEM -> {
                if (link.referenceId == "app_update") {
                    mainViewModel.checkForAppUpdate()
                } else {
                    fallbackNotificationDetail = link
                }
            }
        }
        pendingDeepLink = null
    }

    // Request POST_NOTIFICATIONS runtime permission on Android 13+
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(uid) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Storage Access Framework document creation launchers for PDF & CSV export
    val currentSummary = (financeSummaryState as? UiState.Success)?.data ?: FinanceSummary()
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            mainViewModel.completeSafExport(uri, currentSummary)
        } else {
            mainViewModel.clearPendingSafExport()
        }
    }
    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            mainViewModel.completeSafExport(uri, currentSummary)
        } else {
            mainViewModel.clearPendingSafExport()
        }
    }
    val createXlsxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.XLSX.mimeType)
    ) { uri ->
        if (uri != null) {
            mainViewModel.completeSafExport(uri, currentSummary)
        } else {
            mainViewModel.clearPendingSafExport()
        }
    }

    LaunchedEffect(pendingSafExport) {
        val req = pendingSafExport ?: return@LaunchedEffect
        when (req.format) {
            ExportFormat.PDF -> createPdfLauncher.launch(req.suggestedFileName)
            ExportFormat.CSV -> createCsvLauncher.launch(req.suggestedFileName)
            ExportFormat.XLSX -> createXlsxLauncher.launch(req.suggestedFileName)
        }
    }

    LaunchedEffect(shareUriEvent) {
        val event = shareUriEvent ?: return@LaunchedEffect
        val (uri, mimeType) = event
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Laporan BAMPER '08"))
        mainViewModel.clearShareEvent()
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearSnackbar()
    }

    LaunchedEffect(passwordChangeMessage) {
        val msg = passwordChangeMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        onClearAuthMessages()
    }

    if (showScanScreen) {
        ScanQrScreen(
            isBusy = actionBusy,
            scanResult = scanResultMessage,
            onQrDetected = { raw -> mainViewModel.submitQrScan(raw, profile) },
            onClearResult = { mainViewModel.clearScanResult() },
            onBack = { showScanScreen = false }
        )
    } else {
        if (selectedTab != MainTab.HOME) {
            BackHandler {
                selectedTab = MainTab.HOME
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(bottom = 104.dp)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    MainTab.HOME -> HomeScreen(
                        profile = profile,
                        themeMode = themeMode,
                        financeSummaryState = financeSummaryState,
                        transactionsState = transactionsState,
                        agendasState = agendasState,
                        pollsState = pollsState,
                        notificationsState = notificationsState,
                        announcementsState = announcementsState,
                        isBusy = actionBusy,
                        isProfileBusy = authBusy,
                        appUpdateConfig = appUpdateConfig,
                        dismissedAppUpdateVersionKey = dismissedAppUpdateKey,
                        isCheckingAppUpdate = appUpdateCheckBusy,
                        onNavigateTab = { tab ->
                            if (tab == MainTab.SCAN) {
                                if (profile.parsedRole.canScanQrForSelf) showScanScreen = true
                                else selectedTab = MainTab.AGENDA
                            } else {
                                selectedTab = tab
                            }
                        },
                        onOpenScanQr = {
                            if (profile.parsedRole.canScanQrForSelf) showScanScreen = true
                            else selectedTab = MainTab.AGENDA
                        },
                        onOpenMembersDirectory = {
                            requestedAgendaSubTab = if (profile.parsedRole.canManageUsers) 1 else 3
                            selectedTab = MainTab.AGENDA
                        },
                        onOpenChangePassword = {
                            onClearAuthMessages()
                            showOptionalPasswordDialog = true
                        },
                        onUpdateOwnProfile = { newName, newUsername, done ->
                            if (profile.parsedRole == UserRole.SUPER_ADMIN && newUsername != null) {
                                mainViewModel.updateSuperAdminOwnProfile(
                                    currentProfile = profile,
                                    newFullName = newName,
                                    newUsername = newUsername,
                                    onSuccess = done
                                )
                            } else {
                                onUpdateOwnName(newName, done)
                            }
                        },
                        onCheckAppUpdate = { mainViewModel.checkForAppUpdate() },
                        onOpenAppUpdateDetails = { mainViewModel.openCurrentAppUpdateDialog() },
                        onDismissAppUpdateBanner = { mainViewModel.dismissAppUpdateBanner(it) },
                        onOpenDriveUrl = openDriveUrl,
                        onOpenManageAppUpdate = {
                            if (profile.parsedRole == UserRole.SUPER_ADMIN) {
                                showManageAppUpdateDialog = true
                            }
                        },
                        onChangeThemeMode = onChangeThemeMode,
                        onCreateAnnouncement = { title, body, pinned, done ->
                            mainViewModel.createAnnouncement(title, body, pinned, profile, done)
                        },
                        onToggleAnnouncementPinned = { ann, pinned ->
                            mainViewModel.toggleAnnouncementPinned(ann, pinned, profile)
                        },
                        onDeleteAnnouncement = { ann ->
                            mainViewModel.deleteAnnouncement(ann, profile)
                        },
                        onRemoveNotification = { notif ->
                            mainViewModel.removeNotification(notif, profile)
                        },
                        onClearAllNotifications = { notifs, done ->
                            mainViewModel.clearAllNotifications(notifs, profile, done)
                        },
                        onNotificationClick = { notif ->
                            pendingDeepLink = NotificationDeepLink(
                                category = notif.parsedCategory,
                                referenceId = notif.referenceId,
                                fallbackTitle = notif.title,
                                fallbackBody = notif.body,
                                timestampMillis = notif.createdAt?.toDate()?.time ?: 0L
                            )
                        },
                        focusedAnnouncementId = focusedAnnouncementId,
                        onClearFocusedAnnouncement = { focusedAnnouncementId = null },
                        onSignOut = onSignOut
                    )

                    MainTab.FINANCE -> FinanceScreen(
                        profile = profile,
                        summaryState = financeSummaryState,
                        transactionsState = transactionsState,
                        filter = financeFilter,
                        isBusy = actionBusy,
                        onSelectTypeFilter = { mainViewModel.setFinanceTypeFilter(it) },
                        onSelectMonthFilter = { mainViewModel.setFinanceMonthFilter(it) },
                        onLoadMore = { mainViewModel.loadMoreTransactions() },
                        onSaveTransaction = { existing, type, amount, cat, title, notes, dateMillis, done ->
                            mainViewModel.saveTransaction(existing, type, amount, cat, title, notes, dateMillis, profile, done)
                        },
                        onDeleteTransaction = { tx -> mainViewModel.deleteTransaction(tx, profile) },
                        onSaveExport = { format -> mainViewModel.requestSaveFinanceReport(format) },
                        onShareExport = { format, summary -> mainViewModel.shareFinanceReport(format, summary) },
                        focusedTransactionId = focusedTransactionId,
                        onClearFocusedTransaction = { focusedTransactionId = null }
                    )

                    MainTab.POLLS -> PollScreen(
                        profile = profile,
                        pollsState = pollsState,
                        myPollVotes = myPollVotes,
                        selectedPollForDetail = selectedPollForDetail,
                        selectedPollVotesState = selectedPollVotesState,
                        isBusy = actionBusy,
                        onCreatePoll = { q, desc, opts, allowComments, done ->
                            mainViewModel.createPoll(q, desc, opts, allowComments, profile, done)
                        },
                        onTogglePollActive = { poll, active ->
                            mainViewModel.togglePollActive(poll, active, profile)
                        },
                        onDeletePoll = { poll, done ->
                            mainViewModel.deletePoll(poll, profile, done)
                        },
                        onDeleteVote = { poll, vote, done ->
                            mainViewModel.deletePollVote(poll, vote, profile, done)
                        },
                        onCastVote = { pollId, opt, comment, done ->
                            mainViewModel.castVote(pollId, opt, comment, profile, done)
                        },
                        onSelectPollForDetail = { mainViewModel.selectPollForDetail(it) }
                    )

                    MainTab.AGENDA -> AgendaScreen(
                        profile = profile,
                        agendasState = agendasState,
                        selectedAgendaForRoster = selectedAgendaForRoster,
                        rosterAttendanceState = rosterAttendanceState,
                        allUsersState = allUsersState,
                        auditLogsState = auditLogsState,
                        passwordResetRequestsState = passwordResetRequestsState,
                        isBusy = actionBusy,
                        onCreateAgenda = { title, desc, loc, millis, qrActive, done ->
                            mainViewModel.createAgenda(title, desc, loc, millis, qrActive, profile, done)
                        },
                        onToggleQrActive = { agenda, active ->
                            mainViewModel.toggleQrActive(agenda, active, profile)
                        },
                        onRegenerateQrToken = { agenda ->
                            mainViewModel.regenerateQrToken(agenda, profile)
                        },
                        onDeleteAgenda = { agenda, done ->
                            mainViewModel.deleteAgenda(agenda, profile, done)
                        },
                        onOpenRoster = { mainViewModel.selectAgendaForRoster(it) },
                        onUpdateManualAttendance = { agenda, targetMember, status, note, done ->
                            mainViewModel.updateManualAttendance(agenda, targetMember, status, note, profile, done)
                        },
                        onCreateMemberAccount = { username, fullName, role, tempPass, done ->
                            mainViewModel.createMemberAccount(username, fullName, role, tempPass, profile, done)
                        },
                        onUpdateUserAccount = { targetUser, newUsername, newRole, active, reqChange, done ->
                            mainViewModel.updateUserAccountByAdmin(
                                targetUser = targetUser,
                                newUsername = newUsername,
                                newRole = newRole,
                                active = active,
                                requirePasswordChange = reqChange,
                                actor = profile,
                                onSuccess = done
                            )
                        },
                        onDeleteUserAccount = { targetUser, done ->
                            mainViewModel.deleteUserAccount(targetUser, profile, done)
                        },
                        onResetMemberPassword = { targetUser, newTempPass, done ->
                            mainViewModel.resetMemberPassword(targetUser, newTempPass, profile, done)
                        },
                        onResolvePasswordResetRequest = { req ->
                            mainViewModel.resolvePasswordResetRequest(req, profile)
                        },
                        onDeletePasswordResetRequest = { req ->
                            mainViewModel.deletePasswordResetRequest(req, profile)
                        },
                        onDeleteAuditLog = { log, done ->
                            mainViewModel.deleteAuditLog(log, profile, done)
                        },
                        onClearAllAuditLogs = { logs, done ->
                            mainViewModel.clearAllAuditLogs(logs, profile, done)
                        },
                        onSaveAuditLogsPdf = { logs, filterLabel ->
                            mainViewModel.requestSaveAuditLogsPdf(logs, filterLabel)
                        },
                        onShareAuditLogsPdf = { logs, filterLabel ->
                            mainViewModel.shareAuditLogsPdf(logs, filterLabel)
                        },
                        onSaveAttendanceExport = { format, agenda ->
                            mainViewModel.requestSaveAttendanceReport(format, agenda)
                        },
                        onShareAttendanceExport = { format, agenda ->
                            mainViewModel.shareAttendanceReport(format, agenda)
                        },
                        csvImportProgress = csvImportProgress,
                        csvImportReport = csvImportReport,
                        onSaveMembersExport = { format, usersList, filterLabel ->
                            mainViewModel.requestSaveMembersReport(format, usersList, filterLabel)
                        },
                        onShareMembersExport = { format, usersList, filterLabel ->
                            mainViewModel.shareMembersReport(format, usersList, filterLabel)
                        },
                        onSaveMemberCsvTemplate = {
                            mainViewModel.requestSaveMemberCsvTemplate()
                        },
                        onShareMemberCsvTemplate = {
                            mainViewModel.shareMemberCsvTemplate()
                        },
                        onImportMembersFromCsv = { validRows, preSkipped, fallbackPassword, done ->
                            mainViewModel.importMembersFromCsv(
                                validRows = validRows,
                                preSkippedRows = preSkipped,
                                fallbackPassword = fallbackPassword,
                                actor = profile,
                                onDone = done
                            )
                        },
                        onDismissCsvImportReport = {
                            mainViewModel.clearCsvImportReport()
                        },
                        databaseCleanupProgress = databaseCleanupProgress,
                        databaseCleanupResult = databaseCleanupResult,
                        onResetOrganizationDatabase = { done ->
                            mainViewModel.resetOrganizationDatabase(profile, done)
                        },
                        onDismissDatabaseCleanupResult = {
                            mainViewModel.clearDatabaseCleanupResult()
                        },
                        appUpdateConfig = appUpdateConfig,
                        appUpdateNotificationCount = appUpdateNotificationCount,
                        onOpenManageAppUpdate = {
                            if (profile.parsedRole == UserRole.SUPER_ADMIN) {
                                showManageAppUpdateDialog = true
                            }
                        },
                        onRequestClearAppUpdate = {
                            if (profile.parsedRole == UserRole.SUPER_ADMIN) {
                                showClearAppUpdateConfirmDialog = true
                            }
                        },
                        focusedAgendaId = focusedAgendaId,
                        onClearFocusedAgenda = { focusedAgendaId = null },
                        requestedSubTab = requestedAgendaSubTab,
                        onClearRequestedSubTab = { requestedAgendaSubTab = null },
                        onOpenScanQr = {
                            if (profile.parsedRole.canScanQrForSelf) showScanScreen = true
                        }
                    )

                    MainTab.SCAN -> Unit
                }

                CapsuleDockBar(
                    selectedTab = selectedTab,
                    isAdminPortal = profile.parsedRole.canManageUsers ||
                        profile.parsedRole.canManageAgendasAndQr ||
                        profile.parsedRole.canRecordFinance ||
                        profile.parsedRole.canViewMembersDirectory,
                    isSuperAdmin = !profile.parsedRole.canScanQrForSelf,
                    onSelectTab = { tab -> selectedTab = tab },
                    onScanClick = {
                        if (profile.parsedRole.canScanQrForSelf) showScanScreen = true
                        else selectedTab = MainTab.AGENDA
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    // Mandatory First-Login / Temporary Password Alert
    if (profile.mustChangePassword) {
        FirstLoginPasswordAlertDialog(
            username = profile.username,
            isBusy = authBusy,
            errorMessage = authError,
            onChangePassword = { newPass ->
                onChangeOwnPassword(newPass) {}
            },
            onSignOut = onSignOut
        )
    } else if (showOptionalPasswordDialog) {
        ChangePasswordDialog(
            isBusy = authBusy,
            errorMessage = authError,
            onDismiss = {
                onClearAuthMessages()
                showOptionalPasswordDialog = false
            },
            onChangePassword = { newPass ->
                onChangeOwnPassword(newPass) {
                    showOptionalPasswordDialog = false
                }
            }
        )
    }

    fallbackNotificationDetail?.let { detail ->
        NotificationDetailFallbackDialog(
            detail = detail,
            onDismiss = { fallbackNotificationDetail = null }
        )
    }

    appUpdateDialogState?.let { state ->
        AppUpdateStatusDialog(
            config = state.config,
            checkedFromServer = state.checkedFromServer,
            isSuperAdmin = profile.parsedRole == UserRole.SUPER_ADMIN,
            appUpdateNotificationCount = appUpdateNotificationCount,
            onDismiss = { mainViewModel.dismissAppUpdateDialog() },
            onOpenDriveUrl = { url ->
                mainViewModel.dismissAppUpdateDialog()
                openDriveUrl(url)
            },
            onOpenManageUpdate = {
                mainViewModel.dismissAppUpdateDialog()
                showManageAppUpdateDialog = true
            },
            onRequestClearUpdate = {
                if (profile.parsedRole == UserRole.SUPER_ADMIN) {
                    showClearAppUpdateConfirmDialog = true
                }
            }
        )
    }

    if (showManageAppUpdateDialog && profile.parsedRole == UserRole.SUPER_ADMIN) {
        ManageAppUpdateDialog(
            existingConfig = appUpdateConfig,
            isBusy = actionBusy,
            appUpdateNotificationCount = appUpdateNotificationCount,
            onDismiss = { if (!actionBusy) showManageAppUpdateDialog = false },
            onPublish = { versionCode, versionName, driveUrl, releaseNotes, notifyMembers ->
                mainViewModel.publishAppUpdate(
                    latestVersionCode = versionCode,
                    latestVersionName = versionName,
                    driveUrl = driveUrl,
                    releaseNotes = releaseNotes,
                    notifyMembers = notifyMembers,
                    actor = profile
                ) {
                    showManageAppUpdateDialog = false
                }
            },
            onRequestClearUpdate = {
                showClearAppUpdateConfirmDialog = true
            }
        )
    }

    if (showClearAppUpdateConfirmDialog && profile.parsedRole == UserRole.SUPER_ADMIN) {
        ClearAppUpdateConfirmationDialog(
            existingConfig = appUpdateConfig,
            appUpdateNotificationCount = appUpdateNotificationCount,
            isBusy = actionBusy,
            onDismiss = { if (!actionBusy) showClearAppUpdateConfirmDialog = false },
            onConfirm = {
                mainViewModel.clearAppUpdate(actor = profile) {
                    showClearAppUpdateConfirmDialog = false
                    showManageAppUpdateDialog = false
                    mainViewModel.dismissAppUpdateDialog()
                }
            }
        )
    }
}

@Composable
private fun NotificationDetailFallbackDialog(
    detail: NotificationDeepLink,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Detail Notifikasi") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = detail.category.labelId,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (detail.fallbackTitle.isNotBlank()) {
                    Text(
                        text = detail.fallbackTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                if (detail.timestampMillis > 0L) {
                    Text(
                        text = formatDateTime(detail.timestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = detail.fallbackBody.ifBlank { "Item informasi terkait telah diperbarui atau dihapus dari daftar." },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Tutup") }
        }
    )
}

@Composable
private fun FullScreenStatusCard(
    title: String,
    subtitle: String,
    showSpinner: Boolean,
    onSignOut: (() -> Unit)?,
    onRetry: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = LocalBamperColors.current.cardShadowElevation,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BamperEmblemImage(size = 84.dp)
                if (showSpinner) {
                    CircularProgressIndicator()
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (onRetry != null || onSignOut != null) {
                    Spacer(Modifier.height(4.dp))
                }
                if (onRetry != null) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("retry_profile_button")
                    ) {
                        Text("Muat Ulang Profil")
                    }
                }
                if (onSignOut != null) {
                    if (onRetry != null) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Keluar dari Akun")
                        }
                    } else {
                        Button(onClick = onSignOut) {
                            Text("Keluar dari Akun")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompleteBootstrapRecoveryCard(
    isBusy: Boolean,
    errorMessage: String?,
    onComplete: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = LocalBamperColors.current.cardShadowElevation,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BamperEmblemImage(size = 84.dp)
                Text(
                    text = "Lengkapi Profil Super Admin",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Akun autentikasi Anda sudah aktif namun profil Super Admin perdana belum tersimpan di database. Masukkan nama lengkap Anda untuk menyelesaikan setup.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; localError = null },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = BamperTextFieldShape,
                    colors = bamperOutlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                val err = localError ?: errorMessage
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Button(
                    onClick = {
                        if (fullName.trim().length < 2) {
                            localError = "Nama lengkap minimal 2 karakter."
                        } else {
                            onComplete(fullName.trim())
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isBusy) "Menyimpan..." else "Selesaikan Setup Super Admin")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Keluar dari Akun")
                }
            }
        }
    }
}

