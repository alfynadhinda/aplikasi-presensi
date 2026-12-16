package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bamperDataStore: DataStore<Preferences> by preferencesDataStore(name = "bamper08_prefs")

class PreferencesRepository(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val lastNotifiedMillisKey = longPreferencesKey("last_notified_millis")
    private val notifiedIdsKey = stringSetPreferencesKey("notified_ids")

    val themeModeFlow: Flow<ThemeMode> = context.bamperDataStore.data.map { prefs ->
        ThemeMode.fromRaw(prefs[themeKey])
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.bamperDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun getNotifiedIds(): Set<String> {
        return context.bamperDataStore.data.first()[notifiedIdsKey] ?: emptySet()
    }

    suspend fun markIdsNotified(ids: Collection<String>, nowMillis: Long) {
        if (ids.isEmpty()) return
        context.bamperDataStore.edit { prefs ->
            val current = prefs[notifiedIdsKey] ?: emptySet()
            val merged = (current + ids).toList().takeLast(200).toSet()
            prefs[notifiedIdsKey] = merged
            prefs[lastNotifiedMillisKey] = nowMillis
        }
    }

    private fun dismissedNotifKey(uid: String) = stringSetPreferencesKey("dismissed_notifs_$uid")

    fun dismissedNotificationIdsFlow(uid: String): Flow<Set<String>> =
        context.bamperDataStore.data.map { prefs ->
            prefs[dismissedNotifKey(uid)] ?: emptySet()
        }

    suspend fun dismissNotifications(uid: String, ids: Collection<String>) {
        if (uid.isBlank() || ids.isEmpty()) return
        context.bamperDataStore.edit { prefs ->
            val key = dismissedNotifKey(uid)
            val current = prefs[key] ?: emptySet()
            prefs[key] = (current + ids).toList().takeLast(300).toSet()
        }
    }

    private fun dismissedAppUpdateKey(uid: String) = stringPreferencesKey("dismissed_app_update_$uid")

    fun dismissedAppUpdateVersionFlow(uid: String): Flow<String?> =
        context.bamperDataStore.data.map { prefs ->
            if (uid.isBlank()) null else prefs[dismissedAppUpdateKey(uid)]
        }

    suspend fun dismissAppUpdateBanner(uid: String, versionKey: String) {
        if (uid.isBlank() || versionKey.isBlank()) return
        context.bamperDataStore.edit { prefs ->
            prefs[dismissedAppUpdateKey(uid)] = versionKey
        }
    }

    suspend fun clearDismissedAppUpdateBanner(uid: String) {
        if (uid.isBlank()) return
        context.bamperDataStore.edit { prefs ->
            prefs.remove(dismissedAppUpdateKey(uid))
        }
    }

    suspend fun clearNotificationState(uid: String) {
        context.bamperDataStore.edit { prefs ->
            prefs.remove(notifiedIdsKey)
            prefs.remove(lastNotifiedMillisKey)
            if (uid.isNotBlank()) {
                prefs.remove(dismissedNotifKey(uid))
                prefs.remove(dismissedAppUpdateKey(uid))
            }
        }
    }
}
