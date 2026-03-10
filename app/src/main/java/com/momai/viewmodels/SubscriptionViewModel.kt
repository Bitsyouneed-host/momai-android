package com.momai.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.MomAIApplication
import com.momai.models.*
import com.momai.services.ApiService
import com.momai.wallet.ContractHelper
import com.reown.appkit.client.AppKit
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigInteger
import javax.inject.Inject

@HiltViewModel
class SubscriptionViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    companion object {
        private const val TAG = "SubscriptionVM"
    }

    private val _subscriptionStatus = MutableStateFlow<SubscriptionStatusResponse?>(null)
    val subscriptionStatus: StateFlow<SubscriptionStatusResponse?> = _subscriptionStatus.asStateFlow()

    private val _plans = MutableStateFlow<SubscriptionPlansResponse?>(null)
    val plans: StateFlow<SubscriptionPlansResponse?> = _plans.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        fetchSubscriptionStatus()
    }

    fun fetchSubscriptionStatus() {
        viewModelScope.launch {
            try {
                Log.d(TAG, "Fetching subscription status...")
                val response = apiService.getSubscriptionStatus()
                if (response.success && response.data != null) {
                    Log.d(TAG, "Subscription: tier=${response.data.tier}, " +
                            "calls=${response.data.calls?.used}/${response.data.calls?.limit}, " +
                            "tokens=${response.data.tokens?.balance}")
                    _subscriptionStatus.value = response.data

                    // Always check on-chain state (NFT + MOMAI tokens)
                    checkOnChainState(response.data)
                } else {
                    Log.w(TAG, "Subscription status failed: ${response.error}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch subscription status", e)
            }
        }
    }

    private suspend fun checkOnChainState(backendData: SubscriptionStatusResponse) {
        try {
            // Get wallet address - try AppKit first, then backend wallet info
            var address: String? = null
            var source = "none"

            // Try AppKit (external wallet)
            try {
                if (MomAIApplication.isAppKitReady) {
                    address = AppKit.getAccount()?.address
                    if (address != null) source = "appkit"
                } else {
                    Log.d(TAG, "AppKit not ready, skipping")
                }
            } catch (e: Throwable) {
                Log.d(TAG, "AppKit address failed: ${e.message}")
            }

            // Fallback to backend wallet info
            if (address == null) {
                try {
                    val walletResponse = apiService.getWalletInfo()
                    address = walletResponse.data?.wallet?.address
                    if (address != null) source = "backend"
                } catch (e: Throwable) {
                    Log.d(TAG, "Backend wallet info failed: ${e.message}")
                }
            }

            if (address == null) {
                Log.w(TAG, "No wallet address found for on-chain check")
                return
            }
            Log.d(TAG, "On-chain check using address=$address (source=$source)")

            withContext(Dispatchers.IO) {
                // Check NFT ownership
                val nftBalance = try {
                    ContractHelper.getNftBalance(address)
                } catch (_: Throwable) { BigInteger.ZERO }
                Log.d(TAG, "On-chain NFT balance for $address: $nftBalance")

                // Check MOMAI token balance (18 decimals, 1 token = 1 call)
                val momaiRaw = try {
                    ContractHelper.getMomaiTokenBalance(address)
                } catch (_: Throwable) { BigInteger.ZERO }
                val momaiTokens = momaiRaw.divide(BigInteger("1000000000000000000")).toInt()
                Log.d(TAG, "On-chain MOMAI balance for $address: $momaiTokens tokens")

                // Build updated status
                var updated = backendData

                // Override displayed tier if on-chain NFT found and backend says free
                if (nftBalance > BigInteger.ZERO && updated.tier == "free") {
                    Log.d(TAG, "On-chain NFT found but backend says free — user should tap Verify Season Pass")
                    updated = updated.copy(tier = "pro", status = "active")
                }

                // Override token balance with on-chain value if higher
                val backendTokens = updated.tokens?.balance ?: 0
                if (momaiTokens > backendTokens) {
                    Log.d(TAG, "On-chain MOMAI tokens ($momaiTokens) > backend ($backendTokens), using on-chain")
                    updated = updated.copy(
                        tokens = updated.tokens?.copy(balance = momaiTokens)
                            ?: SubscriptionTokenInfo(balance = momaiTokens, useTokenSystem = true)
                    )
                }

                if (updated != backendData) {
                    _subscriptionStatus.value = updated
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check on-chain state", e)
        }
    }

    /**
     * Manual verify for external wallets — checks on-chain NFT and tells backend to mint MOMAI tokens.
     */
    fun verifyExternalPass(onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val address = try {
                    if (MomAIApplication.isAppKitReady) AppKit.getAccount()?.address else null
                } catch (_: Throwable) { null }

                if (address == null) {
                    onResult("No external wallet connected")
                    return@launch
                }

                Log.d(TAG, "Verifying external pass for $address")

                // Check on-chain NFT balance first
                val nftBalance = withContext(Dispatchers.IO) {
                    try { ContractHelper.getNftBalance(address) } catch (_: Throwable) { BigInteger.ZERO }
                }

                if (nftBalance <= BigInteger.ZERO) {
                    onResult("No Season Pass found on-chain")
                    return@launch
                }

                Log.d(TAG, "NFT found on-chain! Telling backend to sync and mint tokens...")

                // Tell backend about this wallet — triggers NFT discovery + MOMAI token mint
                val response = apiService.getSubscriptionStatusWithWallet(address)
                if (response.success && response.data != null) {
                    _subscriptionStatus.value = response.data
                    val tier = response.data.tier
                    val tokens = response.data.tokens?.balance ?: 0
                    if (tier != "free") {
                        onResult("Pass verified! Tier: ${tier.replaceFirstChar { it.uppercase() }}, $tokens MOMAI tokens")
                    } else {
                        onResult("NFT found on-chain but backend sync pending. Try again.")
                    }
                } else {
                    onResult(response.error ?: "Verification failed")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Verify external pass failed", e)
                onResult("Error: ${e.message}")
            }
        }
    }

    fun fetchPlans() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                val response = apiService.getSubscriptionPlans()
                if (response.success && response.data != null) {
                    _plans.value = response.data
                } else {
                    _error.value = response.error ?: "Failed to load plans"
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
