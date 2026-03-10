package com.momai.services

import android.util.Log
import com.google.gson.Gson
import com.momai.models.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.util.concurrent.TimeUnit

/**
 * Retrofit API service interface for all backend endpoints
 */
interface ApiService {

    // ==================== Email OTP Authentication ====================

    @POST("auth/email/send-code")
    suspend fun sendEmailCode(@Body request: EmailSendCodeRequest): ApiResponse<EmailSendCodeResponse>

    @POST("auth/email/verify-code")
    suspend fun verifyEmailCode(@Body request: EmailVerifyCodeRequest): ApiResponse<EmailVerifyResponse>

    @POST("auth/email/complete-profile")
    suspend fun completeProfile(@Body request: CompleteProfileRequest): ApiResponse<CompleteProfileResponse>

    // ==================== Wallet Authentication ====================

    @POST("auth/wallet/login")
    suspend fun walletLogin(@Body request: WalletLoginRequest): ApiResponse<WalletLoginResponse>

    @POST("auth/wallet/trial/send-code")
    suspend fun sendTrialCode(@Body request: TrialSendCodeRequest): ApiResponse<TrialSendCodeResponse>

    @POST("auth/wallet/trial/verify-code")
    suspend fun verifyTrialCode(@Body request: TrialVerifyCodeRequest): ApiResponse<TrialVerifyCodeResponse>

