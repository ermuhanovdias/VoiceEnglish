package com.example.voiceenglish.admin

import com.example.voiceenglish.BuildConfig
import com.example.voiceenglish.util.PasswordHash

object AdminCredentialVerifier {

    fun isConfigured(): Boolean =
        BuildConfig.ADMIN_EMAIL.isNotBlank() && BuildConfig.ADMIN_PASSWORD_HASH.isNotBlank()

    fun verify(email: String, password: String): Boolean {
        if (!isConfigured()) return false
        val normalizedEmail = email.trim().lowercase()
        if (normalizedEmail != BuildConfig.ADMIN_EMAIL.trim().lowercase()) return false
        return PasswordHash.sha256Base64(password) == BuildConfig.ADMIN_PASSWORD_HASH
    }
}
