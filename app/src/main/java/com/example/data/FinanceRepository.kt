package com.example.data

import com.example.model.FinanceSummary
import com.example.model.FinanceTransaction
import com.example.model.NotificationCategory
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.util.ScheduleDateTimeHelper
import com.example.util.formatShortDate
import com.google.firebase.Timestamp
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    fun observeSummary(): Flow<FinanceSummary> =
        db.collection("finance_summary").document("overview")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) FinanceSummary()
                else snap.toObject(FinanceSummary::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: FinanceSummary()
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, "finance_summary/overview")
                }
                throw error
            }

    fun observeTransactions(
        typeFilter: TransactionType? = null,
        monthKey: String? = null,
        limitCount: Long = 25L
    ): Flow<List<FinanceTransaction>> {
        var query: Query = db.collection("transactions")
        if (typeFilter != null) {
            query = query.whereEqualTo("type", typeFilter.name)
        }
        if (!monthKey.isNullOrBlank()) {
            query = query.whereEqualTo("monthKey", monthKey)
        }
        query = query.orderBy("transactionDate", Query.Direction.DESCENDING).limit(limitCount)

        return query.snapshots()
            .map { snap ->
                snap.toObjects(FinanceTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser != null) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "transactions")
                }
                throw error
            }
    }

    suspend fun fetchTransactionsForExport(
        typeFilter: TransactionType? = null,
        monthKey: String? = null
    ): Result<List<FinanceTransaction>> {
        return try {
            var query: Query = db.collection("transactions")
            if (typeFilter != null) {
                query = query.whereEqualTo("type", typeFilter.name)
            }
            if (!monthKey.isNullOrBlank()) {
                query = query.whereEqualTo("monthKey", monthKey)
            }
            val snap = query.orderBy("transactionDate", Query.Direction.DESCENDING)
                .limit(500)
                .get()
                .await()
            val list = snap.toObjects(
                FinanceTransaction::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "transactions")
            Result.failure(e)
        }
    }

    suspend fun saveTransaction(
        existingTransaction: FinanceTransaction?,
        type: TransactionType,
        amount: Long,
        category: String,
        title: String,
        notes: String,
        transactionDateMillis: Long,
        actor: UserProfile
    ): Result<Unit> {
        val path = if (existingTransaction == null) "transactions" else "transactions/${existingTransaction.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Pengguna harus login terlebih dahulu."))
            if (existingTransaction == null) {
                require(actor.parsedRole.canRecordFinance) {
                    "Hanya Bendahara, Bendahara RT, atau Super Admin yang dapat mencatat transaksi kas."
                }
            } else {
                require(actor.parsedRole.canManageFinance) {
                    "Hanya Bendahara atau Super Admin yang dapat mengedit transaksi kas."
                }
            }
            val cleanTitle = title.trim()
            val cleanCategory = category.trim()
            val cleanNotes = notes.trim()
            require(cleanTitle.length in 2..120) { "Judul transaksi harus 2–120 karakter." }
            require(cleanCategory.length in 2..50) { "Kategori harus 2–50 karakter." }
            require(cleanNotes.length <= 500) { "Catatan maksimal 500 karakter." }
            require(amount in 1L..10_000_000_000L) { "Nominal transaksi tidak valid." }
            require(ScheduleDateTimeHelper.isOnOrBeforeToday(transactionDateMillis)) {
                "Tanggal transaksi kas hanya boleh hari ini atau tanggal sebelumnya."
            }

            val dateObj = Date(transactionDateMillis)
            val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(dateObj)
            val dateLabel = formatShortDate(transactionDateMillis)
            val txTimestamp = Timestamp(dateObj)

            val summaryRef = db.collection("finance_summary").document("overview")
            val txRef = if (existingTransaction == null) {
                db.collection("transactions").document()
            } else {
                db.collection("transactions").document(existingTransaction.id)
            }

            db.runTransaction { transaction ->
                val summarySnap = transaction.get(summaryRef)
                var totalIncome = summarySnap.getLong("totalIncome") ?: 0L
                var totalExpense = summarySnap.getLong("totalExpense") ?: 0L
                var count = summarySnap.getLong("transactionCount") ?: 0L

                if (existingTransaction != null) {
                    val oldSnap = transaction.get(txRef)
                    val oldType = TransactionType.fromRaw(oldSnap.getString("type"))
                    val oldAmount = oldSnap.getLong("amount") ?: 0L
                    if (oldType == TransactionType.INCOME) {
                        totalIncome = (totalIncome - oldAmount).coerceAtLeast(0L)
                    } else {
                        totalExpense = (totalExpense - oldAmount).coerceAtLeast(0L)
                    }
                } else {
                    count += 1L
                }

                if (type == TransactionType.INCOME) {
                    totalIncome += amount
                } else {
                    totalExpense += amount
                }
                val balance = totalIncome - totalExpense

                if (existingTransaction == null) {
                    transaction.set(
                        txRef,
                        mapOf(
                            "type" to type.name,
                            "amount" to amount,
                            "category" to cleanCategory,
                            "title" to cleanTitle,
                            "notes" to cleanNotes,
                            "transactionDate" to txTimestamp,
                            "monthKey" to monthKey,
                            "recordedByUid" to uid,
                            "recordedByName" to actor.fullName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    transaction.update(
                        txRef,
                        mapOf(
                            "type" to type.name,
                            "amount" to amount,
                            "category" to cleanCategory,
                            "title" to cleanTitle,
                            "notes" to cleanNotes,
                            "transactionDate" to txTimestamp,
                            "monthKey" to monthKey,
                            "recordedByUid" to uid,
                            "recordedByName" to actor.fullName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                transaction.set(
                    summaryRef,
                    mapOf(
                        "totalIncome" to totalIncome,
                        "totalExpense" to totalExpense,
                        "balance" to balance,
                        "transactionCount" to count,
                        "updatedByUid" to uid,
                        "updatedByName" to actor.fullName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val logRef = db.collection("audit_logs").document()
                transaction.set(
                    logRef,
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to actor.fullName,
                        "actorRole" to actor.role,
                        "action" to if (existingTransaction == null) "CREATE_TRANSACTION" else "UPDATE_TRANSACTION",
                        "targetSummary" to "${type.labelId}: $cleanTitle (Rp$amount) • $dateLabel".take(240),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (existingTransaction == null) {
                    val notifRef = db.collection("notifications").document()
                    transaction.set(
                        notifRef,
                        mapOf(
                            "title" to "Laporan Kas: ${type.labelId} Baru",
                            "body" to "$cleanTitle • Rp${String.format(Locale("id", "ID"), "%,d", amount)} ($cleanCategory, $dateLabel) dicatat oleh ${actor.fullName}.".take(500),
                            "category" to NotificationCategory.FINANCE.name,
                            "referenceId" to txRef.id,
                            "createdByUid" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(
        tx: FinanceTransaction,
        actor: UserProfile
    ): Result<Unit> {
        val path = "transactions/${tx.id}"
        return try {
            val uid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Pengguna harus login."))
            require(actor.parsedRole.canManageFinance) {
                "Hanya Bendahara atau Super Admin yang dapat menghapus transaksi kas."
            }
            val summaryRef = db.collection("finance_summary").document("overview")
            val txRef = db.collection("transactions").document(tx.id)

            db.runTransaction { transaction ->
                val summarySnap = transaction.get(summaryRef)
                val txSnap = transaction.get(txRef)
                if (!txSnap.exists()) return@runTransaction

                var totalIncome = summarySnap.getLong("totalIncome") ?: 0L
                var totalExpense = summarySnap.getLong("totalExpense") ?: 0L
                val count = ((summarySnap.getLong("transactionCount") ?: 1L) - 1L).coerceAtLeast(0L)

                val oldType = TransactionType.fromRaw(txSnap.getString("type"))
                val oldAmount = txSnap.getLong("amount") ?: 0L
                if (oldType == TransactionType.INCOME) {
                    totalIncome = (totalIncome - oldAmount).coerceAtLeast(0L)
                } else {
                    totalExpense = (totalExpense - oldAmount).coerceAtLeast(0L)
                }

                transaction.delete(txRef)
                transaction.set(
                    summaryRef,
                    mapOf(
                        "totalIncome" to totalIncome,
                        "totalExpense" to totalExpense,
                        "balance" to (totalIncome - totalExpense),
                        "transactionCount" to count,
                        "updatedByUid" to uid,
                        "updatedByName" to actor.fullName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                transaction.set(
                    db.collection("audit_logs").document(),
                    mapOf(
                        "actorUid" to uid,
                        "actorName" to actor.fullName,
                        "actorRole" to actor.role,
                        "action" to "DELETE_TRANSACTION",
                        "targetSummary" to "Hapus ${tx.title} (Rp${tx.amount})",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
