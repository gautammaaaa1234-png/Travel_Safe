package com.example.travelsafe.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_prefs")

class UserPreferences(private val context: Context) {

    companion object {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_IMAGE_URL = stringPreferencesKey("profile_image_url")
        val USER_TOKEN = stringPreferencesKey("user_token")
    }

    val userName: Flow<String?> = context.dataStore.data.map { it[USER_NAME] }
    val profileImageUrl: Flow<String?> = context.dataStore.data.map { it[PROFILE_IMAGE_URL] }
    val isDarkMode: Flow<Boolean> = context.dataStore.data.map { it[IS_DARK_MODE] ?: false }
    val userToken: Flow<String?> = context.dataStore.data.map { it[USER_TOKEN] }

    suspend fun saveUserProfile(name: String, imageUrl: String?) {
        context.dataStore.edit { preferences ->
            preferences[USER_NAME] = name
            if (imageUrl != null) preferences[PROFILE_IMAGE_URL] = imageUrl
        }
    }

    suspend fun saveToken(token: String) {
        context.dataStore.edit { preferences ->
            preferences[USER_TOKEN] = token
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[IS_DARK_MODE] = enabled
        }
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
