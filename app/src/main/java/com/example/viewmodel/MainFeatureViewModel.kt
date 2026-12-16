package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AgendaAttendanceRepository
import com.example.data.AnnouncementRepository
import com.example.data.AuthRepository
import com.example.data.DatabaseCleanupResult
import com.example.data.FinanceRepository
import com.example.data.PollNotificationRepository
import com.example.data.PreferencesRepository
import com.example.data.SuperAdminRepository
import com.example.data.friendlyFirestoreMessage
import com.example.model.Agenda
import com.example.model.Announcement
import com.example.model.AppNotification
import com.example.model.AppUpdateConfig
import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.ExportFormat
import com.example.model.ExportTarget
import com.example.model.FinanceSummary
import com.example.model.FinanceTransaction
import com.example.model.PasswordResetRequest
import com.example.model.Poll
import com.example.model.PollOption
import com.example.model.PollVote
import com.example.model.RosterAttendanceItem
import com.example.model.TransactionType
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.service.NotificationHelper
import com.example.service.ReportExportService
import com.example.util.AppUpdateHelper
import com.example.util.CsvSkippedRow
import com.example.util.CsvValidMemberRow
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FinanceFilter(
    val typeFilter: TransactionType? = null,
    val monthKey: String? = null,
    val limit: Long = 25L
)

data class PendingExportRequest(
    val target: ExportTarget,
    val format: ExportFormat,
    val suggestedFileName: String,
    val filterLabel: String,
    val agenda: Agenda? = null,
    val auditLogs: List<AuditLog> = emptyList(),
    val users: List<UserProfile> = emptyList()
)

data class CsvImportProgress(
    val processed: Int,
    val total: Int,
    val currentUsername: String
)

data class CsvImportReport(
    val createdCount: Int,
    val skippedRows: List<CsvSkippedRow>
)

data class AppUpdateCheckDialogState(
    val config: AppUpdateConfig?,
    val checkedFromServer: Boolean
)

class MainFeatureViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val currentProfileFlow: StateFlow<UserProfile?>,
    private val authRepository: AuthRepository,
    private val superAdminRepository: SuperAdminRepository,
    private val financeRepository: FinanceRepository,
    private val agendaRepository: AgendaAttendanceRepository,
    private val pollRepository: PollNotificationRepository,
    private val announcementRepository: AnnouncementRepository,
    private val preferencesRepository: PreferencesRepository,
    private val exportService: ReportExportService
) : ViewModel() {

    private val _financeFilter = MutableStateFlow(FinanceFilter())
    val financeFilter: StateFlow<FinanceFilter> = _financeFilter.asStateFlow()

    private val _selectedAgendaForRoster = MutableStateFlow<Agenda?>(null)
    val selectedAgendaForRoster: StateFlow<Agenda?> = _selectedAgendaForRoster.asStateFlow()

    private val _selectedPollForDetail = MutableStateFlow<Poll?>(null)
    val selectedPollForDetail: StateFlow<Poll?> = _selectedPollForDetail.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _scanResultMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val scanResultMessage: StateFlow<Pair<Boolean, String>?> = _scanResultMessage.asStateFlow()

    private val _shareUriEvent = MutableStateFlow<Pair<Uri, String>?>(null)
    val shareUriEvent: StateFlow<Pair<Uri, String>?> = _shareUriEvent.asStateFlow()

    private val _pendingSafExport = MutableStateFlow<PendingExportRequest?>(null)
    val pendingSafExport: StateFlow<PendingExportRequest?> = _pendingSafExport.asStateFlow()

    private val _csvImportProgress = MutableStateFlow<CsvImportProgress?>(null)
    val csvImportProgress: StateFlow<CsvImportProgress?> = _csvImportProgress.asStateFlow()

    private val _csvImportReport = MutableStateFlow<CsvImportReport?>(null)
    val csvImportReport: StateFlow<CsvImportReport?> = _csvImportReport.asStateFlow()

    private val _databaseCleanupProgress = MutableStateFlow<String?>(null)
    val databaseCleanupProgress: StateFlow<String?> = _databaseCleanupProgress.asStateFlow()

    private val _databaseCleanupResult = MutableStateFlow<DatabaseCleanupResult?>(null)
    val databaseCleanupResult: StateFlow<DatabaseCleanupResult?> = _databaseCleanupResult.asStateFlow()

    private val _appUpdateCheckBusy = MutableStateFlow(false)
    val appUpdateCheckBusy: StateFlow<Boolean> = _appUpdateCheckBusy.asStateFlow()

    private val _appUpdateDialogState = MutableStateFlow<AppUpdateCheckDialogState?>(null)
    val appUpdateDialogState: StateFlow<AppUpdateCheckDialogState?> = _appUpdateDialogState.asStateFlow()

    val appUpdateConfigState: StateFlow<AppUpdateConfig?> = currentProfileFlow
        .let { flow ->
            @OptIn(ExperimentalCoroutinesApi::class)
            flow.flatMapLatest { profile ->
                if (profile != null && profile.active) {
                    superAdminRepository.observeAppUpdateConfig()
                } else {
                    flowOf(null)
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val dismissedAppUpdateKeyState: StateFlow<String?> = preferencesRepository
        .dismissedAppUpdateVersionFlow(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val financeSummaryState: StateFlow<UiState<FinanceSummary>> = financeRepository.observeSummary()
        .map<FinanceSummary, UiState<FinanceSummary>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat ringkasan kas")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val transactionsState: StateFlow<UiState<List<FinanceTransaction>>> = _financeFilter
        .flatMapLatest { filter ->
            financeRepository.observeTransactions(filter.typeFilter, filter.monthKey, filter.limit)
        }
        .map<List<FinanceTransaction>, UiState<List<FinanceTransaction>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat daftar transaksi")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val agendasState: StateFlow<UiState<List<Agenda>>> = agendaRepository.observeAgendas()
        .map<List<Agenda>, UiState<List<Agenda>>> { agendas ->
            agendas.take(10).forEach { NotificationHelper.scheduleAgendaReminder(appContext, it) }
            UiState.Success(agendas)
        }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat daftar agenda")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val rosterAttendanceState: StateFlow<UiState<List<RosterAttendanceItem>>> = combine(
        currentProfileFlow,
        _selectedAgendaForRoster
    ) { profile, agenda -> profile to agenda }
        .flatMapLatest { (profile, agenda) ->
            if (agenda == null || profile == null || !profile.parsedRole.canEditManualAttendance) {
                flowOf<UiState<List<RosterAttendanceItem>>>(UiState.Success(emptyList()))
            } else {
                agendaRepository.observeRosterWithAttendance(agenda.id)
                    .map<List<RosterAttendanceItem>, UiState<List<RosterAttendanceItem>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat daftar hadir")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val pollsState: StateFlow<UiState<List<Poll>>> = pollRepository.observePolls()
        .map<List<Poll>, UiState<List<Poll>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat polling")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val myPollVotesState: StateFlow<Map<String, PollVote>> = pollsState
        .flatMapLatest { state ->
            val polls = (state as? UiState.Success)?.data.orEmpty()
            if (polls.isEmpty() || currentUserId.isBlank()) {
                flowOf(emptyMap())
            } else {
                combine(
                    polls.map { poll ->
                        pollRepository.observeMyVote(poll.id, currentUserId)
                            .map { vote -> poll.id to vote }
                    }
                ) { pairs ->
                    buildMap {
                        pairs.forEach { (pollId, vote) ->
                            if (vote != null) put(pollId, vote)
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    @OptIn(ExperimentalCoroutinesApi::class)
    val selectedPollVotesState: StateFlow<UiState<List<PollVote>>> = _selectedPollForDetail
        .flatMapLatest { poll ->
            if (poll == null) {
                flowOf<UiState<List<PollVote>>>(UiState.Success(emptyList()))
            } else {
                pollRepository.observePollVotes(poll.id)
                    .map<List<PollVote>, UiState<List<PollVote>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat daftar pemilih")) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = combine(
        pollRepository.observeNotifications(),
        preferencesRepository.dismissedNotificationIdsFlow(currentUserId)
    ) { list, dismissedIds ->
        val visible = list.filter { it.id !in dismissedIds }
        triggerLocalAlertsForFreshNotifications(visible)
        UiState.Success(visible) as UiState<List<AppNotification>>
    }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat notifikasi")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val announcementsState: StateFlow<UiState<List<Announcement>>> = announcementRepository.observeAnnouncements()
        .map<List<Announcement>, UiState<List<Announcement>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat pengumuman")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val allUsersState: StateFlow<UiState<List<UserProfile>>> = currentProfileFlow
        .flatMapLatest { profile ->
            if (profile?.parsedRole?.canViewMembersDirectory == true) {
                superAdminRepository.observeAllUsers()
                    .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat daftar akun")) }
            } else {
                flowOf<UiState<List<UserProfile>>>(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val auditLogsState: StateFlow<UiState<List<AuditLog>>> = currentProfileFlow
        .flatMapLatest { profile ->
            if (profile?.parsedRole?.canViewAuditLogs == true) {
                superAdminRepository.observeAuditLogs()
                    .map<List<AuditLog>, UiState<List<AuditLog>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat audit log")) }
            } else {
                flowOf<UiState<List<AuditLog>>>(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    @OptIn(ExperimentalCoroutinesApi::class)
    val passwordResetRequestsState: StateFlow<UiState<List<PasswordResetRequest>>> = currentProfileFlow
        .flatMapLatest { profile ->
            if (profile?.parsedRole?.canManageUsers == true) {
                superAdminRepository.observePasswordResetRequests()
                    .map<List<PasswordResetRequest>, UiState<List<PasswordResetRequest>>> { UiState.Success(it) }
                    .catch { error -> emit(unwrapFirestoreError(error, "Gagal memuat permintaan reset password")) }
            } else {
                flowOf<UiState<List<PasswordResetRequest>>>(UiState.Success(emptyList()))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        NotificationHelper.ensureChannels(appContext)
        NotificationHelper.schedulePeriodicBackgroundSync(appContext)
    }

    private fun triggerLocalAlertsForFreshNotifications(items: List<AppNotification>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val notified = preferencesRepository.getNotifiedIds()
            if (notified.isEmpty()) {
                // First run on device: mark existing historical feed as seen to avoid notification spam
                preferencesRepository.markIdsNotified(items.map { it.id }, System.currentTimeMillis())
                return@launch
            }
            val fresh = items.filter { it.id.isNotBlank() && it.id !in notified && it.createdByUid != currentUserId }
            fresh.take(2).forEach { notif ->
                NotificationHelper.showNotification(
                    context = appContext,
                    notificationId = notif.id.hashCode(),
                    title = notif.title,
                    body = notif.body,
                    category = notif.parsedCategory,
                    referenceId = notif.referenceId
                )
            }
            if (fresh.isNotEmpty()) {
                preferencesRepository.markIdsNotified(fresh.map { it.id }, System.currentTimeMillis())
            }
        }
    }

    // --- Finance Actions ---
    fun setFinanceTypeFilter(type: TransactionType?) {
        _financeFilter.value = _financeFilter.value.copy(typeFilter = type, limit = 25L)
    }

    fun setFinanceMonthFilter(monthKey: String?) {
        _financeFilter.value = _financeFilter.value.copy(monthKey = monthKey, limit = 25L)
    }

    fun loadMoreTransactions() {
        _financeFilter.value = _financeFilter.value.copy(limit = _financeFilter.value.limit + 25L)
    }

    fun saveTransaction(
        existing: FinanceTransaction?,
        type: TransactionType,
        amount: Long,
        category: String,
        title: String,
        notes: String,
        dateMillis: Long,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            financeRepository.saveTransaction(
                existingTransaction = existing,
                type = type,
                amount = amount,
                category = category,
                title = title,
                notes = notes,
                transactionDateMillis = dateMillis,
                actor = actor
            ).onSuccess {
                _snackbarMessage.value = if (existing == null) "Transaksi kas berhasil dicatat." else "Transaksi kas diperbarui."
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal menyimpan transaksi."
            }
            _actionBusy.value = false
        }
    }

    fun deleteTransaction(tx: FinanceTransaction, actor: UserProfile) {
        viewModelScope.launch {
            _actionBusy.value = true
            financeRepository.deleteTransaction(tx, actor)
                .onSuccess { _snackbarMessage.value = "Transaksi '${tx.title}' dihapus." }
                .onFailure { err -> _snackbarMessage.value = err.message ?: "Gagal menghapus transaksi." }
            _actionBusy.value = false
        }
    }

    // --- Agenda, QR & Manual Attendance ---
    fun selectAgendaForRoster(agenda: Agenda?) {
        _selectedAgendaForRoster.value = agenda
    }

    fun createAgenda(
        title: String,
        description: String,
        locationName: String,
        eventAtMillis: Long,
        qrActive: Boolean,
        actor: UserProfile,
        onSuccess: (Agenda) -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            agendaRepository.createAgenda(title, description, locationName, eventAtMillis, qrActive, actor)
                .onSuccess { agenda ->
                    NotificationHelper.scheduleAgendaReminder(appContext, agenda)
                    _snackbarMessage.value = "Agenda dibuat & notifikasi pengingat dikirim."
                    onSuccess(agenda)
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal membuat agenda."
                }
            _actionBusy.value = false
        }
    }

    fun toggleQrActive(agenda: Agenda, active: Boolean, actor: UserProfile) {
        viewModelScope.launch {
            agendaRepository.toggleQrActive(agenda, active, actor)
                .onSuccess {
                    _snackbarMessage.value = if (active) "Sesi QR diaktifkan." else "Sesi QR ditutup."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mengubah status QR."
                }
        }
    }

    fun regenerateQrToken(agenda: Agenda, actor: UserProfile) {
        viewModelScope.launch {
            agendaRepository.regenerateQrToken(agenda, actor)
                .onSuccess { _snackbarMessage.value = "Token QR baru berhasil dibuat." }
                .onFailure { err -> _snackbarMessage.value = err.message ?: "Gagal memperbarui QR." }
        }
    }

    fun submitQrScan(rawPayload: String, actor: UserProfile) {
        if (_actionBusy.value) return
        viewModelScope.launch {
            _actionBusy.value = true
            agendaRepository.scanQrAttendance(rawPayload, actor)
                .onSuccess { msg -> _scanResultMessage.value = true to msg }
                .onFailure { err -> _scanResultMessage.value = false to (err.message ?: "Gagal memproses QR.") }
            _actionBusy.value = false
        }
    }

    fun clearScanResult() {
        _scanResultMessage.value = null
    }

    fun updateManualAttendance(
        agenda: Agenda,
        targetMember: UserProfile,
        status: AttendanceStatus,
        note: String,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            agendaRepository.updateManualAttendance(agenda, targetMember, status, note, actor)
                .onSuccess {
                    _snackbarMessage.value = "Presensi ${targetMember.fullName} diubah ke ${status.labelId}."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mengubah presensi."
                }
            _actionBusy.value = false
        }
    }

    fun deleteAgenda(
        agenda: Agenda,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            agendaRepository.deleteAgenda(agenda, actor)
                .onSuccess {
                    if (_selectedAgendaForRoster.value?.id == agenda.id) {
                        _selectedAgendaForRoster.value = null
                    }
                    _snackbarMessage.value = "Agenda '${agenda.title}' dihapus permanen."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus agenda."
                }
            _actionBusy.value = false
        }
    }

    // --- Open Polls ---
    fun selectPollForDetail(poll: Poll?) {
        _selectedPollForDetail.value = poll
    }

    fun createPoll(
        question: String,
        description: String,
        options: List<String>,
        allowComments: Boolean,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            pollRepository.createPoll(question, description, options, allowComments, actor)
                .onSuccess {
                    _snackbarMessage.value = "Polling terbuka dipublikasikan."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal membuat polling."
                }
            _actionBusy.value = false
        }
    }

    fun togglePollActive(poll: Poll, active: Boolean, actor: UserProfile) {
        viewModelScope.launch {
            pollRepository.togglePollActive(poll, active, actor)
                .onSuccess {
                    _snackbarMessage.value = if (active) "Polling dibuka kembali." else "Polling ditutup."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal memperbarui status polling."
                }
        }
    }

    fun castVote(
        pollId: String,
        option: PollOption,
        commentText: String,
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            pollRepository.castOrUpdateVote(pollId, option, commentText, actor)
                .onSuccess { isEdit ->
                    _snackbarMessage.value = if (isEdit) {
                        "Pilihan dan komentar polling berhasil diperbarui."
                    } else {
                        "Suara dan komentar Anda tercatat."
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mengirim suara."
                }
            _actionBusy.value = false
        }
    }

    fun deletePollVote(
        poll: Poll,
        vote: PollVote,
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            pollRepository.deletePollVote(poll, vote, actor)
                .onSuccess {
                    _snackbarMessage.value = "Jawaban @${vote.voterUsername} berhasil dihapus."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus jawaban pemilih."
                }
            _actionBusy.value = false
        }
    }

    fun deletePoll(
        poll: Poll,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            pollRepository.deletePoll(poll, actor)
                .onSuccess {
                    if (_selectedPollForDetail.value?.id == poll.id) {
                        _selectedPollForDetail.value = null
                    }
                    _snackbarMessage.value = "Polling dihapus permanen."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus polling."
                }
            _actionBusy.value = false
        }
    }

    // --- Notifications ---
    fun removeNotification(notification: AppNotification, actor: UserProfile) {
        viewModelScope.launch {
            if (actor.parsedRole.canDeleteNotificationsPermanently) {
                pollRepository.deleteNotification(notification, actor)
                    .onSuccess { _snackbarMessage.value = "Notifikasi dihapus permanen." }
                    .onFailure { err -> _snackbarMessage.value = err.message ?: "Gagal menghapus notifikasi." }
            } else {
                preferencesRepository.dismissNotifications(actor.id, listOf(notification.id))
                _snackbarMessage.value = "Notifikasi disembunyikan."
            }
        }
    }

    fun clearAllNotifications(
        notifications: List<AppNotification>,
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        if (notifications.isEmpty()) return
        viewModelScope.launch {
            if (actor.parsedRole.canDeleteNotificationsPermanently) {
                _actionBusy.value = true
                pollRepository.deleteNotificationsBatch(notifications, actor)
                    .onSuccess { count ->
                        _snackbarMessage.value = "Semua notifikasi ($count) dihapus permanen."
                        onSuccess()
                    }
                    .onFailure { err ->
                        _snackbarMessage.value = err.message ?: "Gagal membersihkan notifikasi."
                    }
                _actionBusy.value = false
            } else {
                preferencesRepository.dismissNotifications(actor.id, notifications.map { it.id })
                _snackbarMessage.value = "Semua notifikasi dibersihkan dari tampilan Anda."
                onSuccess()
            }
        }
    }

    // --- Announcements ---
    fun createAnnouncement(
        title: String,
        body: String,
        pinned: Boolean,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            announcementRepository.createAnnouncement(title, body, pinned, actor)
                .onSuccess {
                    _snackbarMessage.value = "Pengumuman disiarkan ke seluruh anggota."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mengirim pengumuman."
                }
            _actionBusy.value = false
        }
    }

    fun toggleAnnouncementPinned(announcement: Announcement, pinned: Boolean, actor: UserProfile) {
        viewModelScope.launch {
            announcementRepository.togglePinned(announcement, pinned, actor)
                .onSuccess {
                    _snackbarMessage.value = if (pinned) "Pengumuman disematkan." else "Sematan pengumuman dilepas."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mengubah sematan pengumuman."
                }
        }
    }

    fun deleteAnnouncement(announcement: Announcement, actor: UserProfile) {
        viewModelScope.launch {
            _actionBusy.value = true
            announcementRepository.deleteAnnouncement(announcement, actor)
                .onSuccess { _snackbarMessage.value = "Pengumuman dihapus." }
                .onFailure { err -> _snackbarMessage.value = err.message ?: "Gagal menghapus pengumuman." }
            _actionBusy.value = false
        }
    }

    // --- Super Admin User Management ---
    fun createMemberAccount(
        username: String,
        fullName: String,
        role: UserRole,
        temporaryPassword: String,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            authRepository.createMemberAccount(username, fullName, role, temporaryPassword, actor)
                .onSuccess {
                    _snackbarMessage.value = "Akun @$username dibuat (wajib ganti password saat login pertama)."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal membuat akun."
                }
            _actionBusy.value = false
        }
    }

    fun importMembersFromCsv(
        validRows: List<CsvValidMemberRow>,
        preSkippedRows: List<CsvSkippedRow>,
        fallbackPassword: String,
        actor: UserProfile,
        onDone: () -> Unit
    ) {
        if (_actionBusy.value) return
        val cleanFallback = fallbackPassword.trim()
        val needsFallback = validRows.any { it.passwordFromCsv.isNullOrBlank() }
        if (needsFallback && cleanFallback.length < 6) {
            _snackbarMessage.value = "Password default minimal 6 karakter karena ada baris CSV tanpa password."
            return
        }
        if (validRows.isEmpty()) {
            _csvImportReport.value = CsvImportReport(createdCount = 0, skippedRows = preSkippedRows)
            onDone()
            return
        }

        viewModelScope.launch {
            _actionBusy.value = true
            var createdCount = 0
            val allSkipped = preSkippedRows.toMutableList()
            validRows.forEachIndexed { index, row ->
                _csvImportProgress.value = CsvImportProgress(
                    processed = index + 1,
                    total = validRows.size,
                    currentUsername = row.username
                )
                val passwordToUse = row.passwordFromCsv?.takeIf { it.isNotBlank() } ?: cleanFallback
                authRepository.createMemberAccount(
                    rawUsername = row.username,
                    fullName = row.fullName,
                    role = row.role,
                    temporaryPassword = passwordToUse,
                    actor = actor,
                    writeAuditLog = false
                ).onSuccess {
                    createdCount++
                }.onFailure { err ->
                    allSkipped.add(
                        CsvSkippedRow(
                            rowNumber = row.rowNumber,
                            username = row.username,
                            reason = err.message ?: "Gagal membuat akun di sistem."
                        )
                    )
                }
            }
            if (createdCount > 0) {
                authRepository.recordBulkImportAuditLog(createdCount, allSkipped.size, actor)
            }
            _csvImportProgress.value = null
            _csvImportReport.value = CsvImportReport(
                createdCount = createdCount,
                skippedRows = allSkipped.sortedBy { it.rowNumber }
            )
            _actionBusy.value = false
            onDone()
        }
    }

    fun clearCsvImportReport() {
        _csvImportReport.value = null
    }

    fun updateUserAccountByAdmin(
        targetUser: UserProfile,
        newUsername: String,
        newFullName: String? = null,
        newRole: UserRole,
        active: Boolean,
        requirePasswordChange: Boolean,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.updateUserAccountByAdmin(
                targetUser = targetUser,
                rawNewUsername = newUsername,
                newFullName = newFullName,
                newRole = newRole,
                active = active,
                requirePasswordChange = requirePasswordChange,
                actor = actor
            ).onSuccess {
                val cleanNewUsername = AuthRepository.normalizeUsername(newUsername)
                _snackbarMessage.value = if (cleanNewUsername != AuthRepository.normalizeUsername(targetUser.username)) {
                    "Username diubah ke @$cleanNewUsername & profil diperbarui."
                } else {
                    "Profil @$cleanNewUsername diperbarui."
                }
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal memperbarui akun."
            }
            _actionBusy.value = false
        }
    }

    fun updateSuperAdminOwnProfile(
        currentProfile: UserProfile,
        newFullName: String,
        newUsername: String,
        onSuccess: () -> Unit
    ) {
        if (_actionBusy.value) return
        val normalizedOld = AuthRepository.normalizeUsername(currentProfile.username)
        val normalizedNew = AuthRepository.normalizeUsername(newUsername)
        viewModelScope.launch {
            _actionBusy.value = true
            val result = if (normalizedNew == normalizedOld) {
                authRepository.updateOwnName(newFullName)
            } else {
                superAdminRepository.updateUserAccountByAdmin(
                    targetUser = currentProfile,
                    rawNewUsername = normalizedNew,
                    newFullName = newFullName,
                    newRole = UserRole.SUPER_ADMIN,
                    active = true,
                    requirePasswordChange = currentProfile.mustChangePassword,
                    actor = currentProfile
                )
            }
            result.onSuccess {
                _snackbarMessage.value = if (normalizedNew != normalizedOld) {
                    "Profil & username @$normalizedNew berhasil diperbarui."
                } else {
                    "Nama profil berhasil diperbarui."
                }
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal memperbarui profil."
            }
            _actionBusy.value = false
        }
    }

    fun checkForAppUpdate() {
        if (_appUpdateCheckBusy.value) return
        viewModelScope.launch {
            _appUpdateCheckBusy.value = true
            superAdminRepository.fetchAppUpdateConfigFromServer()
                .onSuccess { remoteConfig ->
                    _appUpdateDialogState.value = AppUpdateCheckDialogState(
                        config = remoteConfig,
                        checkedFromServer = true
                    )
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal memeriksa pembaruan aplikasi."
                }
            _appUpdateCheckBusy.value = false
        }
    }

    fun openCurrentAppUpdateDialog() {
        _appUpdateDialogState.value = AppUpdateCheckDialogState(
            config = appUpdateConfigState.value,
            checkedFromServer = false
        )
    }

    fun dismissAppUpdateDialog() {
        _appUpdateDialogState.value = null
    }

    fun dismissAppUpdateBanner(config: AppUpdateConfig) {
        val key = AppUpdateHelper.versionKey(config) ?: return
        viewModelScope.launch {
            preferencesRepository.dismissAppUpdateBanner(currentUserId, key)
            _snackbarMessage.value = "Banner update v${config.latestVersionName} disembunyikan hingga ada versi lebih baru."
        }
    }

    fun publishAppUpdate(
        latestVersionCode: Long,
        latestVersionName: String,
        driveUrl: String,
        releaseNotes: String,
        notifyMembers: Boolean,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        if (_actionBusy.value) return
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.publishAppUpdateConfig(
                latestVersionCode = latestVersionCode,
                latestVersionName = latestVersionName,
                driveUrl = driveUrl,
                releaseNotes = releaseNotes,
                notifyMembers = notifyMembers,
                actor = actor
            ).onSuccess {
                _snackbarMessage.value = "Info pembaruan aplikasi v${latestVersionName.trim()} berhasil dipublikasikan."
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal mempublikasikan info pembaruan aplikasi."
            }
            _actionBusy.value = false
        }
    }

    fun clearAppUpdate(
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        if (_actionBusy.value) return
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.clearAppUpdateConfigAndNotifications(actor)
                .onSuccess { result ->
                    if (result.deletedNotificationIds.isNotEmpty()) {
                        NotificationHelper.cancelNotifications(appContext, result.deletedNotificationIds)
                    }
                    preferencesRepository.clearDismissedAppUpdateBanner(currentUserId)
                    if (_appUpdateDialogState.value != null) {
                        _appUpdateDialogState.value = AppUpdateCheckDialogState(
                            config = null,
                            checkedFromServer = true
                        )
                    }
                    _snackbarMessage.value = when {
                        result.hadConfig && result.deletedNotificationIds.isNotEmpty() ->
                            "Info update ${result.deletedVersionLabel} & ${result.deletedNotificationIds.size} notifikasi lonceng dihapus."
                        result.hadConfig ->
                            "Info update ${result.deletedVersionLabel} berhasil dihapus."
                        result.deletedNotificationIds.isNotEmpty() ->
                            "${result.deletedNotificationIds.size} notifikasi update berhasil dihapus."
                        else ->
                            "Tidak ada info update atau notifikasi update yang aktif."
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus info pembaruan aplikasi."
                }
            _actionBusy.value = false
        }
    }

    fun deleteUserAccount(
        targetUser: UserProfile,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.deleteUserAccount(targetUser, actor)
                .onSuccess { summaryMsg ->
                    _snackbarMessage.value = summaryMsg
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus akun pengguna."
                }
            _actionBusy.value = false
        }
    }

    fun resolvePasswordResetRequest(
        request: PasswordResetRequest,
        actor: UserProfile
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.resolvePasswordResetRequest(request, actor)
                .onSuccess {
                    _snackbarMessage.value = "Permintaan reset @${request.username} ditandai selesai."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal memperbarui permintaan reset."
                }
            _actionBusy.value = false
        }
    }

    fun deletePasswordResetRequest(
        request: PasswordResetRequest,
        actor: UserProfile
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.deletePasswordResetRequest(request, actor)
                .onSuccess {
                    _snackbarMessage.value = "Permintaan reset @${request.username} dihapus."
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus permintaan reset."
                }
            _actionBusy.value = false
        }
    }

    fun resetMemberPassword(
        targetUser: UserProfile,
        newTemporaryPassword: String,
        actor: UserProfile,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            authRepository.resetMemberPasswordInApp(targetUser, newTemporaryPassword, actor)
                .onSuccess {
                    _snackbarMessage.value =
                        "Password @${targetUser.username} berhasil direset. Pengguna wajib mengganti sandi saat login berikutnya."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal mereset password pengguna."
                }
            _actionBusy.value = false
        }
    }

    fun deleteAuditLog(
        log: AuditLog,
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.deleteAuditLog(log, actor)
                .onSuccess {
                    _snackbarMessage.value = "Catatan audit dihapus."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menghapus audit log."
                }
            _actionBusy.value = false
        }
    }

    fun clearAllAuditLogs(
        logs: List<AuditLog>,
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        if (logs.isEmpty()) return
        viewModelScope.launch {
            _actionBusy.value = true
            superAdminRepository.deleteAuditLogsBatch(logs, actor)
                .onSuccess { count ->
                    _snackbarMessage.value = "Semua audit log ($count catatan) berhasil dihapus."
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal membersihkan audit log."
                }
            _actionBusy.value = false
        }
    }

    fun resetOrganizationDatabase(
        actor: UserProfile,
        onSuccess: () -> Unit = {}
    ) {
        if (_actionBusy.value) return
        viewModelScope.launch {
            _actionBusy.value = true
            _databaseCleanupProgress.value = "Mempersiapkan pembersihan database..."
            superAdminRepository.resetOrganizationDatabaseKeepingSuperAdmin(
                actor = actor,
                onProgress = { stepMessage ->
                    _databaseCleanupProgress.value = stepMessage
                }
            ).onSuccess { result ->
                _selectedAgendaForRoster.value = null
                _selectedPollForDetail.value = null
                preferencesRepository.clearNotificationState(currentUserId)
                _databaseCleanupResult.value = result
                _snackbarMessage.value = "Database berhasil dibersihkan. Hanya akun Super Admin yang tersisa."
                onSuccess()
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal membersihkan database."
            }
            _databaseCleanupProgress.value = null
            _actionBusy.value = false
        }
    }

    fun clearDatabaseCleanupResult() {
        _databaseCleanupResult.value = null
    }

    // --- PDF & CSV Report Export ---
    fun shareFinanceReport(format: ExportFormat, summary: FinanceSummary) {
        viewModelScope.launch {
            _actionBusy.value = true
            val filter = _financeFilter.value
            val filterLabel = buildFinanceFilterLabel(filter)
            val txRes = financeRepository.fetchTransactionsForExport(filter.typeFilter, filter.monthKey)
            txRes.onSuccess { txs ->
                val uriRes = when (format) {
                    ExportFormat.PDF -> exportService.createShareableFinancePdf(summary, txs, filterLabel)
                    ExportFormat.CSV, ExportFormat.XLSX -> exportService.createShareableFinanceCsv(summary, txs, filterLabel)
                }
                uriRes.onSuccess { uri ->
                    _shareUriEvent.value = uri to format.mimeType
                }.onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menyiapkan file laporan."
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal mengambil data transaksi."
            }
            _actionBusy.value = false
        }
    }

    fun requestSaveFinanceReport(format: ExportFormat) {
        val filter = _financeFilter.value
        val filterLabel = buildFinanceFilterLabel(filter)
        val name = "Laporan_Kas_BAMPER08_${filter.monthKey ?: "Semua"}.${format.extension}"
        _pendingSafExport.value = PendingExportRequest(
            target = ExportTarget.FINANCE,
            format = format,
            suggestedFileName = name,
            filterLabel = filterLabel
        )
    }

    fun shareAttendanceReport(format: ExportFormat, agenda: Agenda) {
        viewModelScope.launch {
            _actionBusy.value = true
            agendaRepository.fetchRosterForExport(agenda.id).onSuccess { roster ->
                val uriRes = when (format) {
                    ExportFormat.PDF -> exportService.createShareableAttendancePdf(agenda, roster)
                    ExportFormat.CSV, ExportFormat.XLSX -> exportService.createShareableAttendanceCsv(agenda, roster)
                }
                uriRes.onSuccess { uri ->
                    _shareUriEvent.value = uri to format.mimeType
                }.onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menyiapkan laporan presensi."
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal mengambil data presensi."
            }
            _actionBusy.value = false
        }
    }

    fun requestSaveAttendanceReport(format: ExportFormat, agenda: Agenda) {
        val safeTitle = agenda.title.replace(Regex("[^a-zA-Z0-9]+"), "_").take(24)
        _pendingSafExport.value = PendingExportRequest(
            target = ExportTarget.ATTENDANCE,
            format = format,
            suggestedFileName = "Presensi_${safeTitle}.${format.extension}",
            filterLabel = agenda.title,
            agenda = agenda
        )
    }

    fun shareAuditLogsPdf(logs: List<AuditLog>, filterLabel: String) {
        viewModelScope.launch {
            _actionBusy.value = true
            exportService.createShareableAuditLogsPdf(logs, filterLabel)
                .onSuccess { uri ->
                    _shareUriEvent.value = uri to ExportFormat.PDF.mimeType
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menyiapkan PDF Audit Log."
                }
            _actionBusy.value = false
        }
    }

    fun requestSaveAuditLogsPdf(logs: List<AuditLog>, filterLabel: String) {
        val safeFilter = filterLabel.replace(Regex("[^a-zA-Z0-9]+"), "_").take(20)
        _pendingSafExport.value = PendingExportRequest(
            target = ExportTarget.AUDIT_LOGS,
            format = ExportFormat.PDF,
            suggestedFileName = "Audit_Log_${safeFilter}.pdf",
            filterLabel = filterLabel,
            auditLogs = logs
        )
    }

    fun shareMembersReport(format: ExportFormat, users: List<UserProfile>, filterLabel: String) {
        val exportUsers = users.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        if (exportUsers.isEmpty()) {
            _snackbarMessage.value = "Tidak ada data anggota yang dapat diekspor."
            return
        }
        viewModelScope.launch {
            _actionBusy.value = true
            val uriRes = when (format) {
                ExportFormat.PDF -> exportService.createShareableMembersPdf(exportUsers, filterLabel)
                ExportFormat.CSV -> exportService.createShareableMembersCsv(exportUsers, filterLabel)
                ExportFormat.XLSX -> exportService.createShareableMembersXlsx(exportUsers, filterLabel)
            }
            uriRes.onSuccess { uri ->
                _shareUriEvent.value = uri to format.mimeType
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Gagal menyiapkan daftar anggota."
            }
            _actionBusy.value = false
        }
    }

    fun requestSaveMembersReport(format: ExportFormat, users: List<UserProfile>, filterLabel: String) {
        val exportUsers = users.filter { it.parsedRole != UserRole.SUPER_ADMIN }
        if (exportUsers.isEmpty()) {
            _snackbarMessage.value = "Tidak ada data anggota yang dapat diekspor."
            return
        }
        val safeFilter = filterLabel.replace(Regex("[^a-zA-Z0-9]+"), "_").take(20)
        _pendingSafExport.value = PendingExportRequest(
            target = ExportTarget.MEMBERS,
            format = format,
            suggestedFileName = "Daftar_Anggota_${safeFilter}.${format.extension}",
            filterLabel = filterLabel,
            users = exportUsers
        )
    }

    fun shareMemberCsvTemplate() {
        viewModelScope.launch {
            _actionBusy.value = true
            exportService.createShareableMemberTemplateCsv()
                .onSuccess { uri ->
                    _shareUriEvent.value = uri to ExportFormat.CSV.mimeType
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.message ?: "Gagal menyiapkan template CSV."
                }
            _actionBusy.value = false
        }
    }

    fun requestSaveMemberCsvTemplate() {
        _pendingSafExport.value = PendingExportRequest(
            target = ExportTarget.MEMBER_CSV_TEMPLATE,
            format = ExportFormat.CSV,
            suggestedFileName = "Template_Impor_Anggota_BAMPER08.csv",
            filterLabel = "Template CSV"
        )
    }

    fun completeSafExport(uri: Uri, summary: FinanceSummary) {
        val req = _pendingSafExport.value ?: return
        _pendingSafExport.value = null
        viewModelScope.launch {
            _actionBusy.value = true
            when (req.target) {
                ExportTarget.FINANCE -> {
                    val filter = _financeFilter.value
                    financeRepository.fetchTransactionsForExport(filter.typeFilter, filter.monthKey)
                        .onSuccess { txs ->
                            val res = when (req.format) {
                                ExportFormat.PDF -> exportService.writeFinancePdfToUri(uri, summary, txs, req.filterLabel)
                                ExportFormat.CSV, ExportFormat.XLSX -> exportService.writeFinanceCsvToUri(uri, summary, txs, req.filterLabel)
                            }
                            res.onSuccess { _snackbarMessage.value = "Laporan ${req.format.labelId} tersimpan." }
                                .onFailure { _snackbarMessage.value = it.message ?: "Gagal menyimpan file." }
                        }
                        .onFailure { _snackbarMessage.value = it.message ?: "Gagal mengambil data kas." }
                }
                ExportTarget.ATTENDANCE -> {
                    val agenda = req.agenda
                    if (agenda != null) {
                        agendaRepository.fetchRosterForExport(agenda.id)
                            .onSuccess { roster ->
                                val res = when (req.format) {
                                    ExportFormat.PDF -> exportService.writeAttendancePdfToUri(uri, agenda, roster)
                                    ExportFormat.CSV, ExportFormat.XLSX -> exportService.writeAttendanceCsvToUri(uri, agenda, roster)
                                }
                                res.onSuccess { _snackbarMessage.value = "Rekap presensi ${req.format.labelId} tersimpan." }
                                    .onFailure { _snackbarMessage.value = it.message ?: "Gagal menyimpan file." }
                            }
                            .onFailure { _snackbarMessage.value = it.message ?: "Gagal mengambil data presensi." }
                    }
                }
                ExportTarget.AUDIT_LOGS -> {
                    val res = exportService.writeAuditLogsPdfToUri(uri, req.auditLogs, req.filterLabel)
                    res.onSuccess { _snackbarMessage.value = "Dokumen PDF Audit Log tersimpan." }
                        .onFailure { _snackbarMessage.value = it.message ?: "Gagal menyimpan PDF Audit Log." }
                }
                ExportTarget.MEMBERS -> {
                    val res = when (req.format) {
                        ExportFormat.PDF -> exportService.writeMembersPdfToUri(uri, req.users, req.filterLabel)
                        ExportFormat.CSV -> exportService.writeMembersCsvToUri(uri, req.users, req.filterLabel)
                        ExportFormat.XLSX -> exportService.writeMembersXlsxToUri(uri, req.users, req.filterLabel)
                    }
                    res.onSuccess { _snackbarMessage.value = "Daftar anggota ${req.format.labelId} tersimpan." }
                        .onFailure { _snackbarMessage.value = it.message ?: "Gagal menyimpan daftar anggota." }
                }
                ExportTarget.MEMBER_CSV_TEMPLATE -> {
                    exportService.writeMemberTemplateCsvToUri(uri)
                        .onSuccess { _snackbarMessage.value = "Template CSV impor anggota tersimpan." }
                        .onFailure { _snackbarMessage.value = it.message ?: "Gagal menyimpan template CSV." }
                }
            }
            _actionBusy.value = false
        }
    }

    fun clearPendingSafExport() {
        _pendingSafExport.value = null
    }

    fun clearShareEvent() {
        _shareUriEvent.value = null
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    private fun buildFinanceFilterLabel(filter: FinanceFilter): String {
        val typeText = filter.typeFilter?.labelId ?: "Semua Tipe"
        val monthText = filter.monthKey ?: "Semua Bulan"
        return "$typeText ($monthText)"
    }

    private fun <T> unwrapFirestoreError(error: Throwable, fallback: String): UiState<T> {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w("MainFeatureVM", fallback, fsError ?: error)
        return UiState.Error(friendlyFirestoreMessage(error, fallback))
    }
}