    // ==================== Token Management ====================

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: Map<String, String>): ApiResponse<RefreshTokenResponse>

    @POST("auth/logout")
    suspend fun logout(): ApiResponse<MessageResponse>

    // ==================== User Profile ====================

    @DELETE("users/me")
    suspend fun deleteAccount(): ApiResponse<MessageResponse>

    @GET("users/me")
    suspend fun getUserProfile(): ApiResponse<UserProfileResponse>

    @PUT("users/me")
    suspend fun updateUserProfile(@Body request: UpdateUserRequest): ApiResponse<UserProfileResponse>

    @PUT("users/me/ai-settings")
    suspend fun updateAISettings(@Body request: UpdateAISettingsRequest): ApiResponse<User>

    @PUT("users/me/twilio-settings")
    suspend fun updateTwilioSettings(@Body request: UpdateTwilioSettingsRequest): ApiResponse<User>

    @PUT("users/me/notification-settings")
    suspend fun updateNotificationSettings(@Body request: UpdateNotificationSettingsRequest): ApiResponse<User>

    @POST("users/me/device-token")
    suspend fun registerDeviceToken(@Body request: DeviceTokenRequest): ApiResponse<MessageResponse>

    @GET("users/me/wallet")
    suspend fun getWalletInfo(): ApiResponse<WalletBalanceResponse>

    @POST("users/me/wallet/export")
    suspend fun exportWallet(@Body request: ExportWalletRequest): ApiResponse<WalletSecretsResponse>

    @POST("users/me/wallet/export/send-code")
    suspend fun exportWalletSendCode(): ApiResponse<ExportWalletSendCodeResponse>

    @POST("users/me/wallet/export/verify-code")
    suspend fun exportWalletVerifyCode(@Body request: ExportWalletVerifyCodeRequest): ApiResponse<WalletSecretsResponse>

    @POST("users/me/wallet/send/send-code")
    suspend fun sendFundsSendCode(@Body request: SendFundsSendCodeRequest): ApiResponse<ExportWalletSendCodeResponse>

    @POST("users/me/wallet/send/confirm")
    suspend fun sendFundsConfirm(@Body request: SendFundsConfirmRequest): ApiResponse<SendFundsResponse>

    // ==================== Appointments ====================

    @GET("appointments")
    suspend fun getAppointments(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("status") status: String? = null,
        @Query("startDate") startDate: String? = null,
        @Query("endDate") endDate: String? = null,
        @Query("categoryId") categoryId: String? = null,
        @Query("providerId") providerId: String? = null
    ): ApiResponse<AppointmentListResponse>

    @GET("appointments/{id}")
    suspend fun getAppointment(@Path("id") id: String): ApiResponse<Appointment>

    @POST("appointments")
    suspend fun createAppointment(@Body request: CreateAppointmentRequest): ApiResponse<Appointment>

    @PUT("appointments/{id}")
    suspend fun updateAppointment(
        @Path("id") id: String,
        @Body request: UpdateAppointmentRequest
    ): ApiResponse<Appointment>

    @DELETE("appointments/{id}")
    suspend fun deleteAppointment(@Path("id") id: String): ApiResponse<MessageResponse>

    // ==================== Providers ====================

    @GET("providers")
    suspend fun getProviders(
        @Query("search") search: String? = null,
        @Query("category") category: String? = null,
        @Query("favorite") favorite: Boolean? = null
    ): ApiResponse<ProviderListResponse>

    @GET("providers/{id}")
    suspend fun getProvider(@Path("id") id: String): ApiResponse<Provider>

    @POST("providers")
    suspend fun createProvider(@Body request: CreateProviderRequest): ApiResponse<Provider>

    @PUT("providers/{id}")
    suspend fun updateProvider(
        @Path("id") id: String,
        @Body request: UpdateProviderRequest
    ): ApiResponse<Provider>

    @DELETE("providers/{id}")
    suspend fun deleteProvider(@Path("id") id: String): ApiResponse<MessageResponse>

    @PATCH("providers/{id}/favorite")
    suspend fun toggleProviderFavorite(@Path("id") id: String): ApiResponse<MessageResponse>

    // ==================== Categories ====================

    @GET("categories")
    suspend fun getCategories(): ApiResponse<CategoryListResponse>

    @GET("categories/{id}")
    suspend fun getCategory(@Path("id") id: String): ApiResponse<Category>

    @POST("categories")
    suspend fun createCategory(@Body request: CreateCategoryRequest): ApiResponse<Category>

    @PUT("categories/{id}")
    suspend fun updateCategory(
        @Path("id") id: String,
        @Body request: UpdateCategoryRequest
    ): ApiResponse<Category>

    @DELETE("categories/{id}")
    suspend fun deleteCategory(@Path("id") id: String): ApiResponse<MessageResponse>

    // ==================== AI Booking ====================

    @GET("booking/pre-check")
    suspend fun bookingPreCheck(): BookingPreCheckResponse

    @POST("booking/approve-escrow")
    suspend fun approveEscrow(): ApiResponse<ApproveEscrowResponse>

    @POST("booking/request")
    suspend fun createBookingRequest(@Body request: CreateBookingRequest): ApiResponse<BookingRequestResponse>

    @GET("booking/requests")
    suspend fun getBookingRequests(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
        @Query("status") status: String? = null
    ): ApiResponse<BookingRequestListResponse>

    @GET("booking/request/{id}")
    suspend fun getBookingRequest(@Path("id") id: String): ApiResponse<BookingRequest>

    @POST("booking/request/{id}/cancel")
    suspend fun cancelBookingRequest(
        @Path("id") id: String,
        @Body request: CancelBookingRequest
    ): ApiResponse<MessageResponse>

    @POST("booking/request/{id}/reschedule")
    suspend fun rescheduleBookingRequest(
        @Path("id") id: String,
        @Body request: RescheduleBookingRequest
    ): ApiResponse<BookingRequest>

    @POST("booking/request/{id}/retry")
    suspend fun retryBookingRequest(
        @Path("id") id: String,
        @Body request: RetryBookingRequest
    ): ApiResponse<BookingRequest>

    // ==================== Search ====================

    @GET("search/providers")
    suspend fun searchProviders(
        @Query("q") query: String,
        @Query("zipcode") location: String? = null,
        @Query("type") serviceType: String? = null,
        @Query("radius") radius: Int? = 5000
    ): ApiResponse<ProviderSearchResponse>

    @GET("search/provider/{placeId}")
    suspend fun getPlaceDetails(
        @Path("placeId") placeId: String
    ): ApiResponse<PlaceDetailsResponse>

    // ==================== Subscriptions ====================

    @GET("subscription/status")
    suspend fun getSubscriptionStatus(): ApiResponse<SubscriptionStatusResponse>

    @GET("subscription/status")
    suspend fun getSubscriptionStatusWithWallet(@Query("wallet") wallet: String): ApiResponse<SubscriptionStatusResponse>

    @GET("subscription/plans")
    suspend fun getSubscriptionPlans(): ApiResponse<SubscriptionPlansResponse>

    @POST("subscription/apple/verify")
    suspend fun verifyAppleReceipt(@Body request: Map<String, String>): ApiResponse<SubscriptionInfo>

    @POST("subscription/crypto/link-wallet")
    suspend fun linkCryptoWallet(@Body request: Map<String, String>): ApiResponse<MessageResponse>

    @GET("subscription/crypto/price")
    suspend fun getCryptoPrice(): ApiResponse<CryptoPriceResponse>

    @POST("subscription/crypto/pay")
    suspend fun payCrypto(@Body request: Map<String, String>): ApiResponse<CryptoPayResponse>

    @POST("subscription/nft/mint")
    suspend fun mintNFT(@Body request: Map<String, @JvmSuppressWildcards Any>): ApiResponse<CryptoPayResponse>

    @GET("subscription/nft/status")
    suspend fun getNFTStatus(): ApiResponse<NFTStatusData>

    @POST("subscription/nft/verify-purchase")
    suspend fun verifyNFTPurchase(@Body request: Map<String, String>): ApiResponse<NFTVerifyResponse>

    @POST("subscription/crypto/verify")
    suspend fun verifyCryptoPayment(@Body request: Map<String, String>): ApiResponse<SubscriptionInfo>

    @POST("subscription/crypto/buy-calls")
    suspend fun buyCryptoCallPack(@Body request: Map<String, String>): ApiResponse<SubscriptionInfo>

    // ==================== Integrations ====================

    @POST("integrations/google/token")
    suspend fun exchangeGoogleToken(@Body request: Map<String, String>): ApiResponse<MessageResponse>

    @POST("integrations/google/refresh")
    suspend fun refreshGoogleToken(): ApiResponse<MessageResponse>

    @POST("integrations/google/revoke")
    suspend fun revokeGoogleCalendar(): ApiResponse<MessageResponse>

    companion object {
        private const val TAG = "ApiService"
        private const val BASE_URL = "https://backend-production-5aa0.up.railway.app/api/"

        /**
         * Create Retrofit API service instance with automatic 401 token refresh
         */
        fun create(
            baseUrl: String = BASE_URL,
            tokenManager: TokenManager
        ): ApiService {
            val gson = Gson()

            // Logging interceptor for debugging
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }

            // Auth interceptor to add JWT token
            val authInterceptor = okhttp3.Interceptor { chain ->
                val originalRequest = chain.request()
                val token = tokenManager.getAccessToken()

                val newRequest = if (token != null) {
                    originalRequest.newBuilder()
                        .header("Authorization", "Bearer $token")
                        .build()
                } else {
                    originalRequest
                }

                val response = chain.proceed(newRequest)

                // Handle 401 — try to refresh token and retry (matching iOS APIService behavior)
                if (response.code == 401 && token != null) {
                    val refreshToken = tokenManager.getRefreshToken()
                    if (refreshToken != null) {
                        Log.d(TAG, "Got 401, attempting token refresh...")
                        response.close()

                        try {
                            val refreshBody = gson.toJson(mapOf("refreshToken" to refreshToken))
                                .toRequestBody("application/json".toMediaType())
                            val refreshRequest = Request.Builder()
                                .url("${baseUrl}auth/refresh")
                                .post(refreshBody)
                                .build()

                            // Use a bare client for the refresh call (no auth interceptor)
                            val refreshClient = OkHttpClient.Builder()
                                .connectTimeout(10, TimeUnit.SECONDS)
                                .readTimeout(10, TimeUnit.SECONDS)
                                .build()
                            val refreshResponse = refreshClient.newCall(refreshRequest).execute()
                            val refreshBodyStr = refreshResponse.body?.string()

                            if (refreshResponse.isSuccessful && refreshBodyStr != null) {
                                val refreshResult = gson.fromJson(refreshBodyStr, ApiResponse::class.java)
                                @Suppress("UNCHECKED_CAST")
                                val data = refreshResult.data as? Map<String, Any>
                                val newAccessToken = data?.get("token") as? String
                                val newRefreshToken = data?.get("refreshToken") as? String

                                if (newAccessToken != null && newRefreshToken != null) {
                                    Log.d(TAG, "Token refreshed successfully, retrying request")
                                    tokenManager.saveTokens(newAccessToken, newRefreshToken)

                                    // Retry original request with new token
                                    val retryRequest = originalRequest.newBuilder()
                                        .header("Authorization", "Bearer $newAccessToken")
                                        .build()
                                    return@Interceptor chain.proceed(retryRequest)
                                }
                            }
                            Log.w(TAG, "Token refresh failed, clearing tokens")
                            tokenManager.clearTokens()
                        } catch (e: Exception) {
                            Log.e(TAG, "Token refresh exception", e)
                            tokenManager.clearTokens()
                        }

                        // Return a new response since we closed the original
                        val retryRequest = originalRequest.newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                        return@Interceptor chain.proceed(retryRequest)
                    }
                }

                response
            }

            // OkHttp client
            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()

            // Retrofit instance
            val retrofit = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()

            return retrofit.create(ApiService::class.java)
        }
    }
}

/**
 * Subscription plan data model
 */
data class SubscriptionPlan(
    val id: String = "",
    val name: String = "",
    val tier: String = "",
    val callsPerMonth: Int = 0,
    val price: Double = 0.0,
    val currency: String = "USD",
    val features: List<String> = emptyList(),
    val appleProductId: String? = null,
    val googleProductId: String? = null
)
