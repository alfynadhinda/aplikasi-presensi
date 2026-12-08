package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.model.ThemeMode
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.service.ReportExportService
import com.example.ui.components.BamperEmblemImage
import com.example.ui.components.CapsuleDockBar
import com.example.ui.screens.AgendaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChangePasswordDialog
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.FirstLoginPasswordAlertDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PollScreen
import com.example.ui.screens.ScanQrScreen
import com.example.ui.theme.Bamper08Theme
import com.example.ui.theme.LocalBamperColors
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.ProfileLoadState
import com.example.viewmodel.MainFeatureViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                                onSignIn = { username, password ->
                                    authViewModel.signIn(username, password)
                                },
                                onBootstrapSuperAdmin = { username, fullName, password ->
                                    authViewModel.bootstrapSuperAdmin(username, fullName, password)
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
                                            onChangeThemeMode = { authViewModel.setThemeMode(it) },
                                            onChangeOwnPassword = { newPass, done ->
                                                authViewModel.changeOwnPassword(newPass, done)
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
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeOwnPassword: (String, () -> Unit) -> Unit,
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
    val selectedPollForDetail by mainViewModel.selectedPollForDetail.collectAsStateWithLifecycle()
    val selectedPollVotesState by mainViewModel.selectedPollVotesState.collectAsStateWithLifecycle()
    val notificationsState by mainViewModel.notificationsState.collectAsStateWithLifecycle()
    val announcementsState by mainViewModel.announcementsState.collectAsStateWithLifecycle()
    val allUsersState by mainViewModel.allUsersState.collectAsStateWithLifecycle()
    val auditLogsState by mainViewModel.auditLogsState.collectAsStateWithLifecycle()
    val actionBusy by mainViewModel.actionBusy.collectAsStateWithLifecycle()
    val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val scanResultMessage by mainViewModel.scanResultMessage.collectAsStateWithLifecycle()
    val shareUriEvent by mainViewModel.shareUriEvent.collectAsStateWithLifecycle()
    val pendingSafExport by mainViewModel.pendingSafExport.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var showScanScreen by rememberSaveable { mutableStateOf(false) }
    var showOptionalPasswordDialog by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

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

    LaunchedEffect(pendingSafExport) {
        val req = pendingSafExport ?: return@LaunchedEffect
        when (req.format) {
            ExportFormat.PDF -> createPdfLauncher.launch(req.suggestedFileName)
            ExportFormat.CSV -> createCsvLauncher.launch(req.suggestedFileName)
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
                    modifier = Modifier.padding(bottom = 96.dp)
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
                        onOpenChangePassword = {
                            onClearAuthMessages()
                            showOptionalPasswordDialog = true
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
                        onShareExport = { format, summary -> mainViewModel.shareFinanceReport(format, summary) }
                    )

                    MainTab.POLLS -> PollScreen(
                        profile = profile,
                        pollsState = pollsState,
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
                        onUpdateUserRoleAndStatus = { targetUser, newRole, active, reqChange, done ->
                            mainViewModel.updateUserRoleAndStatus(targetUser, newRole, active, reqChange, profile, done)
                        },
                        onDeleteUserAccount = { targetUser, done ->
                            mainViewModel.deleteUserAccount(targetUser, profile, done)
                        },
                        onSaveAttendanceExport = { format, agenda ->
                            mainViewModel.requestSaveAttendanceReport(format, agenda)
                        },
                        onShareAttendanceExport = { format, agenda ->
                            mainViewModel.shareAttendanceReport(format, agenda)
                        }
                    )

                    MainTab.SCAN -> Unit
                }

                CapsuleDockBar(
                    selectedTab = selectedTab,
                    isAdminPortal = profile.parsedRole.canManageUsers ||
                        profile.parsedRole.canManageAgendasAndQr ||
                        profile.parsedRole.canManageFinance,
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

