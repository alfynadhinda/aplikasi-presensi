package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val labelId: String, val badgeDesc: String) {
    SUPER_ADMIN("Super Admin", "Akses penuh seluruh sistem"),
    KETUA("Ketua", "Pimpinan organisasi, agenda, QR & polling"),
    WAKIL_KETUA("Wakil Ketua", "Wakil pimpinan organisasi, agenda, QR & polling"),
    SEKRETARIS("Sekretaris", "Admin agenda, QR presensi, koreksi hadir & polling"),
    BENDAHARA("Bendahara", "Admin keuangan & transaksi kas"),
    BENDAHARA_RT("Bendahara RT", "Catat pemasukan & pengeluaran kas RT"),
    ANGGOTA("Anggota", "Presensi QR, pantau kas & polling");

    val canManageUsers: Boolean get() = this == SUPER_ADMIN
    val canRecordFinance: Boolean get() = this == SUPER_ADMIN || this == BENDAHARA || this == BENDAHARA_RT
    val canManageFinance: Boolean get() = this == SUPER_ADMIN || this == BENDAHARA
    val canManageAgendasAndQr: Boolean get() = this == SUPER_ADMIN || this == KETUA || this == WAKIL_KETUA || this == SEKRETARIS
    val canEditManualAttendance: Boolean get() = this == SUPER_ADMIN || this == KETUA || this == WAKIL_KETUA || this == SEKRETARIS
    val canManagePolls: Boolean get() = this == SUPER_ADMIN || this == KETUA || this == WAKIL_KETUA || this == SEKRETARIS
    val canViewAuditLogs: Boolean get() = this == SUPER_ADMIN
    val canViewMembersDirectory: Boolean get() =
        this == SUPER_ADMIN || this == KETUA || this == WAKIL_KETUA || this == SEKRETARIS || this == BENDAHARA
    val canCreateAnnouncements: Boolean get() =
        this == SUPER_ADMIN || this == KETUA || this == WAKIL_KETUA || this == SEKRETARIS || this == BENDAHARA || this == BENDAHARA_RT
    val canDeletePolls: Boolean get() = this == SUPER_ADMIN
    val canDeletePollVotes: Boolean get() = this == SUPER_ADMIN
    val canDeleteAgendas: Boolean get() = this == SUPER_ADMIN
    val canDeleteNotificationsPermanently: Boolean get() = this == SUPER_ADMIN
    val canScanQrForSelf: Boolean get() = this != SUPER_ADMIN

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: ANGGOTA
    }
}

enum class AttendanceStatus(val labelId: String) {
    HADIR("Hadir"),
    IZIN("Izin"),
    TIDAK_HADIR("Tidak Hadir");

    companion object {
        fun fromRaw(raw: String?): AttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: HADIR
    }
}

enum class AttendanceMethod(val labelId: String) {
    QR_SCAN("Scan QR"),
    MANUAL_ADMIN("Edit Manual");

    companion object {
        fun fromRaw(raw: String?): AttendanceMethod =
            entries.firstOrNull { it.name == raw } ?: QR_SCAN
    }
}

enum class TransactionType(val labelId: String) {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: INCOME
    }
}

enum class NotificationCategory(val labelId: String) {
    AGENDA("Agenda"),
    FINANCE("Keuangan"),
    POLL("Polling"),
    ANNOUNCEMENT("Pengumuman"),
    SYSTEM("Sistem");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val username: String = "",
    val fullName: String = "",
    val role: String = UserRole.ANGGOTA.name,
    val mustChangePassword: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class Agenda(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val locationName: String = "",
    val eventAt: Timestamp? = null,
    val qrToken: String = "",
    val qrActive: Boolean = true,
    val attendanceCount: Long = 0L,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val uid: String = "",
    val memberName: String = "",
    val username: String = "",
    val status: String = AttendanceStatus.HADIR.name,
    val method: String = AttendanceMethod.QR_SCAN.name,
    val note: String? = null,
    val editedByUid: String? = null,
    val editedByName: String? = null,
    @ServerTimestamp val scannedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: AttendanceStatus get() = AttendanceStatus.fromRaw(status)
    val parsedMethod: AttendanceMethod get() = AttendanceMethod.fromRaw(method)
}

@Keep
@IgnoreExtraProperties
data class FinanceSummary(
    @DocumentId val id: String = "",
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val balance: Long = 0L,
    val transactionCount: Long = 0L,
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinanceTransaction(
    @DocumentId val id: String = "",
    val type: String = TransactionType.INCOME.name,
    val amount: Long = 0L,
    val category: String = "",
    val title: String = "",
    val notes: String = "",
    val transactionDate: Timestamp? = null,
    val monthKey: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: TransactionType get() = TransactionType.fromRaw(type)
}

@Keep
@IgnoreExtraProperties
data class PollOption(
    val id: String = "",
    val label: String = "",
    val voteCount: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Poll(
    @DocumentId val id: String = "",
    val question: String = "",
    val description: String = "",
    val options: List<PollOption> = emptyList(),
    val totalVotes: Long = 0L,
    val active: Boolean = true,
    val allowComments: Boolean = true,
    val createdByUid: String = "",
    val createdByName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PollVote(
    @DocumentId val id: String = "",
    val uid: String = "",
    val voterName: String = "",
    val voterUsername: String = "",
    val voterRole: String = UserRole.ANGGOTA.name,
    val optionId: String = "",
    val optionLabel: String = "",
    val commentText: String = "",
    @ServerTimestamp val votedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(voterRole)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val referenceId: String = "",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedCategory: NotificationCategory get() = NotificationCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val actorRole: String = UserRole.ANGGOTA.name,
    val action: String = "",
    val targetSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(actorRole)
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val pinned: Boolean = false,
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = UserRole.KETUA.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAuthorRole: UserRole get() = UserRole.fromRaw(authorRole)
}

data class RosterAttendanceItem(
    val user: UserProfile,
    val record: AttendanceRecord?
)

enum class ResetRequestStatus(val labelId: String) {
    PENDING("Menunggu"),
    RESOLVED("Selesai");

    companion object {
        fun fromRaw(raw: String?): ResetRequestStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class PasswordResetRequest(
    @DocumentId val id: String = "",
    val username: String = "",
    val requesterName: String = "",
    val contactOrNote: String = "",
    val status: String = ResetRequestStatus.PENDING.name,
    val resolvedByUid: String? = null,
    val resolvedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val resolvedAt: Timestamp? = null
) {
    val parsedStatus: ResetRequestStatus get() = ResetRequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AppUpdateConfig(
    @DocumentId val id: String = "",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val driveUrl: String = "",
    val releaseNotes: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

