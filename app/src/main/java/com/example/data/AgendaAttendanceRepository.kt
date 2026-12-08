package com.example.data

import com.example.model.Agenda
import com.example.model.AttendanceMethod
import com.example.model.AttendanceRecord
import com.example.model.AttendanceStatus
import com.example.model.NotificationCategory
import com.example.model.RosterAttendanceItem
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Timestamp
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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AgendaAttendanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeAgendas(limitCount: Long = 50L): Flow<List<Agenda>> =
        db.collection("agendas")
            .orderBy("eventAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(Agenda::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "agendas")
                }
                throw error
            }

    fun observeMyAttendanceForAgenda(agendaId: String, uid: String): Flow<AttendanceRecord?> =
        db.collection("agendas").document(agendaId)
            .collection("attendances").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "agendas/$agendaId/attendances/$uid")
                }
                throw error
            }

    fun observeRosterWithAttendance(agendaId: String): Flow<List<RosterAttendanceItem>> {
        val usersFlow = db.collection("users")
            .orderBy("fullName", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.active && it.parsedRole != UserRole.SUPER_ADMIN }
            }

        val attendancesFlow = db.collection("agendas").document(agendaId)
            .collection("attendances")
            .snapshots()
            .map { snap ->
                snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .associateBy { it.uid }
            }

        return combine(usersFlow, attendancesFlow) { users, attendanceMap ->
            users.map { user ->
                RosterAttendanceItem(user = user, record = attendanceMap[user.id])
            }
        }.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser != null) {
                handleFirestoreError(fsError ?: error, OperationType.LIST, "agendas/$agendaId/attendances")
            }
            throw error
        }
    }

    suspend fun fetchRosterForExport(agendaId: String): Result<List<RosterAttendanceItem>> {
        return try {
            val users = db.collection("users")
                .orderBy("fullName", Query.Direction.ASCENDING)
                .get()
                .await()
                .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .filter { it.active && it.parsedRole != UserRole.SUPER_ADMIN }

            val attendanceMap = db.collection("agendas").document(agendaId)
                .collection("attendances")
                .get()
                .await()
                .toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .associateBy { it.uid }

            Result.success(users.map { RosterAttendanceItem(it, attendanceMap[it.id]) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "agendas/$agendaId/attendances")
            Result.failure(e)
        }
    }

    suspend fun createAgenda(
        title: String,
        description: String,
        locationName: String,
        eventAtMillis: Long,
        qrActive: Boolean,
        actor: UserProfile
    ): Result<Agenda> {
        val path = "agendas"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            require(actor.parsedRole.canManageAgendasAndQr) {
                "Hanya Sekretaris, Ketua, atau Super Admin yang dapat membuat agenda."
            }
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanLoc = locationName.trim()
            require(cleanTitle.length in 3..120) { "Judul agenda harus 3–120 karakter." }
            require(cleanDesc.length <= 1000) { "Deskripsi maksimal 1000 karakter." }
            require(cleanLoc.length in 2..150) { "Lokasi rapat harus 2–150 karakter." }

            val docRef = db.collection("agendas").document()
            val qrToken = generateQrToken()
            val eventTs = Timestamp(Date(eventAtMillis))
            val dateLabel = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale("id", "ID")).format(Date(eventAtMillis))

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "locationName" to cleanLoc,
                    "eventAt" to eventTs,
                    "qrToken" to qrToken,
                    "qrActive" to qrActive,
                    "attendanceCount" to 0L,
                    "createdByUid" to uid,
                    "createdByName" to actor.fullName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "title" to "Agenda Baru: $cleanTitle",
                    "body" to "Jadwal: $dateLabel di $cleanLoc. Dibuat oleh ${actor.fullName}.",
                    "category" to NotificationCategory.AGENDA.name,
                    "referenceId" to docRef.id,
                    "createdByUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "CREATE_AGENDA",
                    "targetSummary" to "Buat agenda '$cleanTitle' ($dateLabel)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                Agenda(
                    id = docRef.id,
                    title = cleanTitle,
                    description = cleanDesc,
                    locationName = cleanLoc,
                    eventAt = eventTs,
                    qrToken = qrToken,
                    qrActive = qrActive,
                    attendanceCount = 0L,
                    createdByUid = uid,
                    createdByName = actor.fullName
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleQrActive(agenda: Agenda, active: Boolean, actor: UserProfile): Result<Unit> {
        val path = "agendas/${agenda.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login."))
            require(actor.parsedRole.canManageAgendasAndQr) {
                "Tidak memiliki hak mengelola QR presensi."
            }
            val batch = db.batch()
            batch.update(
                db.collection("agendas").document(agenda.id),
                mapOf(
                    "qrActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "TOGGLE_QR",
                    "targetSummary" to "${if (active) "Aktifkan" else "Tutup"} sesi QR '${agenda.title}'",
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

    suspend fun regenerateQrToken(agenda: Agenda, actor: UserProfile): Result<String> {
        val path = "agendas/${agenda.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login."))
            require(actor.parsedRole.canManageAgendasAndQr) {
                "Tidak memiliki hak memperbarui token QR."
            }
            val newToken = generateQrToken()
            val batch = db.batch()
            batch.update(
                db.collection("agendas").document(agenda.id),
                mapOf(
                    "qrToken" to newToken,
                    "qrActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "REFRESH_QR",
                    "targetSummary" to "Perbarui token QR '${agenda.title}'",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(newToken)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun scanQrAttendance(rawQrPayload: String, actor: UserProfile): Result<String> {
        var path = "agendas"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login untuk melakukan presensi."))
            if (!actor.parsedRole.canScanQrForSelf) {
                return Result.failure(IllegalStateException("Akun Super Admin dikecualikan dari scan presensi pribadi."))
            }
            val parsed = parseQrPayload(rawQrPayload)
                ?: return Result.failure(IllegalArgumentException("Kode QR bukan QR presensi resmi BAMPER '08."))

            val (agendaId, token) = parsed
            path = "agendas/$agendaId/attendances/$uid"

            val agendaRef = db.collection("agendas").document(agendaId)
            val attendanceRef = agendaRef.collection("attendances").document(uid)

            val agendaTitle = db.runTransaction { transaction ->
                val agendaSnap = transaction.get(agendaRef)
                if (!agendaSnap.exists()) {
                    throw IllegalStateException("Agenda rapat tidak ditemukan.")
                }
                val isQrActive = agendaSnap.getBoolean("qrActive") == true
                val expectedToken = agendaSnap.getString("qrToken").orEmpty()
                val title = agendaSnap.getString("title") ?: "Rapat BAMPER 08"
                val currentCount = agendaSnap.getLong("attendanceCount") ?: 0L

                if (!isQrActive) {
                    throw IllegalStateException("Sesi presensi QR untuk '$title' sudah ditutup oleh pengurus.")
                }
                if (expectedToken != token) {
                    throw IllegalStateException("Kode QR sudah kedaluwarsa. Minta Sekretaris menampilkan QR terbaru.")
                }

                val existingSnap = transaction.get(attendanceRef)
                if (existingSnap.exists()) {
                    val existingStatus = AttendanceStatus.fromRaw(existingSnap.getString("status"))
                    throw IllegalStateException("Anda sudah tercatat ${existingStatus.labelId} pada rapat '$title'.")
                }

                transaction.set(
                    attendanceRef,
                    mapOf(
                        "uid" to uid,
                        "memberName" to actor.fullName,
                        "username" to actor.username,
                        "status" to AttendanceStatus.HADIR.name,
                        "method" to AttendanceMethod.QR_SCAN.name,
                        "note" to "",
                        "scannedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.update(
                    agendaRef,
                    mapOf(
                        "attendanceCount" to (currentCount + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                title
            }.await()

            Result.success("Presensi berhasil! Anda tercatat HADIR pada '$agendaTitle'.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is IllegalArgumentException && e !is IllegalStateException) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun updateManualAttendance(
        agenda: Agenda,
        targetMember: UserProfile,
        newStatus: AttendanceStatus,
        note: String,
        actor: UserProfile
    ): Result<Unit> {
        val path = "agendas/${agenda.id}/attendances/${targetMember.id}"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            require(actor.parsedRole.canEditManualAttendance) {
                "Hanya Sekretaris, Ketua, atau Super Admin yang dapat mengedit presensi manual."
            }
            require(targetMember.parsedRole != UserRole.SUPER_ADMIN) {
                "Super Admin dikecualikan dari daftar presensi anggota."
            }
            val cleanNote = note.trim().take(300)
            val agendaRef = db.collection("agendas").document(agenda.id)
            val attendanceRef = agendaRef.collection("attendances").document(targetMember.id)

            db.runTransaction { transaction ->
                val agendaSnap = transaction.get(agendaRef)
                if (!agendaSnap.exists()) throw IllegalStateException("Agenda tidak ditemukan.")
                val currentCount = agendaSnap.getLong("attendanceCount") ?: 0L
                val existingSnap = transaction.get(attendanceRef)

                val wasHadir = existingSnap.exists() &&
                    existingSnap.getString("status") == AttendanceStatus.HADIR.name
                val willBeHadir = newStatus == AttendanceStatus.HADIR
                val delta = when {
                    !wasHadir && willBeHadir -> 1L
                    wasHadir && !willBeHadir -> -1L
                    else -> 0L
                }
                val newCount = (currentCount + delta).coerceAtLeast(0L)

                if (!existingSnap.exists()) {
                    transaction.set(
                        attendanceRef,
                        mapOf(
                            "uid" to targetMember.id,
                            "memberName" to targetMember.fullName,
                            "username" to targetMember.username,
                            "status" to newStatus.name,
                            "method" to AttendanceMethod.MANUAL_ADMIN.name,
                            "note" to cleanNote,
                            "editedByUid" to adminUid,
                            "editedByName" to actor.fullName,
                            "scannedAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.update(
                        attendanceRef,
                        mapOf(
                            "status" to newStatus.name,
                            "method" to AttendanceMethod.MANUAL_ADMIN.name,
                            "note" to cleanNote,
                            "editedByUid" to adminUid,
                            "editedByName" to actor.fullName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (delta != 0L) {
                    transaction.update(
                        agendaRef,
                        mapOf(
                            "attendanceCount" to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    db.collection("audit_logs").document(),
                    mapOf(
                        "actorUid" to adminUid,
                        "actorName" to actor.fullName,
                        "actorRole" to actor.role,
                        "action" to "MANUAL_ATTENDANCE",
                        "targetSummary" to "Edit presensi ${targetMember.fullName} -> ${newStatus.labelId} (${agenda.title})",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAgenda(agenda: Agenda, actor: UserProfile): Result<Unit> {
        var path = "agendas/${agenda.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole.canDeleteAgendas) {
                "Hanya Super Admin yang dapat menghapus agenda rapat."
            }
            val agendaRef = db.collection("agendas").document(agenda.id)

            path = "agendas/${agenda.id}/attendances"
            val attSnap = agendaRef.collection("attendances").get().await()
            commitDeletesInChunks(attSnap.documents.map { it.reference })

            path = "notifications"
            val notifSnap = db.collection("notifications")
                .whereEqualTo("referenceId", agenda.id)
                .get()
                .await()
            val agendaNotifRefs = notifSnap.documents
                .filter { it.getString("category") == NotificationCategory.AGENDA.name }
                .map { it.reference }
            commitDeletesInChunks(agendaNotifRefs)

            path = "agendas/${agenda.id}"
            val batch = db.batch()
            batch.delete(agendaRef)
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "DELETE_AGENDA",
                    "targetSummary" to "Hapus agenda '${agenda.title}' (${attSnap.size()} catatan presensi)".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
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

    companion object {
        fun buildQrPayload(agendaId: String, token: String): String =
            "bamper08://attend/$agendaId/$token"

        fun parseQrPayload(raw: String): Pair<String, String>? {
            val trimmed = raw.trim()
            if (trimmed.startsWith("bamper08://attend/")) {
                val parts = trimmed.removePrefix("bamper08://attend/").split("/")
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    return parts[0] to parts[1]
                }
            }
            return null
        }

        private fun generateQrToken(): String =
            UUID.randomUUID().toString().replace("-", "").take(12).uppercase(Locale.US)
    }
}
