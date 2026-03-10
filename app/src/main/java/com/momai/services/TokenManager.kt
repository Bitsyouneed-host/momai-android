package com.momai.services

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages authentication tokens securely using EncryptedSharedPreferences
 */
@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val _isAuthenticated = MutableStateFlow(hasToken())
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    /**
     * Save authentication tokens
     */
    fun saveTokens(accessToken: String, refreshToken: String) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putLong(KEY_TOKEN_TIMESTAMP, System.currentTimeMillis())
            apply()
        }
        _isAuthenticated.value = true
    }

    /**
     * Get the current access token
     */
    fun getAccessToken(): String? {
        return sharedPreferences.getString(KEY_ACCESS_TOKEN, null)
    }

    /**
     * Get the current refresh token
     */
    fun getRefreshToken(): String? {
        return sharedPreferences.getString(KEY_REFRESH_TOKEN, null)
    }

    /**
     * Update only the access token (after refresh)
     */
    fun updateAccessToken(accessToken: String) {
        sharedPreferences.edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putLong(KEY_TOKEN_TIMESTAMP, System.currentTimeMillis())
            apply()
        }
        _isAuthenticated.value = true
    }

    /**
     * Check if we have a valid token
     */
    fun hasToken(): Boolean {
        val token = getAccessToken()
        return !token.isNullOrEmpty()
    }

    /**
     * Check if the token is expired (tokens last 7 days)
     */
    fun isTokenExpired(): Boolean {
        val timestamp = sharedPreferences.getLong(KEY_TOKEN_TIMESTAMP, 0L)
        if (timestamp == 0L) return true

        val currentTime = System.currentTimeMillis()
        val tokenAge = currentTime - timestamp
        val sevenDaysInMillis = 7 * 24 * 60 * 60 * 1000L

        return tokenAge > sevenDaysInMillis
    }

    /**
     * Clear all tokens (logout)
     */
    fun clearTokens() {
        sharedPreferences.edit().apply {
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_TOKEN_TIMESTAMP)
            apply()
        }
        _isAuthenticated.value = false
    }

    /**
     * Save user ID
     */
    fun saveUserId(userId: String) {
        sharedPreferences.edit().apply {
            putString(KEY_USER_ID, userId)
            apply()
        }
    }

    /**
     * Get user ID
     */
    fun getUserId(): String? {
        return sharedPreferences.getString(KEY_USER_ID, null)
    }

    /**
     * Save FCM device token
     */
    fun saveDeviceToken(token: String) {
        sharedPreferences.edit().apply {
            putString(KEY_DEVICE_TOKEN, token)
            apply()
        }
    }

    /**
     * Get FCM device token
     */
    fun getDeviceToken(): String? {
        return sharedPreferences.getString(KEY_DEVICE_TOKEN, null)
    }

    /**
     * Check if device token has been registered with backend
     */
    fun isDeviceTokenRegistered(): Boolean {
        return sharedPreferences.getBoolean(KEY_DEVICE_TOKEN_REGISTERED, false)
    }

    /**
     * Mark device token as registered
     */
    fun setDeviceTokenRegistered(registered: Boolean) {
        sharedPreferences.edit().apply {
            putBoolean(KEY_DEVICE_TOKEN_REGISTERED, registered)
            apply()
        }
    }

    /**
     * Save onboarding completed status
     */
    fun setOnboardingCompleted(completed: Boolean) {
        sharedPreferences.edit().apply {
            putBoolean(KEY_ONBOARDING_COMPLETED, completed)
            apply()
        }
    }

    /**
     * Check if onboarding is completed
     */
    fun isOnboardingCompleted(): Boolean {
        return sharedPreferences.getBoolean(KEY_ONBOARDING_COMPLETED, false)
    }

    /**
     * Clear all data
     */
    fun clearAll() {
        sharedPreferences.edit().clear().apply()
        _isAuthenticated.value = false
    }

    companion object {
        private const val PREFS_NAME = "mom_ai_secure_prefs"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_TOKEN_TIMESTAMP = "token_timestamp"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_DEVICE_TOKEN = "device_token"
        private const val KEY_DEVICE_TOKEN_REGISTERED = "device_token_registered"
        private const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    }
}
