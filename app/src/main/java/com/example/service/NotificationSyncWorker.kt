package com.example.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.FirestoreClientProvider
import com.example.data.PreferencesRepository
import com.example.model.AppNotification
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class NotificationSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) return Result.success()

        return try {
            val db = FirestoreClientProvider.getDatabase(applicationContext)
            val prefs = PreferencesRepository(applicationContext)
            val alreadyNotified = prefs.getNotifiedIds()

            val snap = db.collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(10)
                .get()
                .await()

            val items = snap.toObjects(
                AppNotification::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val fresh = items.filter { it.id.isNotBlank() && it.id !in alreadyNotified }
            fresh.take(3).forEach { notif ->
                NotificationHelper.showNotification(
                    context = applicationContext,
                    notificationId = notif.id.hashCode(),
                    title = notif.title,
                    body = notif.body,
                    category = notif.parsedCategory,
                    referenceId = notif.referenceId
                )
            }
            if (fresh.isNotEmpty()) {
                prefs.markIdsNotified(fresh.map { it.id }, System.currentTimeMillis())
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

class AgendaReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val agendaId = inputData.getString(KEY_AGENDA_ID).orEmpty()
        val title = inputData.getString(KEY_TITLE) ?: "Rapat BAMPER '08"
        val location = inputData.getString(KEY_LOCATION) ?: "Sekretariat"
        if (agendaId.isBlank()) return Result.success()

        NotificationHelper.showNotification(
            context = applicationContext,
            notificationId = ("rem_$agendaId").hashCode(),
            title = "Pengingat Rapat: $title",
            body = "Kegiatan akan segera dimulai di $location. Siapkan diri untuk scan QR presensi!",
            category = com.example.model.NotificationCategory.AGENDA,
            referenceId = agendaId
        )
        return Result.success()
    }

    companion object {
        const val KEY_AGENDA_ID = "agenda_id"
        const val KEY_TITLE = "agenda_title"
        const val KEY_LOCATION = "agenda_location"
    }
}
