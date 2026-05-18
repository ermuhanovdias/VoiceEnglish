package com.example.voiceenglish.util

import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object PasswordHash {
    fun sha256Base64(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(password.toByteArray(StandardCharsets.UTF_8))
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
