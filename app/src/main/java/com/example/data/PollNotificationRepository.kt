package com.example.data

import com.example.model.AppNotification
import com.example.model.NotificationCategory
import com.example.model.Poll
import com.example.model.PollOption
import com.example.model.PollVote
import com.example.model.UserProfile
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

class PollNotificationRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observePolls(limitCount: Long = 30L): Flow<List<Poll>> =
        db.collection("polls")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(Poll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "polls")
                }
                throw error
            }

    fun observePollVotes(pollId: String): Flow<List<PollVote>> =
        db.collection("polls").document(pollId)
            .collection("votes")
            .orderBy("votedAt", Query.Direction.DESCENDING)
            .limit(200)
            .snapshots()
            .map { snap ->
                snap.toObjects(PollVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "polls/$pollId/votes")
                }
                throw error
            }

    suspend fun createPoll(
        question: String,
        description: String,
        optionLabels: List<String>,
        allowComments: Boolean,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            require(actor.parsedRole.canManagePolls) {
                "Hanya Sekretaris, Ketua, atau Super Admin yang dapat membuat polling."
            }
            val cleanQ = question.trim()
            val cleanDesc = description.trim()
            val cleanOptions = optionLabels.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            require(cleanQ.length in 5..200) { "Pertanyaan polling harus 5–200 karakter." }
            require(cleanDesc.length <= 500) { "Deskripsi maksimal 500 karakter." }
            require(cleanOptions.size in 2..8) { "Sediakan 2 sampai 8 pilihan jawaban." }

            val optionMaps = cleanOptions.mapIndexed { index, label ->
                mapOf(
                    "id" to "opt_${index + 1}",
                    "label" to label,
                    "voteCount" to 0L
                )
            }

            val pollRef = db.collection("polls").document()
            val batch = db.batch()
            batch.set(
                pollRef,
                mapOf(
                    "question" to cleanQ,
                    "description" to cleanDesc,
                    "options" to optionMaps,
                    "totalVotes" to 0L,
                    "active" to true,
                    "allowComments" to allowComments,
                    "createdByUid" to uid,
                    "createdByName" to actor.fullName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "title" to "Polling Terbuka Baru",
                    "body" to "$cleanQ — Ayo berikan suara dan komentar Anda!",
                    "category" to NotificationCategory.POLL.name,
                    "referenceId" to pollRef.id,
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
                    "action" to "CREATE_POLL",
                    "targetSummary" to "Buat polling '$cleanQ'",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "polls")
            Result.failure(e)
        }
    }

    suspend fun togglePollActive(poll: Poll, active: Boolean, actor: UserProfile): Result<Unit> {
        val path = "polls/${poll.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login."))
            require(actor.parsedRole.canManagePolls) {
                "Tidak memiliki izin mengubah status polling."
            }
            val batch = db.batch()
            batch.update(
                db.collection("polls").document(poll.id),
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "TOGGLE_POLL",
                    "targetSummary" to "${if (active) "Buka kembali" else "Tutup"} polling '${poll.question}'",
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

    fun observeMyVote(pollId: String, uid: String): Flow<PollVote?> =
        db.collection("polls").document(pollId)
            .collection("votes").document(uid)
            .snapshots()
            .map { snap ->
                if (!snap.exists()) null
                else snap.toObject(PollVote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "polls/$pollId/votes/$uid")
                }
                emit(null)
            }

    suspend fun castOrUpdateVote(
        pollId: String,
        option: PollOption,
        commentText: String,
        actor: UserProfile
    ): Result<Boolean> {
        val path = "polls/$pollId/votes/${actor.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login untuk memilih."))
            val cleanComment = commentText.trim().take(400)
            val pollRef = db.collection("polls").document(pollId)
            val voteRef = pollRef.collection("votes").document(uid)

            val isEdit = db.runTransaction { transaction ->
                val pollSnap = transaction.get(pollRef)
                if (!pollSnap.exists()) throw IllegalStateException("Polling tidak ditemukan.")
                val isActive = pollSnap.getBoolean("active") == true
                if (!isActive) throw IllegalStateException("Polling ini sudah ditutup.")

                val existingVote = transaction.get(voteRef)
                val editing = existingVote.exists()
                val oldOptionId = if (editing) existingVote.getString("optionId") ?: "" else ""

                @Suppress("UNCHECKED_CAST")
                val rawOptions = pollSnap.get("options") as? List<Map<String, Any?>> ?: emptyList()
                var matchedNew = false
                val updatedOptions = rawOptions.map { item ->
                    val optId = item["id"] as? String ?: ""
                    val label = item["label"] as? String ?: ""
                    var count = (item["voteCount"] as? Number)?.toLong() ?: 0L
                    if (editing) {
                        if (optId == oldOptionId && optId != option.id) {
                            count = (count - 1L).coerceAtLeast(0L)
                        } else if (optId == option.id && optId != oldOptionId) {
                            count += 1L
                        }
                        if (optId == option.id) matchedNew = true
                    } else {
                        if (optId == option.id) {
                            matchedNew = true
                            count += 1L
                        }
                    }
                    mapOf("id" to optId, "label" to label, "voteCount" to count)
                }
                if (!matchedNew) throw IllegalArgumentException("Opsi pilihan tidak valid.")

                val currentTotal = pollSnap.getLong("totalVotes") ?: 0L
                val totalVotes = if (editing) currentTotal else currentTotal + 1L

                if (editing) {
                    transaction.update(
                        voteRef,
                        mapOf(
                            "voterName" to actor.fullName,
                            "voterRole" to actor.role,
                            "optionId" to option.id,
                            "optionLabel" to option.label,
                            "commentText" to cleanComment,
                            "votedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val pollUpdate = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (oldOptionId != option.id) {
                        pollUpdate["options"] = updatedOptions
                    }
                    transaction.update(pollRef, pollUpdate)
                } else {
                    transaction.set(
                        voteRef,
                        mapOf(
                            "uid" to uid,
                            "voterName" to actor.fullName,
                            "voterUsername" to actor.username,
                            "voterRole" to actor.role,
                            "optionId" to option.id,
                            "optionLabel" to option.label,
                            "commentText" to cleanComment,
                            "votedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        pollRef,
                        mapOf(
                            "options" to updatedOptions,
                            "totalVotes" to totalVotes,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                editing
            }.await()

            Result.success(isEdit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is IllegalArgumentException && e !is IllegalStateException) {
                handleFirestoreError(e, OperationType.WRITE, path)
            }
            Result.failure(e)
        }
    }

    suspend fun deletePollVote(
        poll: Poll,
        vote: PollVote,
        actor: UserProfile
    ): Result<Unit> {
        val path = "polls/${poll.id}/votes/${vote.uid}"
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole.canDeletePollVotes) {
                "Hanya Super Admin yang dapat menghapus jawaban pemilih."
            }
            val pollRef = db.collection("polls").document(poll.id)
            val voteRef = pollRef.collection("votes").document(vote.uid)
            val auditRef = db.collection("audit_logs").document()

            db.runTransaction { transaction ->
                val pollSnap = transaction.get(pollRef)
                if (!pollSnap.exists()) throw IllegalStateException("Polling tidak ditemukan.")
                val voteSnap = transaction.get(voteRef)
                if (!voteSnap.exists()) throw IllegalStateException("Jawaban pemilih tidak ditemukan.")

                val targetOptionId = voteSnap.getString("optionId") ?: vote.optionId

                @Suppress("UNCHECKED_CAST")
                val rawOptions = pollSnap.get("options") as? List<Map<String, Any?>> ?: emptyList()
                val updatedOptions = rawOptions.map { item ->
                    val optId = item["id"] as? String ?: ""
                    val label = item["label"] as? String ?: ""
                    val count = (item["voteCount"] as? Number)?.toLong() ?: 0L
                    val newCount = if (optId == targetOptionId) (count - 1L).coerceAtLeast(0L) else count
                    mapOf("id" to optId, "label" to label, "voteCount" to newCount)
                }
                val updatedTotal = ((pollSnap.getLong("totalVotes") ?: 0L) - 1L).coerceAtLeast(0L)

                transaction.delete(voteRef)
                transaction.update(
                    pollRef,
                    mapOf(
                        "options" to updatedOptions,
                        "totalVotes" to updatedTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    auditRef,
                    mapOf(
                        "actorUid" to adminUid,
                        "actorName" to actor.fullName,
                        "actorRole" to actor.role,
                        "action" to "DELETE_POLL_VOTE",
                        "targetSummary" to "Hapus jawaban @${vote.voterUsername} (${vote.optionLabel}) di polling '${poll.question}'".take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (e !is IllegalArgumentException && e !is IllegalStateException) {
                handleFirestoreError(e, OperationType.DELETE, path)
            }
            Result.failure(e)
        }
    }

    fun observeNotifications(limitCount: Long = 40L): Flow<List<AppNotification>> =
        db.collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "notifications")
                }
                throw error
            }

    suspend fun deletePoll(poll: Poll, actor: UserProfile): Result<Unit> {
        var path = "polls/${poll.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole.canDeletePolls) {
                "Hanya Super Admin yang dapat menghapus polling."
            }
            val pollRef = db.collection("polls").document(poll.id)

            path = "polls/${poll.id}/votes"
            val votesSnap = pollRef.collection("votes").get().await()
            commitDeletesInChunks(votesSnap.documents.map { it.reference })

            path = "notifications"
            val notifSnap = db.collection("notifications")
                .whereEqualTo("referenceId", poll.id)
                .get()
                .await()
            val pollNotifRefs = notifSnap.documents
                .filter { it.getString("category") == NotificationCategory.POLL.name }
                .map { it.reference }
            commitDeletesInChunks(pollNotifRefs)

            path = "polls/${poll.id}"
            val batch = db.batch()
            batch.delete(pollRef)
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "DELETE_POLL",
                    "targetSummary" to "Hapus polling '${poll.question}' (${votesSnap.size()} suara)".take(240),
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

    suspend fun deleteNotification(notification: AppNotification, actor: UserProfile): Result<Unit> {
        val path = "notifications/${notification.id}"
        return try {
            auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole.canDeleteNotificationsPermanently) {
                "Hanya Super Admin yang dapat menghapus notifikasi secara permanen."
            }
            db.collection("notifications").document(notification.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotificationsBatch(notifications: List<AppNotification>, actor: UserProfile): Result<Int> {
        val path = "notifications"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login sebagai Super Admin."))
            require(actor.parsedRole.canDeleteNotificationsPermanently) {
                "Hanya Super Admin yang dapat membersihkan seluruh notifikasi."
            }
            if (notifications.isEmpty()) return Result.success(0)

            val refs = notifications.mapNotNull { n ->
                n.id.takeIf { it.isNotBlank() }?.let { db.collection("notifications").document(it) }
            }
            commitDeletesInChunks(refs)

            db.collection("audit_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "CLEAR_NOTIFICATIONS",
                    "targetSummary" to "Bersihkan ${refs.size} notifikasi organisasi".take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(refs.size)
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
}
