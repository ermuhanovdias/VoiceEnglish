package com.example.voiceenglish.supabase

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val guestProgressUserIdKey = stringPreferencesKey("guest_progress_user_id")

/**
 * Resolves a stable [String] key for per-user rows in Supabase.
 * Authenticated Supabase users use [SupabaseClient.auth] id; anonymous installs use a persisted UUID.
 */
class ProgressUserIdStore(private val dataStore: DataStore<Preferences>) {

    suspend fun resolveUserId(client: SupabaseClient): String {
        val authId = client.auth.currentUserOrNull()?.id?.toString()?.trim().orEmpty()
        if (authId.isNotBlank()) return authId
        return resolveGuestIdOnly()
    }

    /** Stable anonymous id when Supabase Auth has no signed-in user. */
    suspend fun resolveGuestIdOnly(): String {
        val existing = dataStore.data.map { it[guestProgressUserIdKey] }.first()
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        dataStore.edit { prefs ->
            prefs[guestProgressUserIdKey] = created
        }
        return created
    }
}
