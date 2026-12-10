package com.example.data

import com.example.model.Announcement
import com.example.model.NotificationCategory
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseAuth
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

class AnnouncementRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeAnnouncements(limitCount: Long = 40L): Flow<List<Announcement>> =
        db.collection("announcements")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<Announcement> { it.pinned }
                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "announcements")
                }
                throw error
            }

    suspend fun createAnnouncement(
        title: String,
        body: String,
        pinned: Boolean,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            require(actor.parsedRole.canCreateAnnouncements) {
                "Hanya Super Admin, Ketua, Sekretaris, Bendahara, atau Bendahara RT yang dapat membuat pengumuman."
            }
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            require(cleanTitle.length in 3..120) { "Judul pengumuman harus 3–120 karakter." }
            require(cleanBody.length in 5..1200) { "Isi pengumuman harus 5–1200 karakter." }

            val docRef = db.collection("announcements").document()
            val notifPreview = if (cleanBody.length > 140) {
                "${cleanBody.take(137)}..."
            } else {
                cleanBody
            }
            val notifTitle = if (pinned) {
                "Pengumuman Penting: $cleanTitle"
            } else {
                "Pengumuman: $cleanTitle"
            }

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "pinned" to pinned,
                    "authorUid" to uid,
                    "authorName" to actor.fullName,
                    "authorRole" to actor.role,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "title" to notifTitle,
                    "body" to "$notifPreview — ${actor.fullName} (${actor.parsedRole.labelId})",
                    "category" to NotificationCategory.ANNOUNCEMENT.name,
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
                    "action" to "CREATE_ANNOUNCEMENT",
                    "targetSummary" to "Buat pengumuman '$cleanTitle'${if (pinned) " [Penting]" else ""}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "announcements")
            Result.failure(e)
        }
    }

    suspend fun togglePinned(
        announcement: Announcement,
        pinned: Boolean,
        actor: UserProfile
    ): Result<Unit> {
        val path = "announcements/${announcement.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            val canModify = actor.parsedRole == UserRole.SUPER_ADMIN || announcement.authorUid == uid
            require(canModify) {
                "Hanya pembuat pengumuman atau Super Admin yang dapat mengubah sematan."
            }
            val batch = db.batch()
            batch.update(
                db.collection("announcements").document(announcement.id),
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "PIN_ANNOUNCEMENT",
                    "targetSummary" to "${if (pinned) "Sematkan" else "Lepas sematan"} pengumuman '${announcement.title}'",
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

    suspend fun deleteAnnouncement(
        announcement: Announcement,
        actor: UserProfile
    ): Result<Unit> {
        val path = "announcements/${announcement.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Harus login terlebih dahulu."))
            val canModify = actor.parsedRole == UserRole.SUPER_ADMIN || announcement.authorUid == uid
            require(canModify) {
                "Hanya pembuat pengumuman atau Super Admin yang dapat menghapus pengumuman."
            }
            val batch = db.batch()
            batch.delete(db.collection("announcements").document(announcement.id))
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to uid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "DELETE_ANNOUNCEMENT",
                    "targetSummary" to "Hapus pengumuman '${announcement.title}'",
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
}
