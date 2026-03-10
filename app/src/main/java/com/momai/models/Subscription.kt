package com.momai.models

/**
 * Response from GET /subscription/status
 */
data class SubscriptionStatusResponse(
    val tier: String = "free",
    val status: String = "none",
    val paymentProvider: String? = null,
    val canUsePlatformAI: Boolean = false,
    val calls: CallUsageInfo? = null,
    val tokens: SubscriptionTokenInfo? = null,
    val currentPeriod: PeriodInfo? = null,
    val isByok: Boolean = false
)

data class CallUsageInfo(
    val used: Int = 0,
    val limit: Int = 0,
    val bonus: Int = 0,
    val remaining: Int = 0,
    val resetDate: String? = null
)

data class SubscriptionTokenInfo(
    val balance: Int = 0,
    val useTokenSystem: Boolean = false,
    val tokenInfo: TokenContractInfo? = null
)

data class TokenContractInfo(
    val address: String? = null,
    val chain: String? = null,
    val chainId: Int? = null,
    val symbol: String? = null,
    val name: String? = null
)

data class PeriodInfo(
    val start: String? = null,
    val end: String? = null
)

/**
 * Response from GET /subscription/plans
 */
data class SubscriptionPlansResponse(
    val plans: List<PlanInfo> = emptyList(),
    val callPacks: List<CallPackInfo> = emptyList(),
    val acceptedCrypto: List<String> = emptyList(),
    val cryptoNetworks: List<String> = emptyList()
)

data class PlanInfo(
    val id: String = "",
    val name: String = "",
    val description: String? = null,
    val priceApple: Double = 0.0,
    val priceCrypto: Double = 0.0,
    val callsPerMonth: Int = 0,
    val features: List<String> = emptyList(),
    val appleProductId: String? = null,
    val cryptoPrice: String? = null
)

data class CallPackInfo(
    val id: String = "",
    val name: String = "",
    val calls: Int = 0,
    val priceApple: Double = 0.0,
    val priceCrypto: Double = 0.0,
    val cryptoPrice: String? = null
)

/**
 * Response from GET /subscription/crypto/price
 */
data class CryptoPriceResponse(
    val avaxPrice: Double = 0.0,
    val updatedAt: String? = null
)

/**
 * Response from POST /subscription/crypto/pay
 */
data class CryptoPayResponse(
    val txHash: String? = null,
    val tier: String? = null,
    val tokenType: String? = null,
    val amountFormatted: String? = null,
    val tokensMinted: Int? = null,
    val tokensTxHash: String? = null
)

/**
 * Response from GET /users/me/wallet
 */
data class WalletBalanceResponse(
    val wallet: WalletDetailInfo? = null,
    val tokens: WalletTokenInfo? = null,
    val nativeBalance: NativeBalanceInfo? = null,
    val usdtBalance: NativeBalanceInfo? = null,
    val seasonPass: com.momai.models.SeasonPassInfo? = null
)

data class WalletDetailInfo(
    val address: String = "",
    val chain: String? = null,
    val provider: String? = null,
    val isGenerated: Boolean = false
)

data class WalletTokenInfo(
    val balance: Int = 0,
    val chain: String? = null
)

data class NativeBalanceInfo(
    val balance: String = "0",
    val symbol: String = "AVAX"
)

/**
 * Response from GET /subscription/nft/status
 */
data class NFTStatusData(
    val hasWallet: Boolean = false,
    val hasValidPass: Boolean = false,
    val pass: NFTPassData? = null
)

/**
 * Response from POST /subscription/nft/verify-purchase
 */
data class NFTVerifyResponse(
    val verified: Boolean = false,
    val tier: String? = null,
    val callsPerMonth: Int? = null,
    val daysRemaining: Int? = null,
    val expiresAt: String? = null,
    val tokenId: String? = null,
    val tokensMinted: Int? = null,
    val tokensTxHash: String? = null
)

data class NFTPassData(
    val tokenId: String = "",
    val tier: String = "",
    val callsPerMonth: Int = 0,
    val startDate: String? = null,
    val expiresAt: String? = null,
    val daysRemaining: Int = 0,
    val purchaseChain: String? = null,
    val nftChain: String? = null,
    val isValid: Boolean = false
)
