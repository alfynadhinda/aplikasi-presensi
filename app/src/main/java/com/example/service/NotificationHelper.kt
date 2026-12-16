package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import com.example.model.Agenda
import com.example.model.NotificationCategory
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_AGENDA = "bamper_agenda_channel"
    const val CHANNEL_ACTIVITY = "bamper_activity_channel"
    const val EXTRA_NOTIF_CATEGORY = "extra_notif_category"
    const val EXTRA_NOTIF_REF_ID = "extra_notif_ref_id"
    const val EXTRA_NOTIF_TITLE = "extra_notif_title"
    const val EXTRA_NOTIF_BODY = "extra_notif_body"
    const val EXTRA_NOTIF_TIMESTAMP = "extra_notif_timestamp"

    fun parseDeepLink(intent: Intent?): com.example.model.NotificationDeepLink? {
        if (intent == null) return null
        val categoryRaw = intent.getStringExtra(EXTRA_NOTIF_CATEGORY) ?: return null
        return com.example.model.NotificationDeepLink(
            category = NotificationCategory.fromRaw(categoryRaw),
            referenceId = intent.getStringExtra(EXTRA_NOTIF_REF_ID).orEmpty(),
            fallbackTitle = intent.getStringExtra(EXTRA_NOTIF_TITLE).orEmpty(),
            fallbackBody = intent.getStringExtra(EXTRA_NOTIF_BODY).orEmpty(),
            timestampMillis = intent.getLongExtra(EXTRA_NOTIF_TIMESTAMP, 0L)
        )
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val agendaChannel = NotificationChannel(
                CHANNEL_AGENDA,
                context.getString(R.string.notif_channel_agenda_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_agenda_desc)
            }
            val activityChannel = NotificationChannel(
                CHANNEL_ACTIVITY,
                context.getString(R.string.notif_channel_activity_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_activity_desc)
            }
            manager.createNotificationChannel(agendaChannel)
            manager.createNotificationChannel(activityChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        category: NotificationCategory,
        referenceId: String = ""
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val isHighPriority = category == NotificationCategory.AGENDA || category == NotificationCategory.ANNOUNCEMENT
        val channelId = if (isHighPriority) CHANNEL_AGENDA else CHANNEL_ACTIVITY
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIF_CATEGORY, category.name)
            putExtra(EXTRA_NOTIF_REF_ID, referenceId)
            putExtra(EXTRA_NOTIF_TITLE, title)
            putExtra(EXTRA_NOTIF_BODY, body)
            putExtra(EXTRA_NOTIF_TIMESTAMP, System.currentTimeMillis())
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (isHighPriority) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked at OS level
        }
    }

    fun cancelNotifications(context: Context, notificationIds: Collection<String>) {
        if (notificationIds.isEmpty()) return
        val manager = NotificationManagerCompat.from(context)
        notificationIds.forEach { rawId ->
            if (rawId.isNotBlank()) {
                runCatching { manager.cancel(rawId.hashCode()) }
            }
        }
    }

    fun scheduleAgendaReminder(context: Context, agenda: Agenda) {
        val eventAtMillis = agenda.eventAt?.toDate()?.time ?: return
        val now = System.currentTimeMillis()
        // Remind 60 minutes before event (or 2 minutes if event is less than 70 mins away)
        val triggerAt = eventAtMillis - TimeUnit.HOURS.toMillis(1)
        val delayMillis = when {
            triggerAt > now -> triggerAt - now
            eventAtMillis > now -> TimeUnit.MINUTES.toMillis(1)
            else -> return
        }

        val input = Data.Builder()
            .putString(AgendaReminderWorker.KEY_AGENDA_ID, agenda.id)
            .putString(AgendaReminderWorker.KEY_TITLE, agenda.title)
            .putString(AgendaReminderWorker.KEY_LOCATION, agenda.locationName)
            .build()

        val request = OneTimeWorkRequestBuilder<AgendaReminderWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(input)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "agenda_reminder_${agenda.id}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun schedulePeriodicBackgroundSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<NotificationSyncWorker>(
            15,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "bamper08_periodic_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}
