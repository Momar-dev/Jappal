package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.NotificationPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.jappaleDataStore by preferencesDataStore(name = "jappale_prefs")

data class StoredSession(
    val profileId: String,
    val associationId: String,
    val token: String,
    val expiresAt: Long,
    val rememberMe: Boolean
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val CURRENCY = stringPreferencesKey("currency")
        val PROFILE_ID = stringPreferencesKey("session_profile_id")
        val ASSOCIATION_ID = stringPreferencesKey("session_association_id")
        val SESSION_TOKEN = stringPreferencesKey("session_token")
        val SESSION_EXPIRES_AT = longPreferencesKey("session_expires_at")
        val REMEMBER_ME = booleanPreferencesKey("session_remember_me")
        val NOTIF_NEW_CONTRIB = booleanPreferencesKey("notif_new_contrib")
        val NOTIF_DEADLINE = booleanPreferencesKey("notif_deadline")
        val NOTIF_PAYMENT_REC = booleanPreferencesKey("notif_payment_rec")
        val NOTIF_PAYMENT_CONF = booleanPreferencesKey("notif_payment_conf")
        val NOTIF_OVERDUE = booleanPreferencesKey("notif_overdue")
        val NOTIF_ANNOUNCEMENTS = booleanPreferencesKey("notif_announcements")
    }

    val onboardingDone: Flow<Boolean> = context.jappaleDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val language: Flow<AppLanguage> = context.jappaleDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE] ?: AppLanguage.FR.code)
    }

    val currency: Flow<String> = context.jappaleDataStore.data.map { prefs ->
        prefs[Keys.CURRENCY] ?: "FCFA"
    }

    val storedSession: Flow<StoredSession?> = context.jappaleDataStore.data.map { prefs ->
        val profileId = prefs[Keys.PROFILE_ID]
        val associationId = prefs[Keys.ASSOCIATION_ID]
        val token = prefs[Keys.SESSION_TOKEN]
        val expiresAt = prefs[Keys.SESSION_EXPIRES_AT] ?: 0L
        val rememberMe = prefs[Keys.REMEMBER_ME] ?: false
        if (profileId.isNullOrBlank() || associationId.isNullOrBlank() || token.isNullOrBlank()) {
            null
        } else {
            StoredSession(profileId, associationId, token, expiresAt, rememberMe)
        }
    }

    val notificationPreferences: Flow<NotificationPreferences> = context.jappaleDataStore.data.map { prefs ->
        NotificationPreferences(
            newContribution = prefs[Keys.NOTIF_NEW_CONTRIB] ?: true,
            deadlineSoon = prefs[Keys.NOTIF_DEADLINE] ?: true,
            paymentRecorded = prefs[Keys.NOTIF_PAYMENT_REC] ?: true,
            paymentConfirmed = prefs[Keys.NOTIF_PAYMENT_CONF] ?: true,
            overdueReminder = prefs[Keys.NOTIF_OVERDUE] ?: true,
            announcements = prefs[Keys.NOTIF_ANNOUNCEMENTS] ?: true
        )
    }

    suspend fun setOnboardingDone() {
        context.jappaleDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.jappaleDataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setCurrency(currency: String) {
        context.jappaleDataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun saveSession(session: StoredSession) {
        context.jappaleDataStore.edit { prefs ->
            prefs[Keys.PROFILE_ID] = session.profileId
            prefs[Keys.ASSOCIATION_ID] = session.associationId
            prefs[Keys.SESSION_TOKEN] = session.token
            prefs[Keys.SESSION_EXPIRES_AT] = session.expiresAt
            prefs[Keys.REMEMBER_ME] = session.rememberMe
        }
    }

    suspend fun clearSession() {
        context.jappaleDataStore.edit { prefs ->
            prefs.remove(Keys.PROFILE_ID)
            prefs.remove(Keys.ASSOCIATION_ID)
            prefs.remove(Keys.SESSION_TOKEN)
            prefs.remove(Keys.SESSION_EXPIRES_AT)
            prefs.remove(Keys.REMEMBER_ME)
        }
    }

    suspend fun updateNotificationPreferences(values: NotificationPreferences) {
        context.jappaleDataStore.edit { prefs ->
            prefs[Keys.NOTIF_NEW_CONTRIB] = values.newContribution
            prefs[Keys.NOTIF_DEADLINE] = values.deadlineSoon
            prefs[Keys.NOTIF_PAYMENT_REC] = values.paymentRecorded
            prefs[Keys.NOTIF_PAYMENT_CONF] = values.paymentConfirmed
            prefs[Keys.NOTIF_OVERDUE] = values.overdueReminder
            prefs[Keys.NOTIF_ANNOUNCEMENTS] = values.announcements
        }
    }
}
