package com.momai.viewmodels

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.momai.MomAIApplication
import com.momai.models.PlanInfo
import com.momai.models.WalletDetailInfo
import com.momai.services.ApiService
import com.momai.wallet.ContractHelper
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal
import com.reown.appkit.client.models.request.Request as AppKitRequest
import com.reown.appkit.client.models.request.SentRequestResult
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.math.BigInteger
import retrofit2.HttpException
import javax.inject.Inject

@HiltViewModel
class PaymentViewModel @Inject constructor(
    private val apiService: ApiService,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    companion object {
        private const val TAG = "PaymentVM"

        // Known wallet package names for auto-redirect
        private val WALLET_PACKAGES = listOf(
            "com.avaxwallet" to "https://core.app/wc",           // Core Wallet
            "io.metamask" to "metamask://wc",                     // MetaMask
            "com.wallet.crypto.trustapp" to "trust://wc",         // Trust Wallet
            "org.toshi" to "cbwallet://wc",                       // Coinbase Wallet
        )
    }

    private val _selectedPlan = MutableStateFlow<PlanInfo?>(null)
    val selectedPlan: StateFlow<PlanInfo?> = _selectedPlan.asStateFlow()

    private val _walletInfo = MutableStateFlow<WalletDetailInfo?>(null)
    val walletInfo: StateFlow<WalletDetailInfo?> = _walletInfo.asStateFlow()

    private val _avaxBalance = MutableStateFlow("0")
    val avaxBalance: StateFlow<String> = _avaxBalance.asStateFlow()

    private val _usdtBalance = MutableStateFlow("0")
    val usdtBalance: StateFlow<String> = _usdtBalance.asStateFlow()

    private val _avaxPrice = MutableStateFlow(0.0)
    val avaxPrice: StateFlow<Double> = _avaxPrice.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isPaying = MutableStateFlow(false)
    val isPaying: StateFlow<Boolean> = _isPaying.asStateFlow()

    private val _paymentSuccess = MutableStateFlow(false)
    val paymentSuccess: StateFlow<Boolean> = _paymentSuccess.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Multi-step status for external wallet flow
    private val _paymentStep = MutableStateFlow("")
    val paymentStep: StateFlow<String> = _paymentStep.asStateFlow()

    // Pending transaction result from AppKit delegate
    private var pendingTxResult: CompletableDeferred<String>? = null

    /**
     * AppKit delegate callback for session request responses.
     * Must be called from the AppKit delegate set up in PaymentScreen.
     */
    fun onSessionRequestResponse(response: Modal.Model.SessionRequestResponse) {
        when (val result = response.result) {
            is Modal.Model.JsonRpcResponse.JsonRpcResult -> {
                val txHash = result.result?.toString()?.trim()?.removeSurrounding("\"") ?: ""
                Log.d(TAG, "AppKit tx response: $txHash")
                if (txHash.isNotEmpty()) {
                    pendingTxResult?.complete(txHash)
                } else {
                    pendingTxResult?.completeExceptionally(Exception("Empty transaction hash"))
                }
            }
            is Modal.Model.JsonRpcResponse.JsonRpcError -> {
                Log.e(TAG, "AppKit tx error: ${result.message} (code: ${result.code})")
                pendingTxResult?.completeExceptionally(Exception(result.message))
            }
        }
    }

    fun loadPlan(planId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val response = apiService.getSubscriptionPlans()
                if (response.success && response.data != null) {
                    _selectedPlan.value = response.data.plans.find { it.id == planId }
                    if (_selectedPlan.value == null) {
                        _error.value = "Plan not found"
                    }
                } else {
                    _error.value = response.error ?: "Failed to load plan"
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load plan", e)
                _error.value = e.message ?: "An error occurred"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadWalletInfo() {
        viewModelScope.launch {
            try {
                val response = apiService.getWalletInfo()

                // Check for AppKit external wallet first
                val appKitAddress = try {
                    if (MomAIApplication.isAppKitReady) AppKit.getAccount()?.address else null
                } catch (_: Throwable) { null }

                if (response.success && response.data != null) {
                    _walletInfo.value = response.data.wallet
                    _avaxBalance.value = response.data.nativeBalance?.balance ?: "0"
                    _usdtBalance.value = response.data.usdtBalance?.balance ?: "0"
                    Log.d(TAG, "Wallet: ${response.data.wallet?.address}, isGenerated=${response.data.wallet?.isGenerated}, provider=${response.data.wallet?.provider}")
                    Log.d(TAG, "Balances: AVAX=${_avaxBalance.value}, USDT=${_usdtBalance.value}")

                    val effectiveAddress = appKitAddress ?: response.data.wallet?.address

                    val isExternal = response.data.wallet?.isGenerated == false ||
                        response.data.wallet?.provider == "external" ||
                        appKitAddress != null

                    if (isExternal && effectiveAddress != null) {
                        Log.d(TAG, "External wallet detected: $effectiveAddress (backend shows ${response.data.wallet?.address})")
                        _walletInfo.value = (response.data.wallet ?: WalletDetailInfo()).copy(
                            address = effectiveAddress,
                            provider = "external",
                            isGenerated = false
                        )
                        fetchExternalBalances(effectiveAddress)
                    } else if (effectiveAddress != null) {
                        checkNftOwnership(effectiveAddress)
                    }
                }

                // Fallback: if backend returned no wallet but AppKit is connected, create a minimal wallet info
                if (_walletInfo.value == null && appKitAddress != null) {
                    Log.d(TAG, "Backend wallet null but AppKit connected: $appKitAddress")
                    _walletInfo.value = WalletDetailInfo(
                        address = appKitAddress,
                        provider = "external",
                        isGenerated = false
                    )
                    fetchExternalBalances(appKitAddress)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load wallet info", e)
                // Even on error, check if AppKit wallet is available
                val appKitAddress = try {
                    if (MomAIApplication.isAppKitReady) AppKit.getAccount()?.address else null
                } catch (_: Throwable) { null }
                if (_walletInfo.value == null && appKitAddress != null) {
                    Log.d(TAG, "API failed but AppKit connected: $appKitAddress")
                    _walletInfo.value = WalletDetailInfo(
                        address = appKitAddress,
                        provider = "external",
                        isGenerated = false
                    )
                    fetchExternalBalances(appKitAddress)
                }
            }
        }
    }

    private val _hasNFT = MutableStateFlow(false)
    val hasNFT: StateFlow<Boolean> = _hasNFT.asStateFlow()

    private suspend fun checkNftOwnership(address: String) {
        try {
            withContext(Dispatchers.IO) {
                val nftBalance = ContractHelper.getNftBalance(address)
                _hasNFT.value = nftBalance > BigInteger.ZERO
                Log.d(TAG, "NFT balance for $address: $nftBalance, hasNFT=${_hasNFT.value}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to check NFT ownership", e)
        }
    }

    private suspend fun fetchExternalBalances(address: String) {
        try {
            withContext(Dispatchers.IO) {
                // Fetch AVAX balance via RPC
                val avaxWei = ContractHelper.getAvaxBalance(address)
                val avaxFormatted = java.math.BigDecimal(avaxWei).divide(java.math.BigDecimal("1000000000000000000")).toPlainString()
                _avaxBalance.value = avaxFormatted
                Log.d(TAG, "External AVAX balance: $avaxFormatted")

                // Fetch USDT balance via RPC
                val usdtRaw = ContractHelper.getUsdtBalance(address)
                val usdtFormatted = java.math.BigDecimal(usdtRaw).divide(java.math.BigDecimal("1000000")).toPlainString()
                _usdtBalance.value = usdtFormatted
                Log.d(TAG, "External USDT balance: $usdtFormatted")

                // Check NFT ownership
                val nftBalance = ContractHelper.getNftBalance(address)
                _hasNFT.value = nftBalance > BigInteger.ZERO
                Log.d(TAG, "External NFT balance: $nftBalance, hasNFT=${_hasNFT.value}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch external balances", e)
        }
    }

    fun fetchCryptoPrice() {
        viewModelScope.launch {
            try {
                val response = apiService.getCryptoPrice()
                if (response.success && response.data != null) {
                    _avaxPrice.value = response.data.avaxPrice
                    Log.d(TAG, "AVAX price: ${response.data.avaxPrice}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch crypto price", e)
            }
        }
    }

    fun pay(planId: String, tokenType: String, durationMonths: Int = 1) {
        try {
            val wallet = _walletInfo.value
            // Determine if this is an external wallet:
            // 1. isGenerated == false (backend marks external wallets)
            // 2. provider == "external" (fallback check)
            // 3. AppKit has an active connected session
            val hasAppKitSession = try {
                MomAIApplication.isAppKitReady && AppKit.getAccount()?.address != null
            } catch (t: Throwable) {
                Log.e(TAG, "AppKit.getAccount() check failed", t)
                false
            }
            val isExternal = wallet?.isGenerated == false ||
                wallet?.provider == "external" ||
                hasAppKitSession

            Log.d(TAG, "pay(): isGenerated=${wallet?.isGenerated}, provider=${wallet?.provider}, hasAppKitSession=$hasAppKitSession, isExternal=$isExternal")

            if (isExternal) {
                payExternal(planId, tokenType, durationMonths)
            } else {
                payBackend(planId, tokenType, durationMonths)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "FATAL: pay() crashed", t)
            _error.value = "Payment error: ${t.message}"
            _isPaying.value = false
        }
    }

    /**
     * Backend-managed wallet: backend signs and broadcasts the transaction
     */
    private fun payBackend(planId: String, tokenType: String, durationMonths: Int) {
        viewModelScope.launch {
            _isPaying.value = true
            _error.value = null
            _paymentStep.value = "Processing payment..."
            try {
                val tier = if (planId == "pro_plus") 2 else 1
                val request = mapOf<String, Any>(
                    "tier" to tier,
                    "durationMonths" to durationMonths,
                    "chain" to "avalancheFuji",
                    "tokenType" to tokenType
                )
                Log.d(TAG, "Initiating backend NFT mint: tier=$tier, duration=$durationMonths, token=$tokenType")
                val response = apiService.mintNFT(request)
                if (response.success) {
                    Log.d(TAG, "Mint successful! txHash=${response.data?.txHash}")
                    _paymentSuccess.value = true
                } else {
                    _error.value = response.error ?: "Payment failed"
                }
            } catch (e: HttpException) {
                val errorMsg = parseHttpError(e) ?: "Payment failed (${e.code()})"
                Log.e(TAG, "Backend mint HTTP error: $errorMsg", e)
                _error.value = errorMsg
            } catch (e: Exception) {
                Log.e(TAG, "Backend mint exception", e)
                _error.value = e.message ?: "Payment failed"
            } finally {
                _isPaying.value = false
                _paymentStep.value = ""
            }
        }
    }

    /**
     * External wallet: sign transactions via AppKit, then verify on backend
     */
    private fun payExternal(planId: String, tokenType: String, durationMonths: Int) {
        val handler = kotlinx.coroutines.CoroutineExceptionHandler { _, throwable ->
            Log.e(TAG, "UNCAUGHT in payExternal coroutine: ${throwable.message}", throwable)
            _error.value = "Payment crashed: ${throwable.message}"
            _isPaying.value = false
            _paymentStep.value = ""
        }

        viewModelScope.launch(handler) {
            _isPaying.value = true
            _error.value = null

            try {
                if (!MomAIApplication.isAppKitReady) {
                    throw Exception("Wallet not connected. Please reconnect your wallet.")
                }

                val tier = if (planId == "pro_plus") 2 else 1

                // getAccount() must be called safely — it throws if engine not initialized
                val fromAddress = try {
                    AppKit.getAccount()?.address
                } catch (t: Throwable) {
                    Log.e(TAG, "AppKit.getAccount() failed: ${t.message}", t)
                    null
                } ?: throw Exception("No connected wallet. Please reconnect your wallet.")

                Log.d(TAG, "External wallet payment: tier=$tier, duration=$durationMonths, token=$tokenType, from=$fromAddress")

                _paymentStep.value = "Getting price from contract..."

                if (tokenType == "usdt") {
                    payExternalUSDT(fromAddress, tier, durationMonths)
                } else {
                    payExternalAVAX(fromAddress, tier, durationMonths)
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                Log.w(TAG, "Payment coroutine cancelled", e)
                _error.value = "Payment cancelled"
                throw e // Must rethrow CancellationException
            } catch (t: Throwable) {
                val msg = t.message ?: "Payment failed"
                Log.e(TAG, "External payment error: $msg", t)
                if (msg.contains("rejected", ignoreCase = true) || msg.contains("cancelled", ignoreCase = true)) {
                    _error.value = "Transaction cancelled"
                } else if (msg.contains("redirect", ignoreCase = true)) {
                    _error.value = "Please switch to your wallet app to confirm the transaction"
                } else if (msg.contains("InvalidSession", ignoreCase = true) || msg.contains("No active", ignoreCase = true)) {
                    _error.value = "Wallet session expired. Please reconnect your wallet."
                } else {
                    _error.value = msg
                }
            } finally {
                _isPaying.value = false
                _paymentStep.value = ""
            }
        }
    }

    private suspend fun payExternalAVAX(fromAddress: String, tier: Int, durationMonths: Int) {
        // 1. Get on-chain AVAX price
        _paymentStep.value = "Getting price..."
        val price = ContractHelper.getPrice(tier, durationMonths)
        Log.d(TAG, "AVAX price from contract: $price wei")

        // Record NFT balance before mint attempt
        val nftBalanceBefore = withContext(Dispatchers.IO) {
            try { ContractHelper.getNftBalance(fromAddress) } catch (_: Throwable) { BigInteger.ZERO }
        }

        // 2. Send publicMint tx via AppKit
        _paymentStep.value = "Confirm in your wallet..."
        val mintData = ContractHelper.encodePublicMintData(tier, durationMonths)
        val txHash = sendAppKitTransactionWithTimeout(
            from = fromAddress,
            to = ContractHelper.NFT_CONTRACT,
            data = mintData,
            value = ContractHelper.toHexValue(price)
        )
        Log.d(TAG, "Mint tx result: $txHash")

        // 3. Wait for mint confirmation on-chain, then show success
        if (txHash != null) {
            Log.d(TAG, "Got tx hash: $txHash, waiting for on-chain confirmation...")
        }
        _paymentStep.value = "Checking for mint on-chain..."
        val minted = pollForNftMint(fromAddress, nftBalanceBefore)
        if (minted) {
            Log.d(TAG, "NFT mint confirmed on-chain!")
            _paymentSuccess.value = true
        } else {
            throw Exception("Mint not confirmed. Please check your wallet and try again.")
        }
    }

    private suspend fun payExternalUSDT(fromAddress: String, tier: Int, durationMonths: Int) {
        // 1. Get on-chain USDT price
        _paymentStep.value = "Getting price..."
        val usdtPrice = ContractHelper.getUSDPrice(tier, durationMonths)
        Log.d(TAG, "USDT price from contract: $usdtPrice (6 decimals)")

        // Record NFT balance before mint attempt
        val nftBalanceBefore = withContext(Dispatchers.IO) {
            try { ContractHelper.getNftBalance(fromAddress) } catch (_: Throwable) { BigInteger.ZERO }
        }
        Log.d(TAG, "NFT balance before: $nftBalanceBefore")

        // 2. Check allowance
        _paymentStep.value = "Checking allowance..."
        val allowance = ContractHelper.getAllowance(fromAddress)
        Log.d(TAG, "Current USDT allowance: $allowance")

        // 3. Approve if needed
        if (allowance < usdtPrice) {
            _paymentStep.value = "Approve USDT in your wallet..."
            val approveData = ContractHelper.encodeApproveData(ContractHelper.NFT_CONTRACT, usdtPrice)
            val approveTxHash = sendAppKitTransactionWithTimeout(
                from = fromAddress,
                to = ContractHelper.USDT_CONTRACT,
                data = approveData,
                value = "0x0"
            )
            Log.d(TAG, "Approve tx result: $approveTxHash")

            // Wait for approval to be mined then verify
            _paymentStep.value = "Waiting for approval..."
            waitForAllowance(fromAddress, usdtPrice)
        }

        // 4. Send publicMintWithUSDT tx
        _paymentStep.value = "Confirm mint in your wallet..."
        val mintData = ContractHelper.encodePublicMintWithUSDTData(tier, durationMonths)
        val mintTxHash = sendAppKitTransactionWithTimeout(
            from = fromAddress,
            to = ContractHelper.NFT_CONTRACT,
            data = mintData,
            value = "0x0"
        )
        Log.d(TAG, "MintWithUSDT tx result: $mintTxHash")

        // 5. Wait for mint confirmation on-chain, then show success
        if (mintTxHash != null) {
            Log.d(TAG, "Got tx hash: $mintTxHash, waiting for on-chain confirmation...")
        }
        _paymentStep.value = "Checking for mint on-chain..."
        val minted = pollForNftMint(fromAddress, nftBalanceBefore)
        if (minted) {
            Log.d(TAG, "NFT mint confirmed on-chain!")
            _paymentSuccess.value = true
        } else {
            throw Exception("Mint not confirmed. If you approved in your wallet, try again — approval is saved.")
        }
    }

    private suspend fun sendAppKitTransaction(
        from: String,
        to: String,
        data: String,
        value: String
    ): String {
        if (!MomAIApplication.isAppKitReady) {
            throw Exception("Wallet not connected. Please reconnect.")
        }

        // Verify we have an active session before sending
        val account = try { AppKit.getAccount() } catch (e: Exception) { null }
        if (account == null) {
            throw Exception("No active wallet session. Please reconnect your wallet.")
        }

        val deferred = CompletableDeferred<String>()
        pendingTxResult = deferred

        val params = """[{"from":"$from","to":"$to","data":"$data","value":"$value"}]"""

        Log.d(TAG, "Sending AppKit request: eth_sendTransaction to=$to value=$value data=${data.take(10)}...")
        Log.d(TAG, "Full params: $params")

        // AppKit.request() must be called on the main thread
        withContext(Dispatchers.Main) {
            try {
                AppKit.request(
                    request = AppKitRequest(
                        method = "eth_sendTransaction",
                        params = params
                    ),
                    onSuccess = { result ->
                        Log.d(TAG, "AppKit request sent successfully (requestId=${(result as? SentRequestResult.WalletConnect)?.requestId}), waiting for wallet...")
                        _paymentStep.value = "Confirm in your wallet..."
                        // Auto-open the wallet app
                        openConnectedWallet()
                    },
                    onError = { throwable ->
                        val msg = throwable.message ?: ""
                        // "Please redirect to a wallet manually" means the tx WAS sent
                        // via relay but the SDK can't auto-open the wallet app.
                        // Don't fail — open the wallet ourselves and keep waiting.
                        if (msg.contains("redirect", ignoreCase = true)) {
                            Log.w(TAG, "SDK redirect failed, opening wallet manually")
                            _paymentStep.value = "Confirm in your wallet..."
                            openConnectedWallet()
                            // DON'T complete the deferred — keep waiting for the response
                        } else {
                            Log.e(TAG, "AppKit request failed: ${throwable.message}", throwable)
                            if (!deferred.isCompleted) {
                                deferred.completeExceptionally(throwable)
                            }
                        }
                    }
                )
            } catch (t: Throwable) {
                Log.e(TAG, "AppKit.request() threw: ${t.message}", t)
                if (!deferred.isCompleted) {
                    deferred.completeExceptionally(Exception(t.message ?: "AppKit request failed", t))
                }
            }
        }

        return deferred.await()
    }

    /**
     * Send a transaction via AppKit with a timeout. Returns the tx hash or null if timed out.
     * A null result means the tx was sent to the wallet but we didn't get a response back.
     */
    private suspend fun sendAppKitTransactionWithTimeout(
        from: String, to: String, data: String, value: String
    ): String? {
        return try {
            withTimeout(120_000L) { // 2 minute timeout
                sendAppKitTransaction(from, to, data, value)
            }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Transaction response timed out — will poll on-chain")
            pendingTxResult = null // Clear the hanging deferred
            null
        }
    }

    /**
     * Poll until USDT allowance is sufficient (max 30s)
     */
    private suspend fun waitForAllowance(owner: String, required: BigInteger) {
        repeat(15) {
            kotlinx.coroutines.delay(2000)
            val current = try {
                withContext(Dispatchers.IO) { ContractHelper.getAllowance(owner) }
            } catch (_: Throwable) { BigInteger.ZERO }
            Log.d(TAG, "Allowance poll: $current / $required")
            if (current >= required) return
        }
        // If still not enough, continue anyway — the mint tx will fail if allowance is insufficient
        Log.w(TAG, "Allowance not confirmed after polling, proceeding anyway")
    }

    /**
     * Poll on-chain to detect if an NFT was minted (max 60s).
     * Compares current NFT balance to the balance before the mint attempt.
     */
    private suspend fun pollForNftMint(address: String, balanceBefore: BigInteger): Boolean {
        _paymentStep.value = "Waiting for confirmation..."
        repeat(30) {
            kotlinx.coroutines.delay(2000)
            val current = try {
                withContext(Dispatchers.IO) { ContractHelper.getNftBalance(address) }
            } catch (_: Throwable) { balanceBefore }
            Log.d(TAG, "NFT balance poll: before=$balanceBefore, current=$current")
            if (current > balanceBefore) return true
        }
        return false
    }

    /**
     * Try to open the connected wallet app.
     * First tries the session's redirect URI, then falls back to known wallet packages.
     */
    private fun openConnectedWallet() {
        try {
            // Try session redirect first
            val session = AppKit.getActiveSession()
            val redirect = session?.redirect
            if (!redirect.isNullOrEmpty()) {
                Log.d(TAG, "Opening wallet via session redirect: $redirect")
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(redirect))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
                return
            }

            // Fallback: try known wallet packages
            val pm = appContext.packageManager
            for ((packageName, deepLink) in WALLET_PACKAGES) {
                try {
                    pm.getPackageInfo(packageName, 0)
                    // Package is installed — open it
                    Log.d(TAG, "Opening wallet via package: $packageName")
                    val launchIntent = pm.getLaunchIntentForPackage(packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        appContext.startActivity(launchIntent)
                        return
                    }
                } catch (_: Exception) {
                    // Package not installed, try next
                }
            }

            Log.w(TAG, "No known wallet app found to open")
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to open wallet app: ${t.message}", t)
        }
    }

    private fun parseHttpError(e: HttpException): String? {
        return try {
            val body = e.response()?.errorBody()?.string()
            if (body != null) {
                val json = org.json.JSONObject(body)
                json.optString("message", null as String?) ?: json.optString("error", null as String?)
            } else null
        } catch (_: Exception) { null }
    }
}
