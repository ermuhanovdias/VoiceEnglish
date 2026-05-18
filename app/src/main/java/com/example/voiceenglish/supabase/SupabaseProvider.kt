package com.example.voiceenglish.supabase

import android.content.Intent
import com.example.voiceenglish.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

object SupabaseProvider {

    fun isConfigured(): Boolean =
        BuildConfig.SUPABASE_URL.isNotBlank() && BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    @Volatile
    private var client: SupabaseClient? = null

    private val lock = Any()

    fun clientOrNull(): SupabaseClient? {
        if (!isConfigured()) return null
        return client ?: synchronized(lock) {
            client ?: createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_ANON_KEY,
            ) {
                install(Auth)
                install(Postgrest)
            }.also { client = it }
        }
    }

    fun handleDeeplinks(intent: Intent) {
        clientOrNull()?.handleDeeplinks(intent)
    }
}
