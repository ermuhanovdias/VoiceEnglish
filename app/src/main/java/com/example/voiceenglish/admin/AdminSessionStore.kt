package com.example.voiceenglish.admin

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AdminSessionStore(private val dataStore: DataStore<Preferences>) {

    val isLoggedIn: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_LOGGED_IN] == true
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN] = loggedIn
        }
    }

    companion object {
        private val KEY_LOGGED_IN = booleanPreferencesKey("admin_logged_in")
    }
}
