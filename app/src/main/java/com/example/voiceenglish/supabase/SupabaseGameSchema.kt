package com.example.voiceenglish.supabase

/**
 * PostgREST table names and SQL to create them (run in Supabase SQL editor).
 * Tune RLS: authenticated users should match auth.uid()::text = user_id; demo below allows anon.
 */
object SupabaseGameSchema {

    const val TABLE_VOCAB_WORDS = "vocab_words"
    const val TABLE_VOCAB_MASTERY = "vocab_mastery"
    const val TABLE_PLAYER_PROGRESS = "player_progress"
    const val TABLE_VOICE_EXERCISE_PROGRESS = "voice_exercise_progress"
    const val TABLE_USER_ACHIEVEMENTS = "user_achievements"

    /**
     * create table if not exists public.vocab_words (
     *   id text primary key,
     *   english text not null,
     *   kazakh text not null,
     *   example_en text not null,
     *   difficulty int not null default 2
     * );
     * create table if not exists public.vocab_mastery (
     *   user_id text not null,
     *   word_id text not null references public.vocab_words (id) on delete cascade,
     *   unlocked boolean not null default false,
     *   correct_count int not null default 0,
     *   primary key (user_id, word_id)
     * );
     * create table if not exists public.player_progress (
     *   user_id text primary key,
     *   total_xp int not null default 0,
     *   picture_round_index int not null default 0,
     *   day_streak int not null default 0,
     *   last_active_date text
     * );
     * -- If tables were created without all columns, run in SQL Editor:
     * -- alter table public.vocab_words add column if not exists example_en text not null default '';
     * -- alter table public.vocab_words add column if not exists difficulty int not null default 2;
     * -- alter table public.player_progress add column if not exists day_streak int not null default 0;
     * -- alter table public.player_progress add column if not exists last_active_date text;
     * create table if not exists public.voice_exercise_progress (
     *   user_id text not null,
     *   exercise_id text not null,
     *   passed_phrase_mask int not null default 0,
     *   completed boolean not null default false,
     *   primary key (user_id, exercise_id)
     * );
     * create table if not exists public.user_achievements (
     *   user_id text not null,
     *   achievement_id text not null,
     *   unlocked_at timestamptz not null default now(),
     *   primary key (user_id, achievement_id)
     * );
     * alter table public.vocab_words enable row level security;
     * alter table public.vocab_mastery enable row level security;
     * alter table public.player_progress enable row level security;
     * alter table public.voice_exercise_progress enable row level security;
     * alter table public.user_achievements enable row level security;
     * -- Demo policies (replace with auth.uid() checks for production):
     * create policy "demo_vocab_words_all" on public.vocab_words for all using (true) with check (true);
     * create policy "demo_vocab_mastery_all" on public.vocab_mastery for all using (true) with check (true);
     * create policy "demo_player_progress_all" on public.player_progress for all using (true) with check (true);
     * create policy "demo_voice_exercise_progress_all" on public.voice_exercise_progress for all using (true) with check (true);
     * create policy "demo_user_achievements_all" on public.user_achievements for all using (true) with check (true);
     */
    const val SCHEMA_COMMENT: String = "See KDoc block on SupabaseGameSchema for SQL."
}
