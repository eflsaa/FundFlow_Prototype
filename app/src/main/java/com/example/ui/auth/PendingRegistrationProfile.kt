package com.example.ui.auth

/**
 * In-memory holder for profile fields collected during the non-Google Sign Up form.
 * Passwords are NEVER stored here or written to Firestore.
 */
data class PendingRegistrationProfile(
    val username: String,
    val fullName: String,
    val phoneNumber: String,
    val dateOfBirth: String,
    val gender: String
)

object PendingRegistrationStore {
    @Volatile
    private var pending: PendingRegistrationProfile? = null

    fun set(profile: PendingRegistrationProfile) {
        pending = profile
    }

    fun consume(): PendingRegistrationProfile? {
        val value = pending
        pending = null
        return value
    }
}
