package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

class AuthRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        context.applicationContext,
        FirestoreClientProvider.getDatabase(context.applicationContext)
    )

    private val _bootstrapInProgress = MutableStateFlow(false)
    val bootstrapInProgress: StateFlow<Boolean> = _bootstrapInProgress.asStateFlow()

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    fun currentUid(): String? = auth.currentUser?.uid

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots(MetadataChanges.INCLUDE)
            // Wait for server confirmation on pending writes AND ignore cache-only misses
            // so switching devices or newly created accounts stay in Loading until the server responds.
            .filter { snapshot ->
                !snapshot.metadata.hasPendingWrites() &&
                    (snapshot.exists() || !snapshot.metadata.isFromCache)
            }
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun isSystemBootstrapped(): Result<Boolean> {
        val path = "system_meta/bootstrap"
        return try {
            val snap = try {
                db.collection("system_meta").document("bootstrap").get(Source.SERVER).await()
            } catch (_: Exception) {
                db.collection("system_meta").document("bootstrap").get().await()
            }
            Result.success(snap.exists() && (snap.getBoolean("initialized") == true))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun signInWithUsername(rawUsername: String, password: String): Result<Unit> {
        val username = normalizeUsername(rawUsername)
        if (!isValidUsername(username)) {
            return Result.failure(
                IllegalArgumentException("Username minimal 3 karakter (huruf kecil, angka, titik, atau garis bawah).")
            )
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password minimal 6 karakter."))
        }
        return try {
            val syntheticEmail = usernameToEmail(username)
            auth.signInWithEmailAndPassword(syntheticEmail, password).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AuthRepo", "Sign-in rejected: ${e.message}")
            Result.failure(IllegalStateException(translateAuthError(e), e))
        }
    }

    suspend fun bootstrapFirstSuperAdmin(
        rawUsername: String,
        fullName: String,
        password: String
    ): Result<Unit> {
        val username = normalizeUsername(rawUsername)
        val cleanName = fullName.trim()
        if (!isValidUsername(username)) {
            return Result.failure(
                IllegalArgumentException("Username minimal 3 karakter (huruf, angka, '.', '_', '-').")
            )
        }
        if (cleanName.length !in 2..80) {
            return Result.failure(IllegalArgumentException("Nama lengkap harus 2 sampai 80 karakter."))
        }
        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("Password minimal 6 karakter."))
        }

        _bootstrapInProgress.value = true
        return try {
            val already = try {
                db.collection("system_meta").document("bootstrap").get(Source.SERVER).await()
            } catch (_: Exception) {
                db.collection("system_meta").document("bootstrap").get().await()
            }
            if (already.exists()) {
                return Result.failure(IllegalStateException("Super Admin organisasi sudah pernah diinisialisasi."))
            }

            val syntheticEmail = usernameToEmail(username)
            val uid = try {
                val created = auth.createUserWithEmailAndPassword(syntheticEmail, password).await()
                created.user?.uid
                    ?: return Result.failure(IllegalStateException("Gagal membuat kredensial Super Admin."))
            } catch (e: FirebaseAuthException) {
                if (e.errorCode == "ERROR_EMAIL_ALREADY_IN_USE") {
                    // Recover cleanly if a previous bootstrap created the Auth user before Firestore commit completed
                    val signedIn = auth.signInWithEmailAndPassword(syntheticEmail, password).await()
                    signedIn.user?.uid
                        ?: return Result.failure(IllegalStateException("Gagal memverifikasi akun Super Admin."))
                } else {
                    throw e
                }
            }

            commitBootstrapDocs(uid = uid, username = username, fullName = cleanName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("AuthRepo", "Bootstrap failed: ${e.message}")
            Result.failure(IllegalStateException(translateAuthError(e), e))
        } finally {
            _bootstrapInProgress.value = false
        }
    }

    suspend fun completeBootstrapForCurrentUser(
        rawUsername: String,
        fullName: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sesi login tidak ditemukan."))
        val derivedFromEmail = auth.currentUser?.email
            ?.substringBefore("@")
            ?.let { normalizeUsername(it) }
            .orEmpty()
        val username = normalizeUsername(rawUsername).ifBlank { derivedFromEmail }
        val cleanName = fullName.trim()

        if (!isValidUsername(username)) {
            return Result.failure(IllegalArgumentException("Username tidak valid."))
        }
        if (cleanName.length !in 2..80) {
            return Result.failure(IllegalArgumentException("Nama lengkap harus 2 sampai 80 karakter."))
        }

        _bootstrapInProgress.value = true
        return try {
            val already = db.collection("system_meta").document("bootstrap").get(Source.SERVER).await()
            if (already.exists()) {
                return Result.failure(IllegalStateException("Super Admin organisasi sudah pernah diinisialisasi."))
            }
            commitBootstrapDocs(uid = uid, username = username, fullName = cleanName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "system_meta/bootstrap")
            Result.failure(IllegalStateException(translateAuthError(e), e))
        } finally {
            _bootstrapInProgress.value = false
        }
    }

    private suspend fun commitBootstrapDocs(uid: String, username: String, fullName: String) {
        val batch = db.batch()
        val userRef = db.collection("users").document(uid)
        val usernameRef = db.collection("usernames").document(username)
        val bootstrapRef = db.collection("system_meta").document("bootstrap")

        batch.set(
            userRef,
            mapOf(
                "username" to username,
                "fullName" to fullName,
                "role" to UserRole.SUPER_ADMIN.name,
                "mustChangePassword" to false,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            usernameRef,
            mapOf(
                "uid" to uid,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            bootstrapRef,
            mapOf(
                "initialized" to true,
                "superAdminUid" to uid,
                "initializedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun changeOwnPassword(newPassword: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sesi login tidak ditemukan."))
        return try {
            require(newPassword.length >= 6) { "Password baru minimal 6 karakter." }
            val user = auth.currentUser!!
            user.updatePassword(newPassword).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "mustChangePassword" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(IllegalStateException(translateAuthError(e), e))
        }
    }

    suspend fun updateOwnName(newFullName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sesi login tidak ditemukan."))
        return try {
            val clean = newFullName.trim()
            require(clean.length in 2..80) { "Nama lengkap harus 2–80 karakter." }
            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun createMemberAccount(
        rawUsername: String,
        fullName: String,
        role: UserRole,
        temporaryPassword: String,
        actor: UserProfile
    ): Result<Unit> {
        return try {
            val adminUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Super Admin harus login."))
            require(actor.parsedRole == UserRole.SUPER_ADMIN) {
                "Hanya Super Admin yang berhak membuat akun baru."
            }
            val username = normalizeUsername(rawUsername)
            val cleanName = fullName.trim()
            require(isValidUsername(username)) {
                "Username minimal 3 karakter (huruf kecil, angka, titik, garis bawah)."
            }
            require(cleanName.length in 2..80) { "Nama lengkap harus 2–80 karakter." }
            require(temporaryPassword.length >= 6) { "Password sementara minimal 6 karakter." }

            val existingName = db.collection("usernames").document(username).get().await()
            if (existingName.exists()) {
                return Result.failure(IllegalStateException("Username '$username' sudah terdaftar."))
            }

            // Use a secondary FirebaseApp so the Super Admin stays signed in on primary Auth
            val secondaryApp = getOrCreateProvisionerApp()
            val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
            val newUid = try {
                val created = secondaryAuth
                    .createUserWithEmailAndPassword(usernameToEmail(username), temporaryPassword)
                    .await()
                created.user?.uid ?: throw IllegalStateException("UID akun baru tidak tersedia.")
            } finally {
                secondaryAuth.signOut()
            }

            val batch = db.batch()
            batch.set(
                db.collection("users").document(newUid),
                mapOf(
                    "username" to username,
                    "fullName" to cleanName,
                    "role" to role.name,
                    "mustChangePassword" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("usernames").document(username),
                mapOf(
                    "uid" to newUid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("audit_logs").document()
            batch.set(
                logRef,
                mapOf(
                    "actorUid" to adminUid,
                    "actorName" to actor.fullName,
                    "actorRole" to actor.role,
                    "action" to "CREATE_USER",
                    "targetSummary" to "Buat akun @$username ($cleanName) sebagai ${role.labelId}",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users")
            Result.failure(IllegalStateException(translateAuthError(e), e))
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            auth.signOut()
        }
    }

    private fun getOrCreateProvisionerApp(): FirebaseApp {
        val name = "bamper_admin_provisioner"
        return FirebaseApp.getApps(appContext).firstOrNull { it.name == name }
            ?: FirebaseApp.initializeApp(appContext, FirebaseApp.getInstance().options, name)
    }

    companion object {
        private val USERNAME_REGEX = Regex("^[a-z0-9._\\-]{3,32}$")

        fun normalizeUsername(raw: String): String = raw.trim().lowercase(Locale.ROOT)

        fun isValidUsername(username: String): Boolean = USERNAME_REGEX.matches(username)

        fun usernameToEmail(username: String): String = "$username@bamper08.internal"

        fun translateAuthError(e: Throwable): String {
            if (e is IllegalArgumentException) return e.message ?: "Input tidak valid."
            val code = (e as? FirebaseAuthException)?.errorCode.orEmpty()
            val msg = e.message.orEmpty()
            return when {
                code == "ERROR_OPERATION_NOT_ALLOWED" ||
                    msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                    msg.contains("operation is not allowed", ignoreCase = true) ->
                    "Provider Email/Password belum aktif di Firebase Console. Aktifkan di Authentication → Sign-in method → Email/Password."
                code == "ERROR_INVALID_CREDENTIAL" ||
                    code == "ERROR_WRONG_PASSWORD" ||
                    code == "ERROR_USER_NOT_FOUND" ->
                    "Username atau password tidak sesuai."
                code == "ERROR_EMAIL_ALREADY_IN_USE" ->
                    "Username tersebut sudah terdaftar di sistem autentikasi (gunakan username lain atau bersihkan di Firebase Auth)."
                code == "ERROR_WEAK_PASSWORD" ->
                    "Password terlalu lemah. Gunakan minimal 6 karakter."
                code == "ERROR_REQUIRES_RECENT_LOGIN" ->
                    "Demi keamanan, silakan keluar dan login ulang sebelum mengganti password."
                msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                    "Izin database ditolak oleh aturan keamanan Firestore."
                msg.contains("network", ignoreCase = true) ->
                    "Gagal terhubung ke jaringan. Periksa koneksi internet Anda."
                else -> e.localizedMessage ?: "Terjadi kesalahan autentikasi."
            }
        }
    }
}
