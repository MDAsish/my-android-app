package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "asis_omor_prefs")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val LOGGED_IN_USER_ID = longPreferencesKey("logged_in_user_id")
        val LANGUAGE = stringPreferencesKey("app_language")
        val POS_WHOLESALE = booleanPreferencesKey("pos_wholesale")
    }

    val loggedInUserId: Flow<Long?> = context.dataStore.data.map { prefs ->
        val id = prefs[Keys.LOGGED_IN_USER_ID] ?: -1L
        if (id > 0L) id else null
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val code = prefs[Keys.LANGUAGE] ?: AppLanguage.BENGALI.code
        AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.BENGALI
    }

    val posWholesaleMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.POS_WHOLESALE] ?: false
    }

    suspend fun setLoggedInUserId(userId: Long?) {
        context.dataStore.edit { prefs ->
            if (userId == null || userId <= 0L) {
                prefs.remove(Keys.LOGGED_IN_USER_ID)
            } else {
                prefs[Keys.LOGGED_IN_USER_ID] = userId
            }
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setPosWholesaleMode(isWholesale: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.POS_WHOLESALE] = isWholesale
        }
    }
}
