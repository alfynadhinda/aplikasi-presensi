package com.example.data

import com.example.model.AttendanceStatus
import com.example.model.AuditLog
import com.example.model.PasswordResetRequest
import com.example.model.ResetRequestStatus
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class DatabaseCleanupResult(
    val deletedUsersCount: Int,
    val deletedUsernamesCount: Int,
    val deletedAgendasCount: Int,
    val deletedAttendancesCount: Int,
    val deletedPollsCount: Int,
    val deletedVotesCount: Int,
    val deletedTransactionsCount: Int,
    val deletedAnnouncementsCount: Int,
    val deletedNotificationsCount: Int,
    val deletedResetRequestsCount: Int,
    val deletedAuditLogsCount: Int,
    val preservedSuperAdminsCount: Int
) {
    val totalDeletedDocuments: Int
        get() = deletedUsersCount +
            deletedUsernamesCount +
            deletedAgendasCount +
            deletedAttendancesCount +
            deletedPollsCount +
            deletedVotesCount +
            deletedTransactionsCount +
            deletedAnnouncementsCount +
            deletedNotificationsCount +
            deletedResetRequestsCount +
            deletedAuditLogsCount
}

class SuperAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .orderBy("fullName", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "users")
                }
                throw error
            }

    fun observeAuditLogs(limitCount: Long = 50): Flow<List<AuditLog>> =
        db.collection("audit_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "audit_logs")
                }
                throw error
            }

    fun observePasswordResetRequests(limitCount: Long = 50): Flow<List<PasswordResetRequest>> =
        db.collection("password_reset_requests")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(PasswordResetRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "password_reset_requests")
                }
                throw error
            }

    suspend fun updateUserRoleAndStatus(
        targetUser: UserProfile,
        newRole: UserRole,
        active: Boolean,
        requirePasswordChange: Boolean,
        actor: UserProfile
    ): Result<Unit> {
        val path = "users/${targetUser.id}"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang dapat mengubah jabatan atau status akun."
            }
            if (targetUser.id == adminUid && !active) {
                return Result.failure(IllegalStateException("Tidak dapat menonaktifkan akun sendiri."))
            }

            val batch = db.batch()
            batch.update(
                db.collection("users").document(targetUser.id),
                mapOf(
                    "role" to newRole.name,
                    "active" to active,
                    "mustChangePassword" to requirePasswordChange,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("usernames").document(targetUser.username),
                mapOf("active" to active)
            )
            val logRef = db.collection("audit_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to adminUid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "CHANGE_ROLE",
                    "targetSummary" to "Update @${targetUser.username}: role=${newRole.labelId}, aktif=$active, wajibGantiPass=$requirePasswordChange".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccount(
        targetUser: UserProfile,
        actor: UserProfile
    ): Result<String> {
        var currentPath = "users/${targetUser.id}"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak menghapus akun pengguna."
            }
            if (targetUser.id == adminUid) {
                return Result.failure(IllegalStateException("Tidak dapat menghapus akun Anda sendiri."))
            }
            if (targetUser.parsedRole == UserRole.SUPER_ADMIN) {
                return Result.failure(IllegalStateException("Akun dengan peran Super Admin tidak dapat dihapus."))
            }
            if (targetUser.id.isBlank() || targetUser.username.isBlank()) {
                return Result.failure(IllegalArgumentException("Data akun tidak valid."))
            }

            // 1. Delete user's attendance entries across all agendas and adjust HADIR counts atomically
            currentPath = "agendas"
            val agendasSnap = db.collection("agendas").get().await()
            var deletedAttendances = 0
            val nonHadirAttendanceRefs = mutableListOf<DocumentReference>()
            for (agendaDoc in agendasSnap.documents) {
                val attendanceRef = agendaDoc.reference.collection("attendances").document(targetUser.id)
                val attendanceSnap = attendanceRef.get().await()
                if (!attendanceSnap.exists()) continue

                if (attendanceSnap.getString("status") == AttendanceStatus.HADIR.name) {
                    db.runTransaction { tx ->
                        val agSnap = tx.get(agendaDoc.reference)
                        val attSnap = tx.get(attendanceRef)
                        if (attSnap.exists()) {
                            tx.delete(attendanceRef)
                            if (agSnap.exists()) {
                                val wasHadir = attSnap.getString("status") == AttendanceStatus.HADIR.name
                                if (wasHadir) {
                                    val newCount = ((agSnap.getLong("attendanceCount") ?: 0L) - 1L).coerceAtLeast(0L)
                                    tx.update(
                                        agendaDoc.reference,
                                        mapOf(
                                            "attendanceCount" to newCount,
                                            "updatedAt" to FieldValue.serverTimestamp()
                                        )
                                    )
                                }
                            }
                        }
                    }.await()
                } else {
                    nonHadirAttendanceRefs.add(attendanceRef)
                }
                deletedAttendances++
            }
            commitDeletesInChunks(nonHadirAttendanceRefs)

            // 2. Delete user's poll votes across all polls and adjust vote totals atomically
            currentPath = "polls"
            val pollsSnap = db.collection("polls").get().await()
            var deletedVotes = 0
            for (pollDoc in pollsSnap.documents) {
                val voteRef = pollDoc.reference.collection("votes").document(targetUser.id)
                val voteCheck = voteRef.get().await()
                if (!voteCheck.exists()) continue

                db.runTransaction { tx ->
                    val pollSnap = tx.get(pollDoc.reference)
                    val voteSnap = tx.get(voteRef)
                    if (!voteSnap.exists()) return@runTransaction

                    val chosenOptionId = voteSnap.getString("optionId").orEmpty()
                    tx.delete(voteRef)

                    if (pollSnap.exists()) {
                        @Suppress("UNCHECKED_CAST")
                        val rawOptions = pollSnap.get("options") as? List<Map<String, Any?>> ?: emptyList()
                        val updatedOptions = rawOptions.map { item ->
                            val optId = item["id"] as? String ?: ""
                            val label = item["label"] as? String ?: ""
                            val count = (item["voteCount"] as? Number)?.toLong() ?: 0L
                            val nextCount = if (optId == chosenOptionId) (count - 1L).coerceAtLeast(0L) else count
                            mapOf("id" to optId, "label" to label, "voteCount" to nextCount)
                        }
                        val nextTotal = ((pollSnap.getLong("totalVotes") ?: 0L) - 1L).coerceAtLeast(0L)
                        tx.update(
                            pollDoc.reference,
                            mapOf(
                                "options" to updatedOptions,
                                "totalVotes" to nextTotal,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }.await()
                deletedVotes++
            }

            // 3. Delete all finance transactions recorded by target user & adjust finance_summary/overview
            currentPath = "transactions"
            val txSnap = db.collection("transactions")
                .whereEqualTo("recordedByUid", targetUser.id)
                .get()
                .await()
            var removedIncome = 0L
            var removedExpense = 0L
            val txRefs = txSnap.documents.map { doc ->
                val amount = (doc.getLong("amount") ?: 0L).coerceAtLeast(0L)
                when (TransactionType.fromRaw(doc.getString("type"))) {
                    TransactionType.INCOME -> removedIncome += amount
                    TransactionType.EXPENSE -> removedExpense += amount
                }
                doc.reference
            }
            val deletedTransactions = txRefs.size
            if (txRefs.isNotEmpty()) {
                commitDeletesInChunks(txRefs)
                currentPath = "finance_summary/overview"
                val summaryRef = db.collection("finance_summary").document("overview")
                db.runTransaction { tx ->
                    val summarySnap = tx.get(summaryRef)
                    if (!summarySnap.exists()) return@runTransaction
                    val nextIncome = ((summarySnap.getLong("totalIncome") ?: 0L) - removedIncome).coerceAtLeast(0L)
                    val nextExpense = ((summarySnap.getLong("totalExpense") ?: 0L) - removedExpense).coerceAtLeast(0L)
                    val nextCount = ((summarySnap.getLong("transactionCount") ?: 0L) - deletedTransactions.toLong()).coerceAtLeast(0L)
                    tx.set(
                        summaryRef,
                        mapOf(
                            "totalIncome" to nextIncome,
                            "totalExpense" to nextExpense,
                            "balance" to (nextIncome - nextExpense),
                            "transactionCount" to nextCount,
                            "updatedByUid" to adminUid,
                            "updatedByName" to actor.fullName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            }

            // 4. Delete announcements and notifications created by target user
            currentPath = "announcements"
            val annSnap = db.collection("announcements")
                .whereEqualTo("authorUid", targetUser.id)
                .get()
                .await()
            val deletedAnnouncements = annSnap.size()
            commitDeletesInChunks(annSnap.documents.map { it.reference })

            currentPath = "notifications"
            val notifSnap = db.collection("notifications")
                .whereEqualTo("createdByUid", targetUser.id)
                .get()
                .await()
            val deletedNotifications = notifSnap.size()
            commitDeletesInChunks(notifSnap.documents.map { it.reference })

            currentPath = "password_reset_requests"
            val resetSnap = db.collection("password_reset_requests")
                .whereEqualTo("username", targetUser.username)
                .get()
                .await()
            commitDeletesInChunks(resetSnap.documents.map { it.reference })

            // 5. Finally delete user profile, username mapping, and write immutable audit log
            currentPath = "users/${targetUser.id}"
            val finalBatch = db.batch()
            finalBatch.delete(db.collection("users").document(targetUser.id))
            finalBatch.delete(db.collection("usernames").document(targetUser.username))
            finalBatch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "DELETE_USER",
                    "targetSummary" to "Hapus akun @${targetUser.username} (${targetUser.parsedRole.labelId}) + presensi=$deletedAttendances, kas=$deletedTransactions, vote=$deletedVotes, info=${deletedAnnouncements + deletedNotifications}".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            finalBatch.commit().await()

            Result.success(
                "Akun @${targetUser.username} dan seluruh data terkait berhasil dihapus."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun resolvePasswordResetRequest(
        request: PasswordResetRequest,
        actor: UserProfile
    ): Result<Unit> {
        val path = "password_reset_requests/${request.id}"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak menindaklanjuti permintaan reset password."
            }
            require(request.id.isNotBlank()) { "ID permintaan tidak valid." }

            val batch = db.batch()
            batch.update(
                db.collection("password_reset_requests").document(request.id),
                mapOf(
                    "status" to ResetRequestStatus.RESOLVED.name,
                    "resolvedByUid" to adminUid,
                    "resolvedByName" to actor.fullName,
                    "resolvedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "RESOLVE_RESET",
                    "targetSummary" to "Selesaikan permintaan reset password @${request.username} (${request.requesterName})".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePasswordResetRequest(
        request: PasswordResetRequest,
        actor: UserProfile
    ): Result<Unit> {
        val path = "password_reset_requests/${request.id}"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak menghapus permintaan reset password."
            }
            require(request.id.isNotBlank()) { "ID permintaan tidak valid." }

            db.collection("password_reset_requests").document(request.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAuditLog(
        log: AuditLog,
        actor: UserProfile
    ): Result<Unit> {
        val path = "audit_logs/${log.id}"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak menghapus audit log."
            }
            require(log.id.isNotBlank()) { "ID catatan audit tidak valid." }

            db.collection("audit_logs").document(log.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAuditLogsBatch(
        logs: List<AuditLog>,
        actor: UserProfile
    ): Result<Int> {
        val path = "audit_logs"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak membersihkan audit log."
            }
            if (logs.isEmpty()) return Result.success(0)

            val refs = logs.mapNotNull { item ->
                item.id.takeIf { it.isNotBlank() }?.let { id ->
                    db.collection("audit_logs").document(id)
                }
            }
            commitDeletesInChunks(refs)
            Result.success(refs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resetOrganizationDatabaseKeepingSuperAdmin(
        actor: UserProfile,
        onProgress: (String) -> Unit = {}
    ): Result<DatabaseCleanupResult> {
        var currentPath = "users"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak membersihkan seluruh database."
            }

            // 1. Read users first to strictly isolate Super Admin accounts and their usernames
            onProgress("Memetakan akun Super Admin yang dipertahankan...")
            currentPath = "users"
            val usersSnap = db.collection("users").get().await()
            val superAdminDocs = usersSnap.documents.filter { doc ->
                doc.getString("role") == UserRole.SUPER_ADMIN.name || doc.id == adminUid
            }
            val protectedUsernames = superAdminDocs
                .mapNotNull { doc ->
                    doc.getString("username")
                        ?.trim()
                        ?.lowercase(Locale.ROOT)
                        ?.takeIf { it.isNotEmpty() }
                }
                .toSet()

            val nonSuperAdminDocs = usersSnap.documents.filter { doc ->
                doc.getString("role") != UserRole.SUPER_ADMIN.name && doc.id != adminUid
            }
            val usernamesToDelete = nonSuperAdminDocs
                .mapNotNull { doc ->
                    doc.getString("username")
                        ?.trim()
                        ?.lowercase(Locale.ROOT)
                        ?.takeIf { uname ->
                            AuthRepository.isValidUsername(uname) && uname !in protectedUsernames
                        }
                }
                .distinct()

            // 2. Delete agenda attendances subcollections BEFORE deleting parent agendas
            onProgress("Menghapus agenda rapat dan daftar presensi...")
            currentPath = "agendas"
            val agendasSnap = db.collection("agendas").get().await()
            var deletedAttendancesCount = 0
            for (agendaDoc in agendasSnap.documents) {
                val attSnap = agendaDoc.reference.collection("attendances").get().await()
                if (!attSnap.isEmpty) {
                    commitDeletesInChunks(attSnap.documents.map { it.reference })
                    deletedAttendancesCount += attSnap.size()
                }
            }
            commitDeletesInChunks(agendasSnap.documents.map { it.reference })
            val deletedAgendasCount = agendasSnap.size()

            // 3. Delete poll votes subcollections BEFORE deleting parent polls
            onProgress("Menghapus polling dan seluruh suara pemilih...")
            currentPath = "polls"
            val pollsSnap = db.collection("polls").get().await()
            var deletedVotesCount = 0
            for (pollDoc in pollsSnap.documents) {
                val votesSnap = pollDoc.reference.collection("votes").get().await()
                if (!votesSnap.isEmpty) {
                    commitDeletesInChunks(votesSnap.documents.map { it.reference })
                    deletedVotesCount += votesSnap.size()
                }
            }
            commitDeletesInChunks(pollsSnap.documents.map { it.reference })
            val deletedPollsCount = pollsSnap.size()

            // 4. Delete all finance transactions and reset finance_summary/overview to zero
            onProgress("Menghapus transaksi kas dan mereset saldo ke Rp 0...")
            currentPath = "transactions"
            val txSnap = db.collection("transactions").get().await()
            commitDeletesInChunks(txSnap.documents.map { it.reference })
            val deletedTransactionsCount = txSnap.size()

            currentPath = "finance_summary/overview"
            val safeActorName = actor.fullName.trim().take(80).let { name ->
                if (name.length >= 2) name else "Super Admin"
            }
            db.collection("finance_summary").document("overview").set(
                mapOf(
                    "totalIncome" to 0L,
                    "totalExpense" to 0L,
                    "balance" to 0L,
                    "transactionCount" to 0L,
                    "updatedByUid" to adminUid,
                    "updatedByName" to safeActorName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 5. Delete announcements, notifications, and password reset requests
            onProgress("Menghapus pengumuman, notifikasi, dan permintaan reset...")
            currentPath = "announcements"
            val annSnap = db.collection("announcements").get().await()
            commitDeletesInChunks(annSnap.documents.map { it.reference })
            val deletedAnnouncementsCount = annSnap.size()

            currentPath = "notifications"
            val notifSnap = db.collection("notifications").get().await()
            commitDeletesInChunks(notifSnap.documents.map { it.reference })
            val deletedNotificationsCount = notifSnap.size()

            currentPath = "password_reset_requests"
            val resetSnap = db.collection("password_reset_requests").get().await()
            commitDeletesInChunks(resetSnap.documents.map { it.reference })
            val deletedResetRequestsCount = resetSnap.size()

            // 6. Delete non-Super Admin username mappings and user profiles
            onProgress("Menghapus akun anggota (menyisakan Super Admin)...")
            currentPath = "usernames"
            val usernameRefs = usernamesToDelete.map { uname ->
                db.collection("usernames").document(uname)
            }
            commitDeletesInChunks(usernameRefs)

            currentPath = "users"
            commitDeletesInChunks(nonSuperAdminDocs.map { it.reference })

            // 7. Delete all audit_logs LAST and do not write a new audit log entry
            onProgress("Menghapus seluruh riwayat audit log...")
            currentPath = "audit_logs"
            val auditSnap = db.collection("audit_logs").get().await()
            commitDeletesInChunks(auditSnap.documents.map { it.reference })
            val deletedAuditLogsCount = auditSnap.size()

            Result.success(
                DatabaseCleanupResult(
                    deletedUsersCount = nonSuperAdminDocs.size,
                    deletedUsernamesCount = usernameRefs.size,
                    deletedAgendasCount = deletedAgendasCount,
                    deletedAttendancesCount = deletedAttendancesCount,
                    deletedPollsCount = deletedPollsCount,
                    deletedVotesCount = deletedVotesCount,
                    deletedTransactionsCount = deletedTransactionsCount,
                    deletedAnnouncementsCount = deletedAnnouncementsCount,
                    deletedNotificationsCount = deletedNotificationsCount,
                    deletedResetRequestsCount = deletedResetRequestsCount,
                    deletedAuditLogsCount = deletedAuditLogsCount,
                    preservedSuperAdminsCount = superAdminDocs.size.coerceAtLeast(1)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    private suspend fun commitDeletesInChunks(refs: List<DocumentReference>) {
        if (refs.isEmpty()) return
        refs.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { ref -> batch.delete(ref) }
            batch.commit().await()
        }
    }
}
