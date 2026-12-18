package com.example.domain.engine

import java.security.MessageDigest

object CheatValidator {
    // SHA-256 digest of the master cheat key
    private const val MASTER_KEY_SHA256 =
        "3b78bcdaa33b77cc5410a028410e7f92bcd424a97eb2391225e3165742b49d13"

    fun verifyMasterKey(candidate: String): Boolean {
        val trimmed = candidate.trim()
        if (trimmed.isEmpty()) return false
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(trimmed.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex.equals(MASTER_KEY_SHA256, ignoreCase = true)
    }
}
