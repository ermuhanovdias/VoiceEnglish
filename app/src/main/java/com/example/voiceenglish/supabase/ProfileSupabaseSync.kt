package com.example.voiceenglish.supabase

import android.util.Log
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val TAG = "ProfileSupabaseSync"

/**
 * Row shape for PostgREST table `profiles` (must match your Supabase SQL schema).
 *
 * Run in Supabase SQL editor (adjust RLS for production; below is a common pattern):
 *
 * create table if not exists public.profiles (
 *   id uuid primary key references auth.users (id) on delete cascade,
 *   email text,
 *   display_name text not null,
 *   updated_at timestamptz not null default now()
 * );
 * alter table public.profiles enable row level security;
 * create policy "Users manage own profile"
 *   on public.profiles for all
 *   using (auth.uid() = id)
 *   with check (auth.uid() = id);
 */
@Serializable
data class ProfileDto(
    val id: String,
    val email: String? = null,
    @SerialName("display_name") val displayName: String,
)

suspend fun upsertUserProfileToSupabase(
    client: SupabaseClient,
    userId: String,
    email: String?,
    displayName: String,
) {
    val trimmed = displayName.trim()
    if (userId.isBlank() || trimmed.isBlank()) return
    try {
        client.from("profiles").upsert(
            ProfileDto(
                id = userId,
                email = email?.trim()?.lowercase()?.takeIf { it.isNotBlank() },
                displayName = trimmed,
            ),
        )
    } catch (e: Exception) {
        Log.e(
            TAG,
            "Supabase profiles upsert failed. Ensure table exists, Data API exposes it, and RLS allows the operation.",
            e,
        )
    }
}
