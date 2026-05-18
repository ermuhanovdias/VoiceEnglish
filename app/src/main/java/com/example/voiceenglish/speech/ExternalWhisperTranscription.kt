package com.example.voiceenglish.speech

/**
 * Voice training in this app uses Android [android.speech.SpeechRecognizer] as the primary
 * on-device path (low latency, works offline where the system model is available).
 *
 * OpenAI **Whisper** is not shipped inside the Android APK and is not installed via `pip` on the
 * phone. The usual pattern is:
 * - Run Whisper on a **desktop/server** (`pip install openai-whisper` or faster-whisper),
 * - Expose a small **HTTP API** that accepts short audio and returns JSON `{"text":"..."}`,
 * - Call that endpoint from the app when you want Whisper-quality transcripts (add Ktor/Retrofit
 *   multipart upload and swap the transcript source in your speech pipeline).
 *
 * Keeping Whisper external avoids huge model downloads and keeps the learning loop centered on
 * speaking practice in the main screen.
 */
object ExternalWhisperTranscription
