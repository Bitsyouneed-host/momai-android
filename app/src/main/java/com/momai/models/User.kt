package com.momai.models

import com.google.gson.annotations.SerializedName

data class UserAddress(
    val street: String? = null,
    val city: String? = null,
    val state: String? = null,
    val zipCode: String? = null
)

data class User(
    @SerializedName(value = "_id", alternate = ["id"])
    val id: String = "",
    val email: String? = null,
    val firstName: String? = null,
    val lastName: String? = null,
    val walletAddress: String? = null,
    val authMethod: String? = null,
    val wallet: WalletInfo? = null,
    val phoneNumber: String? = null,
    val phone: String? = null,
    val dateOfBirth: String? = null,
    val address: UserAddress? = null,
    val emergencyContact: EmergencyContact? = null,
    val insurance: InsuranceInfo? = null,
    val aiSettings: AISettings? = null,
    val twilioSettings: TwilioSettings? = null,
    val notificationSettings: NotificationSettings? = null,
    val subscription: SubscriptionInfo? = null,
    val twoFactorEnabled: Boolean = false,
    val calendarIntegrations: CalendarIntegrations? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    /** Matches iOS effectiveWalletAddress: external wallet takes priority over generated */
    val effectiveWalletAddress: String?
        get() = walletAddress?.takeIf { it.isNotEmpty() } ?: wallet?.address?.takeIf { it.isNotEmpty() }
}

data class EmergencyContact(
    val name: String = "",
    val phoneNumber: String = "",
    val relationship: String = ""
)

data class InsuranceInfo(
    val hasInsurance: Boolean = false,
    val provider: String? = null,
    val policyNumber: String? = null,
    val groupNumber: String? = null,
    val memberId: String? = null
)

data class AISettings(
    val provider: String = "platform", // "platform", "bland", "retell", "self-hosted"
    val blandApiKey: String? = null,
    val retellApiKey: String? = null,
    val selfHostedUrl: String? = null,
    val preferredVoice: String? = null
)

data class TwilioSettings(
    val accountSid: String? = null,
    val authToken: String? = null,
    val phoneNumber: String? = null
)

data class NotificationSettings(
    val push: Boolean = true,
    val email: Boolean = true,
    val sms: Boolean = false,
    val reminderTimes: List<Int> = listOf(1440, 60, 15) // minutes before appointment
)

data class SubscriptionInfo(
    val tier: String = "free", // "free", "pro", "pro_plus"
    val callsUsed: Int = 0,
    val callsLimit: Int = 0,
    val bonusCalls: Int = 0,
    val renewalDate: String? = null,
    val paymentMethod: String? = null, // "apple", "crypto"
    val appleReceipt: String? = null,
    val cryptoWallet: String? = null
)

data class CalendarIntegrations(
    val apple: Boolean = false,
    val google: GoogleCalendarInfo? = null
)

data class GoogleCalendarInfo(
    val connected: Boolean = false,
    val email: String? = null,
    val calendarId: String? = null,
    val refreshToken: String? = null
)

// Wallet info embedded in user/auth responses
data class WalletInfo(
    val address: String = "",
    val chain: String? = null,
    val provider: String? = null,
    val isGenerated: Boolean = false
)

// Response from GET /users/me — backend wraps user inside data.user
data class UserProfileResponse(
    val user: User? = null,
    val wallet: WalletInfo? = null,
    val tokens: TokenBalanceInfo? = null
)

data class TokenBalanceInfo(
    val balance: Int = 0,
    val chain: String? = null
)

// ==================== Email OTP Auth ====================

data class EmailSendCodeRequest(
    val email: String
)

data class EmailSendCodeResponse(
    val email: String,
    val expiresIn: Int? = null
)

data class EmailVerifyCodeRequest(
    val email: String,
    val code: String
)

data class EmailVerifyResponse(
    val user: User? = null,
    val wallet: WalletInfo? = null,
    val accessToken: String = "",
    val refreshToken: String = "",
    val isNewUser: Boolean = false,
    val requiresProfile: Boolean = false,
    val email: String? = null
)

