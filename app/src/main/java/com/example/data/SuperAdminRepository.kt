package com.example.data

import com.example.model.AuditLog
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
                    "targetSummary" to "Update @${targetUser.username}: role=${newRole.labelId}, aktif=$active, wajibGantiPass=$requirePasswordChange",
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
}
