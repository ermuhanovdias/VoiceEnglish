package com.example.voiceenglish.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Single app-level preferences store for local auth (demo, no remote server).
 */
val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "voice_english_auth")
