package com.example.voiceenglish.auth

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

sealed class AuthResult {
    data object Success : AuthResult()
    data class Error(val message: String) : AuthResult()
}

/**
 * Local credential store. Passwords are SHA-256 hashed before persistence (demo-grade, not for production secrets).
 * Display names are stored per email for local mode and mirrored in session for UI.
 */
class AuthRepository(private val dataStore: DataStore<Preferences>) {

    private val sessionEmailKey = stringPreferencesKey("session_email")
    private val sessionDisplayNameKey = stringPreferencesKey("session_display_name")
    private val credentialsKey = stringPreferencesKey("credentials_blob")
    private val displayNamesKey = stringPreferencesKey("display_names_blob")

    val sessionEmail: Flow<String?> = dataStore.data.map { prefs ->
        prefs[sessionEmailKey]?.takeIf { it.isNotBlank() }
    }

    val sessionDisplayName: Flow<String?> = dataStore.data.map { prefs ->
        prefs[sessionDisplayNameKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun register(
        email: String,
        password: String,
        confirmPassword: String,
        displayName: String,
    ): AuthResult {
        val normalized = email.trim().lowercase()
        val nameResult = validateDisplayNameInput(displayName)
        if (nameResult != null) return AuthResult.Error(nameResult)
        if (!isValidEmail(normalized)) {
            return AuthResult.Error("Enter a valid email address.")
        }
        if (password.length < 6) {
            return AuthResult.Error("Password must be at least 6 characters.")
        }
        if (password != confirmPassword) {
            return AuthResult.Error("Passwords do not match.")
        }
        val map = readCredentialsMap()
        if (map.containsKey(normalized)) {
            return AuthResult.Error("An account with this email already exists.")
        }
        val hash = sha256Base64(password)
        val updated = map + (normalized to hash)
        val trimmedName = displayName.trim()
        dataStore.edit { prefs ->
            prefs[credentialsKey] = encodeCredentials(updated)
            prefs[sessionEmailKey] = normalized
            prefs[sessionDisplayNameKey] = trimmedName
            prefs[displayNamesKey] = encodeDisplayMap(readDisplayMap(prefs) + (normalized to trimmedName))
        }
        return AuthResult.Success
    }

    suspend fun login(email: String, password: String): AuthResult {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) {
            return AuthResult.Error("Enter your email.")
        }
        val map = readCredentialsMap()
        val expected = map[normalized] ?: return AuthResult.Error("Invalid email or password.")
        val hash = sha256Base64(password)
        if (hash != expected) {
            return AuthResult.Error("Invalid email or password.")
        }
        val prefsSnapshot = dataStore.data.first()
        val display = readDisplayMap(prefsSnapshot)[normalized].orEmpty().ifBlank {
            fallbackNameFromEmail(normalized)
        }
        dataStore.edit {
            it[sessionEmailKey] = normalized
            it[sessionDisplayNameKey] = display
        }
        return AuthResult.Success
    }

    suspend fun logout() {
        dataStore.edit {
            it.remove(sessionEmailKey)
            it.remove(sessionDisplayNameKey)
        }
    }

    suspend fun setRemoteSessionEmail(email: String) {
        val normalized = email.trim().lowercase()
        if (normalized.isBlank()) return
        dataStore.edit { it[sessionEmailKey] = normalized }
    }

    suspend fun setSessionDisplayName(name: String?) {
        val trimmed = name?.trim().orEmpty()
        dataStore.edit {
            if (trimmed.isBlank()) {
                it.remove(sessionDisplayNameKey)
            } else {
                it[sessionDisplayNameKey] = trimmed
            }
        }
    }

    suspend fun rememberDisplayNameForEmail(email: String, displayName: String) {
        val normalized = email.trim().lowercase()
        val trimmed = displayName.trim()
        if (normalized.isBlank() || trimmed.isBlank()) return
        dataStore.edit { prefs ->
            val merged = readDisplayMap(prefs) + (normalized to trimmed)
            prefs[displayNamesKey] = encodeDisplayMap(merged)
        }
    }

    suspend fun displayNameForEmail(email: String): String? {
        val normalized = email.trim().lowercase()
        val prefs = dataStore.data.first()
        return readDisplayMap(prefs)[normalized]
    }

    private fun readDisplayMap(prefs: Preferences): Map<String, String> {
        return decodeDisplayMap(prefs[displayNamesKey].orEmpty())
    }

    private fun encodeDisplayMap(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return map.entries.joinToString("&") { (email, name) ->
            val encE = URLEncoder.encode(email, StandardCharsets.UTF_8.name())
            val encN = URLEncoder.encode(name, StandardCharsets.UTF_8.name())
            "$encE=$encN"
        }
    }

    private fun decodeDisplayMap(blob: String): Map<String, String> {
        if (blob.isBlank()) return emptyMap()
        val out = mutableMapOf<String, String>()
        for (pair in blob.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            if (idx <= 0 || idx >= pair.lastIndex) continue
            val encE = pair.substring(0, idx)
            val encN = pair.substring(idx + 1)
            val email = runCatching {
                URLDecoder.decode(encE, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: continue
            val name = runCatching {
                URLDecoder.decode(encN, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: continue
            out[email] = name
        }
        return out
    }

    private suspend fun readCredentialsMap(): Map<String, String> {
        val blob = dataStore.data.map { it[credentialsKey].orEmpty() }.first()
        return decodeCredentials(blob)
    }

    private fun encodeCredentials(map: Map<String, String>): String {
        if (map.isEmpty()) return ""
        return map.entries.joinToString("&") { (email, hash) ->
            val enc = URLEncoder.encode(email, StandardCharsets.UTF_8.name())
            "$enc=$hash"
        }
    }

    private fun decodeCredentials(blob: String): Map<String, String> {
        if (blob.isBlank()) return emptyMap()
        val out = mutableMapOf<String, String>()
        for (pair in blob.split('&')) {
            if (pair.isBlank()) continue
            val idx = pair.indexOf('=')
            if (idx <= 0 || idx >= pair.lastIndex) continue
            val enc = pair.substring(0, idx)
            val hash = pair.substring(idx + 1)
            val email = runCatching {
                URLDecoder.decode(enc, StandardCharsets.UTF_8.name())
            }.getOrNull() ?: continue
            out[email] = hash
        }
        return out
    }

    private fun isValidEmail(email: String): Boolean {
        if (email.length < 5) return false
        return EMAIL_REGEX.matches(email)
    }

    private fun sha256Base64(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(password.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    companion object {
        private val EMAIL_REGEX = Regex(
            "^[A-Za-z0-9+_.-]+@([A-Za-z0-9-]+\\.)+[A-Za-z]{2,}\$",
        )
        private val DISPLAY_NAME_REGEX = Regex("^[a-zA-Zа-яА-ЯёЁәіңғүұқөһ0-9 ._'-]{2,24}\$")

        fun fallbackNameFromEmail(email: String): String =
            email.substringBefore('@').ifBlank { "Learner" }

        fun validateDisplayNameInput(raw: String): String? {
            val s = raw.trim()
            if (s.length < 2) {
                return "Display name must be at least 2 characters."
            }
            if (s.length > 24) {
                return "Display name must be at most 24 characters."
            }
            if (!DISPLAY_NAME_REGEX.matches(s)) {
                return "Use letters, numbers, spaces, dot, apostrophe, underscore, or hyphen."
            }
            return null
        }
    }
}
