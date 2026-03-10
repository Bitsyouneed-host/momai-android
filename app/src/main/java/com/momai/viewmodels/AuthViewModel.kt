package com.momai.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.models.*
import com.momai.services.ApiService
import com.momai.services.TokenManager
import com.reown.appkit.client.AppKit
import retrofit2.HttpException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    companion object {
        private const val TAG = "AuthViewModel"
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _isAuthenticated = MutableStateFlow(tokenManager.hasToken())
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _walletInfo = MutableStateFlow<WalletInfo?>(null)
    val walletInfo: StateFlow<WalletInfo?> = _walletInfo.asStateFlow()

    private val _tokenBalance = MutableStateFlow<TokenBalanceInfo?>(null)
    val tokenBalance: StateFlow<TokenBalanceInfo?> = _tokenBalance.asStateFlow()

    private val _authStep = MutableStateFlow(AuthStep.EMAIL_ENTRY)
    val authStep: StateFlow<AuthStep> = _authStep.asStateFlow()

    // Store email between steps — exposed so UI can pre-fill
    private val _pendingEmail = MutableStateFlow("")
    val pendingEmail: StateFlow<String> = _pendingEmail.asStateFlow()

    init {
        if (tokenManager.hasToken() && !tokenManager.isTokenExpired()) {
            loadUserProfile()
        }
    }

    /**
     * Step 1: Send OTP code to email
     */
    fun sendEmailCode(email: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading

            try {
                val request = EmailSendCodeRequest(email = email)
                val response = apiService.sendEmailCode(request)

                if (response.success) {
                    _pendingEmail.value = email
                    _authStep.value = AuthStep.CODE_ENTRY
                    _authState.value = AuthState.Success(
                        response.message ?: "Verification code sent"
                    )
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Failed to send code"
                    )
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(
                    e.message ?: "An error occurred"
                )
            }
        }
    }

    /**
     * Step 2: Verify the OTP code
     */
    fun verifyEmailCode(email: String, code: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading

            try {
                val request = EmailVerifyCodeRequest(email = email, code = code)
                val response = apiService.verifyEmailCode(request)

                if (response.success && response.data != null) {
                    val verifyData = response.data

                    // Save tokens
                    tokenManager.saveTokens(
                        verifyData.accessToken,
                        verifyData.refreshToken
                    )

                    if (verifyData.requiresProfile) {
                        // New user — need profile completion
                        _authStep.value = AuthStep.PROFILE_COMPLETION
                        _authState.value = AuthState.Success("Email verified")
                    } else {
                        // Existing user — fully logged in
                        verifyData.user?.let {
                            _currentUser.value = it
                            if (it.id.isNotEmpty()) {
                                tokenManager.saveUserId(it.id)
                            }
                        }
                        _isAuthenticated.value = true
                        _authStep.value = AuthStep.EMAIL_ENTRY
                        _authState.value = AuthState.Authenticated
                        registerDeviceTokenIfNeeded()
                        // Fetch full user profile from /users/me
                        loadUserProfile()
                    }
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Invalid code"
                    )
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(
                    e.message ?: "An error occurred"
                )
            }
        }
    }

    /**
     * Step 3: Complete profile for new users
     */
    fun completeProfile(firstName: String, lastName: String, phone: String? = null) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading

            try {
                val request = CompleteProfileRequest(
                    firstName = firstName,
                    lastName = lastName,
                    phone = phone
                )
                val response = apiService.completeProfile(request)

                if (response.success && response.data != null) {
                    _currentUser.value = response.data.user
                    if (response.data.user.id.isNotEmpty()) {
                        tokenManager.saveUserId(response.data.user.id)
                    }
                    _isAuthenticated.value = true
                    _authStep.value = AuthStep.EMAIL_ENTRY
                    _authState.value = AuthState.Authenticated
                    registerDeviceTokenIfNeeded()
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Failed to complete profile"
                    )
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(
                    e.message ?: "An error occurred"
                )
            }
        }
    }

    /**
     * Wallet login
     */
    fun walletLogin(walletAddress: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading

            try {
                val request = WalletLoginRequest(walletAddress = walletAddress)
                val response = apiService.walletLogin(request)

                if (response.success && response.data != null) {
                    val loginData = response.data

                    tokenManager.saveTokens(
                        loginData.accessToken,
                        loginData.refreshToken
                    )
                    if (loginData.user.id.isNotEmpty()) {
                        tokenManager.saveUserId(loginData.user.id)
                    }

                    _currentUser.value = loginData.user
                    _isAuthenticated.value = true
                    registerDeviceTokenIfNeeded()
                    loadUserProfile()

                    // If wallet user has no email, prompt for email verification
                    if (loginData.user.email.isNullOrEmpty()) {
                        _authStep.value = AuthStep.WALLET_EMAIL_ENTRY
                        _authState.value = AuthState.Success("Wallet connected")
                    } else {
                        _authState.value = AuthState.Authenticated
                    }
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Wallet login failed"
                    )
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(
                    e.message ?: "An error occurred"
                )
            }
        }
    }

    /**
     * Send trial email verification code (for wallet users)
     */
    fun sendWalletTrialCode(email: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val request = TrialSendCodeRequest(email = email)
                val response = apiService.sendTrialCode(request)
                if (response.success) {
                    val data = response.data
                    if (data?.alreadyVerified == true) {
                        // Already verified, skip to authenticated
                        _authStep.value = AuthStep.EMAIL_ENTRY
                        _authState.value = AuthState.Authenticated
                    } else {
                        _pendingEmail.value = email
                        _authStep.value = AuthStep.WALLET_EMAIL_CODE
                        _authState.value = AuthState.Success("Code sent to $email")
                    }
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Failed to send code"
                    )
                }
            } catch (e: HttpException) {
                val errorMsg = parseHttpError(e) ?: "Failed to send code (${e.code()})"
                _authState.value = AuthState.Error(errorMsg)
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "An error occurred")
            }
        }
    }

    /**
     * Verify trial email code (for wallet users)
     */
    fun verifyWalletTrialCode(code: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val request = TrialVerifyCodeRequest(code = code)
                val response = apiService.verifyTrialCode(request)
                if (response.success) {
                    val data = response.data
                    val tokensGranted = data?.tokensGranted ?: 0
                    _authStep.value = AuthStep.EMAIL_ENTRY
                    _authState.value = if (tokensGranted > 0) {
                        AuthState.WalletEmailVerified(tokensGranted)
                    } else {
                        AuthState.Authenticated
                    }
                    loadUserProfile()
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Invalid code"
                    )
                }
            } catch (e: HttpException) {
                val errorMsg = parseHttpError(e) ?: "Verification failed (${e.code()})"
                _authState.value = AuthState.Error(errorMsg)
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "An error occurred")
            }
        }
    }

    private fun parseHttpError(e: HttpException): String? {
        return try {
            val body = e.response()?.errorBody()?.string()
            if (body != null) {
                val json = org.json.JSONObject(body)
                json.optString("message", null) ?: json.optString("error", null)
            } else null
        } catch (_: Exception) { null }
    }

    /**
     * Skip wallet email verification
     */
    fun skipWalletEmailVerification() {
        _authStep.value = AuthStep.EMAIL_ENTRY
        _authState.value = AuthState.Authenticated
    }

    fun deleteAccount(onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val response = apiService.deleteAccount()
                if (response.success) {
                    // Clear local state same as logout
                    try {
                        AppKit.disconnect(
                            onSuccess = { Log.d(TAG, "AppKit disconnected") },
                            onError = { error -> Log.w(TAG, "AppKit disconnect error: $error") }
                        )
                    } catch (e: Exception) {
                        // AppKit may not be initialized, ignore
                    }
                    tokenManager.clearTokens()
                    _currentUser.value = null
                    _walletInfo.value = null
                    _tokenBalance.value = null
                    _isAuthenticated.value = false
                    _authState.value = AuthState.Idle
                    _authStep.value = AuthStep.EMAIL_ENTRY
                    onSuccess()
                } else {
                    onError(response.error ?: response.message ?: "Failed to delete account")
                }
            } catch (e: Exception) {
                Log.e(TAG, "deleteAccount failed", e)
                onError(e.message ?: "An error occurred")
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                apiService.logout()
            } catch (e: Exception) {
                // Continue with local logout
            } finally {
                // Disconnect WalletConnect session if active
                try {
                    AppKit.disconnect(
                        onSuccess = { Log.d(TAG, "AppKit disconnected") },
                        onError = { error -> Log.w(TAG, "AppKit disconnect error: $error") }
                    )
                } catch (e: Exception) {
                    // AppKit may not be initialized, ignore
                }
                tokenManager.clearTokens()
                _currentUser.value = null
                _walletInfo.value = null
                _tokenBalance.value = null
                _isAuthenticated.value = false
                _authState.value = AuthState.Idle
                _authStep.value = AuthStep.EMAIL_ENTRY
            }
        }
    }

    fun loadUserProfile() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "loadUserProfile: fetching from /users/me...")
                val response = apiService.getUserProfile()
                Log.d(TAG, "loadUserProfile: success=${response.success}, data=${response.data != null}")
                if (response.success && response.data != null) {
                    val profileData = response.data
                    Log.d(TAG, "loadUserProfile: user=${profileData.user?.firstName} ${profileData.user?.lastName}, " +
                            "walletAddress=${profileData.user?.walletAddress}, " +
                            "wallet=${profileData.user?.wallet?.address}, " +
                            "topLevelWallet=${profileData.wallet?.address}, " +
                            "tokenBalance=${profileData.tokens?.balance}")
                    _currentUser.value = profileData.user
                    _walletInfo.value = profileData.wallet ?: profileData.user?.wallet
                    _tokenBalance.value = profileData.tokens
                    _isAuthenticated.value = true
                } else {
                    Log.w(TAG, "loadUserProfile: failed - error=${response.error}, message=${response.message}")
                    if (response.error?.contains("unauthorized", ignoreCase = true) == true) {
                        logout()
                    }
                }
            } catch (e: HttpException) {
                Log.e(TAG, "loadUserProfile: HTTP ${e.code()} - ${e.message()}", e)
                if (e.code() == 401) {
                    Log.w(TAG, "loadUserProfile: unauthorized after token refresh attempt, logging out")
                    logout()
                }
            } catch (e: Exception) {
                Log.e(TAG, "loadUserProfile: exception - ${e.javaClass.simpleName}: ${e.message}", e)
            }
        }
    }

    fun updateProfile(request: UpdateUserRequest) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val response = apiService.updateUserProfile(request)
                if (response.success && response.data != null) {
                    _currentUser.value = response.data.user
                    _authState.value = AuthState.Success("Profile updated")
                } else {
                    _authState.value = AuthState.Error(
                        response.error ?: response.message ?: "Failed to update profile"
                    )
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(
                    e.message ?: "An error occurred"
                )
            }
        }
    }

    fun refreshToken() {
        viewModelScope.launch {
            try {
                val refreshToken = tokenManager.getRefreshToken()
                if (refreshToken != null) {
                    val response = apiService.refreshToken(
                        mapOf("refreshToken" to refreshToken)
                    )
                    if (response.success && response.data != null) {
                        tokenManager.updateAccessToken(response.data.token)
                        tokenManager.saveTokens(
                            response.data.token,
                            response.data.refreshToken
                        )
                    } else {
                        logout()
                    }
                } else {
                    logout()
                }
            } catch (e: Exception) {
                logout()
            }
        }
    }

    fun goBackToEmailEntry() {
        _authStep.value = AuthStep.EMAIL_ENTRY
        _authState.value = AuthState.Idle
    }

    fun goBackToCodeEntry() {
        _authStep.value = AuthStep.CODE_ENTRY
        _authState.value = AuthState.Idle
    }

    fun resetAuthState() {
        _authState.value = AuthState.Idle
    }

    fun clearError() {
        if (_authState.value is AuthState.Error) {
            _authState.value = AuthState.Idle
        }
    }

    private fun registerDeviceTokenIfNeeded() {
        viewModelScope.launch {
            try {
                val deviceToken = tokenManager.getDeviceToken()
                if (deviceToken != null && !tokenManager.isDeviceTokenRegistered()) {
                    val request = DeviceTokenRequest(
                        token = deviceToken,
                        platform = "android"
                    )
                    val response = apiService.registerDeviceToken(request)
                    if (response.success) {
                        tokenManager.setDeviceTokenRegistered(true)
                    }
                }
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }

    fun updateInsurance(
        hasInsurance: Boolean,
        provider: String?,
        policyNumber: String?,
        groupNumber: String?,
        memberId: String?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val request = UpdateUserRequest(
                    insurance = InsuranceInfo(
                        hasInsurance = hasInsurance,
                        provider = provider?.takeIf { it.isNotEmpty() },
                        policyNumber = policyNumber?.takeIf { it.isNotEmpty() },
                        groupNumber = groupNumber?.takeIf { it.isNotEmpty() },
                        memberId = memberId?.takeIf { it.isNotEmpty() }
                    )
                )
                val response = apiService.updateUserProfile(request)
                if (response.success && response.data != null) {
                    _currentUser.value = response.data.user
                    onSuccess()
                } else {
                    onError(response.error ?: response.message ?: "Failed to save")
                }
            } catch (e: Exception) {
                onError(e.message ?: "An error occurred")
            }
        }
    }

    fun registerDeviceToken(token: String) {
        viewModelScope.launch {
            try {
                val request = DeviceTokenRequest(
                    token = token,
                    platform = "android"
                )
                val response = apiService.registerDeviceToken(request)
                if (response.success) {
                    tokenManager.saveDeviceToken(token)
                    tokenManager.setDeviceTokenRegistered(true)
                }
            } catch (e: Exception) {
                // Silently fail
            }
        }
    }
}

enum class AuthStep {
    EMAIL_ENTRY,
    CODE_ENTRY,
    PROFILE_COMPLETION,
    WALLET_EMAIL_ENTRY,
    WALLET_EMAIL_CODE
}

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val message: String) : AuthState()
    data class Error(val message: String) : AuthState()
    object Authenticated : AuthState()
    data class WalletEmailVerified(val tokensGranted: Int) : AuthState()
}