data class CompleteProfileRequest(
    val firstName: String,
    val lastName: String,
    val phone: String? = null
)

data class CompleteProfileResponse(
    val user: User,
    val freeTokenGranted: Boolean = false,
    val tokensGranted: Int = 0
)

// ==================== Wallet Auth ====================

data class WalletLoginRequest(
    val walletAddress: String,
    val firstName: String = "Wallet",
    val lastName: String = "User"
)

data class WalletLoginResponse(
    val user: User,
    val isNewUser: Boolean = false,
    val accessToken: String,
    val refreshToken: String
)

// ==================== Wallet Trial Email Verification ====================

data class TrialSendCodeRequest(
    val email: String
)

data class TrialSendCodeResponse(
    val email: String? = null,
    val expiresIn: Int? = null,
    val alreadyVerified: Boolean? = null
)

data class TrialVerifyCodeRequest(
    val code: String
)

data class TrialVerifyCodeResponse(
    val verified: Boolean = false,
    val email: String? = null,
    val freeTokenGranted: Boolean? = null,
    val tokensGranted: Int? = null,
    val gasSent: String? = null,
    val alreadyVerified: Boolean? = null
)

// ==================== Legacy (kept for compatibility) ====================

data class LoginRequest(
    val email: String,
    val password: String,
    val twoFactorCode: String? = null
)

data class RegisterRequest(
    val email: String,
    val password: String,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String? = null
)

data class AuthResponse(
    val token: String,
    val refreshToken: String,
    val user: User,
    val requiresTwoFactor: Boolean = false
)

data class UpdateUserRequest(
    val firstName: String? = null,
    val lastName: String? = null,
    val phoneNumber: String? = null,
    val dateOfBirth: String? = null,
    val emergencyContact: EmergencyContact? = null,
    val insurance: InsuranceInfo? = null
)

data class UpdateAISettingsRequest(
    val provider: String,
    val blandApiKey: String? = null,
    val retellApiKey: String? = null,
    val selfHostedUrl: String? = null,
    val preferredVoice: String? = null
)

data class UpdateTwilioSettingsRequest(
    val accountSid: String,
    val authToken: String,
    val phoneNumber: String
)

data class UpdateNotificationSettingsRequest(
    val push: Boolean,
    val email: Boolean,
    val sms: Boolean,
    val reminderTimes: List<Int>
)

data class DeviceTokenRequest(
    val token: String,
    val platform: String = "android"
)

// ==================== Wallet Export ====================

data class ExportWalletRequest(
    val password: String
)

data class WalletSecretsResponse(
    val address: String? = null,
    val privateKey: String? = null,
    val mnemonic: String? = null,
    val chain: String? = null,
    val warning: String? = null
)

data class ExportWalletSendCodeResponse(
    val email: String? = null,
    val expiresIn: Int? = null
)

data class ExportWalletVerifyCodeRequest(
    val code: String
)

// ==================== Wallet Send ====================

data class SendFundsSendCodeRequest(
    val tokenType: String? = null,
    val amount: String? = null,
    val to: String? = null
)

data class SendFundsConfirmRequest(
    val code: String,
    val to: String,
    val tokenType: String,
    val amount: String,
    val tokenId: Int? = null
)

data class SendFundsResponse(
    val txHash: String = "",
    val explorer: String = ""
)

data class SeasonPassInfo(
    val tokenId: String? = null,
    val tier: String? = null,
    val expiresAt: String? = null,
    val isValid: Boolean? = null,
    val daysRemaining: Int? = null,
    val callsPerMonth: Int? = null
)

data class ForgotPasswordRequest(
    val email: String
)

data class VerifyResetCodeRequest(
    val email: String,
    val code: String
)

data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)

data class TwoFactorSetupResponse(
    val secret: String,
    val qrCode: String,
    val backupCodes: List<String>
)

data class TwoFactorVerifyRequest(
    val code: String
)

data class TwoFactorStatusResponse(
    val enabled: Boolean,
    val backupCodesRemaining: Int? = null
)
