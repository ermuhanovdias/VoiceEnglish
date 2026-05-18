package com.example.voiceenglish.auth

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.voiceenglish.data.authDataStore
import com.example.voiceenglish.requireVoiceEnglishApp
import com.example.voiceenglish.supabase.SupabaseProvider
import com.example.voiceenglish.supabase.upsertUserProfileToSupabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private const val TAG = "AuthViewModel"

data class AuthFormState(
    val busy: Boolean = false,
    val lastMessage: String? = null,
    val lastSuccess: Boolean = false,
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(application.authDataStore)

    val sessionEmail: StateFlow<String?> = repository.sessionEmail
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val sessionDisplayName: StateFlow<String?> = repository.sessionDisplayName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _formState = MutableStateFlow(AuthFormState())
    val formState: StateFlow<AuthFormState> = _formState.asStateFlow()

    init {
        viewModelScope.launch {
            if (SupabaseProvider.isConfigured()) {
                try {
                    val client = SupabaseProvider.clientOrNull()
                    val user = client?.auth?.currentUserOrNull()
                    val email = user?.email?.trim()?.lowercase()
                    if (client != null && user != null && !email.isNullOrBlank()) {
                        repository.setRemoteSessionEmail(email)
                        applyUserSessionFromSupabaseUser(user, email)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Supabase session restore failed", e)
                }
            }
            getApplication<Application>().requireVoiceEnglishApp()
                .userProgressCoordinator
                .reloadAllProgress()
        }
    }

    private fun reloadGameProgress() {
        viewModelScope.launch {
            getApplication<Application>().requireVoiceEnglishApp()
                .userProgressCoordinator
                .reloadAllProgress()
        }
    }

    fun clearMessage() {
        _formState.update { it.copy(lastMessage = null) }
    }

    fun consumeSuccess() {
        _formState.update { it.copy(lastSuccess = false) }
    }

    fun login(emailInput: String, passwordInput: String) {
        viewModelScope.launch {
            _formState.value = AuthFormState(busy = true)
            if (SupabaseProvider.isConfigured()) {
                try {
                    val client = SupabaseProvider.clientOrNull()
                        ?: throw IllegalStateException("Supabase client is not available.")
                    client.auth.signInWith(Email) {
                        email = emailInput.trim()
                        password = passwordInput
                    }
                    val user = client.auth.currentUserOrNull()
                        ?: throw IllegalStateException("Sign in completed without a user session.")
                    val resolvedEmail =
                        user.email?.trim()?.lowercase() ?: emailInput.trim().lowercase()
                    repository.setRemoteSessionEmail(resolvedEmail)
                    applyUserSessionFromSupabaseUser(user, resolvedEmail)
                    reloadGameProgress()
                    _formState.value = AuthFormState(busy = false, lastSuccess = true)
                } catch (e: Exception) {
                    Log.e(TAG, "Supabase sign-in failed", e)
                    _formState.value = AuthFormState(
                        busy = false,
                        lastMessage = e.message ?: "Sign in failed.",
                    )
                }
            } else {
                when (val r = repository.login(emailInput, passwordInput)) {
                    is AuthResult.Success -> {
                        reloadGameProgress()
                        _formState.value = AuthFormState(busy = false, lastSuccess = true)
                    }
                    is AuthResult.Error -> {
                        _formState.value = AuthFormState(busy = false, lastMessage = r.message)
                    }
                }
            }
        }
    }

    fun register(
        emailInput: String,
        passwordInput: String,
        confirm: String,
        displayNameInput: String,
    ) {
        viewModelScope.launch {
            _formState.value = AuthFormState(busy = true)
            val nameError = AuthRepository.validateDisplayNameInput(displayNameInput)
            if (nameError != null) {
                _formState.value = AuthFormState(busy = false, lastMessage = nameError)
                return@launch
            }
            if (SupabaseProvider.isConfigured()) {
                val normalized = emailInput.trim().lowercase()
                if (passwordInput != confirm) {
                    _formState.value = AuthFormState(
                        busy = false,
                        lastMessage = "Passwords do not match.",
                    )
                    return@launch
                }
                if (passwordInput.length < 6) {
                    _formState.value = AuthFormState(
                        busy = false,
                        lastMessage = "Password must be at least 6 characters.",
                    )
                    return@launch
                }
                try {
                    val client = SupabaseProvider.clientOrNull()
                        ?: throw IllegalStateException("Supabase client is not available.")
                    val trimmedName = displayNameInput.trim()
                    client.auth.signUpWith(Email) {
                        email = emailInput.trim()
                        password = passwordInput
                        data = buildJsonObject {
                            put("display_name", trimmedName)
                        }
                    }
                    val user = client.auth.currentUserOrNull()
                    if (user != null) {
                        val resolvedEmail = user.email?.trim()?.lowercase() ?: normalized
                        repository.setRemoteSessionEmail(resolvedEmail)
                        applyUserSessionFromSupabaseUser(user, resolvedEmail)
                        reloadGameProgress()
                        _formState.value = AuthFormState(busy = false, lastSuccess = true)
                    } else {
                        repository.rememberDisplayNameForEmail(normalized, trimmedName)
                        _formState.value = AuthFormState(
                            busy = false,
                            lastMessage = "Check your email to confirm registration, then sign in.",
                        )
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Supabase sign-up failed", e)
                    _formState.value = AuthFormState(
                        busy = false,
                        lastMessage = e.message ?: "Registration failed.",
                    )
                }
            } else {
                when (val r = repository.register(emailInput, passwordInput, confirm, displayNameInput)) {
                    is AuthResult.Success -> {
                        reloadGameProgress()
                        _formState.value = AuthFormState(busy = false, lastSuccess = true)
                    }
                    is AuthResult.Error -> {
                        _formState.value = AuthFormState(busy = false, lastMessage = r.message)
                    }
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                SupabaseProvider.clientOrNull()?.auth?.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Supabase sign-out failed", e)
            }
            repository.logout()
            reloadGameProgress()
        }
    }

    private suspend fun applyUserSessionFromSupabaseUser(user: UserInfo, resolvedEmail: String) {
        val email = resolvedEmail.trim().lowercase()
        if (email.isBlank()) return
        val metaName = displayNameFromUserMetadata(user.userMetadata)
        val stored = repository.displayNameForEmail(email)
        val resolved = metaName?.takeIf { it.isNotBlank() }
            ?: stored?.takeIf { it.isNotBlank() }
            ?: AuthRepository.fallbackNameFromEmail(email)
        repository.setSessionDisplayName(resolved)
        repository.rememberDisplayNameForEmail(email, resolved)
        val client = SupabaseProvider.clientOrNull() ?: return
        upsertUserProfileToSupabase(client, user.id, user.email ?: email, resolved)
    }

    private fun displayNameFromUserMetadata(metadata: JsonObject?): String? {
        if (metadata == null) return null
        val key = metadata["display_name"] ?: metadata["displayName"] ?: return null
        val primitive = key as? JsonPrimitive ?: return null
        return primitive.content.trim().takeIf { it.isNotBlank() }
    }
}
