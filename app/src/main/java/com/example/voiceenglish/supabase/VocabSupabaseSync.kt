package com.example.voiceenglish.supabase

import android.util.Log
import com.example.voiceenglish.data.VocabWord
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from

private const val TAG = "VocabSupabaseSync"

suspend fun syncVocabularyToSupabase(client: SupabaseClient, entities: List<VocabWord>) {
    if (entities.isEmpty()) return
    try {
        val rows = entities.map { it.toDto() }
        client.from(SupabaseGameSchema.TABLE_VOCAB_WORDS).upsert(rows)
    } catch (e: Exception) {
        Log.e(
            TAG,
            "Supabase vocab_words upsert failed. Ensure table exists, Data API exposes it, and RLS allows the operation.",
            e,
        )
    }
}
