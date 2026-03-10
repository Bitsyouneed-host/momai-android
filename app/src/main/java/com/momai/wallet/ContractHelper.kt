package com.momai.wallet

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger

/**
 * Helper for direct contract interactions via JSON-RPC and ABI encoding.
 * Used for external wallet (AppKit) payment flows.
 */
object ContractHelper {

    private const val TAG = "ContractHelper"

    // Avalanche Fuji testnet RPC
    private const val RPC_URL = "https://api.avax-test.network/ext/bc/C/rpc"

    // Contract addresses (Fuji testnet)
    const val NFT_CONTRACT = "0x88a5036f9DCd85bcAC8564CB2Ef4781F8Bb14595"
    const val USDT_CONTRACT = "0xb64808c1Aaf5374794aE91C7C6331f48367fec32"
    const val MOMAI_TOKEN_CONTRACT = "0x9b1341ce9a841318C9e111aFB73F94ef62Efd783"

    // Function selectors (first 4 bytes of keccak256 hash)
    // getPrice(uint8,uint8) -> 0x60e5ef3a
    // getUSDPrice(uint8,uint8) -> 0xdbcb3d22
    // publicMint(uint8,uint8) -> 0xb85a786d
    // publicMintWithUSDT(uint8,uint8) -> 0x588f9476
    // approve(address,uint256) -> 0x095ea7b3
    // allowance(address,address) -> 0xdd62ed3e

    private val client = OkHttpClient()

    /**
     * Get the AVAX price for minting (in wei)
     */
    suspend fun getPrice(tier: Int, durationMonths: Int): BigInteger {
        val data = encodeFunctionCall("getPrice", tier, durationMonths)
        val result = ethCall(NFT_CONTRACT, data)
        return decodeUint256(result)
    }

    /**
     * Get the USDT price for minting (in 6 decimals)
     */
    suspend fun getUSDPrice(tier: Int, durationMonths: Int): BigInteger {
        val data = encodeFunctionCall("getUSDPrice", tier, durationMonths)
        val result = ethCall(NFT_CONTRACT, data)
        return decodeUint256(result)
    }

    /**
     * Check USDT allowance for the NFT contract
     */
    suspend fun getAllowance(ownerAddress: String): BigInteger {
        val data = encodeAllowanceCall(ownerAddress, NFT_CONTRACT)
        val result = ethCall(USDT_CONTRACT, data)
        return decodeUint256(result)
    }

    /**
     * Encode an approve(address, uint256) transaction for USDT
     */
    fun encodeApproveData(spender: String, amount: BigInteger): String {
        val selector = "095ea7b3"
        val addressPadded = spender.removePrefix("0x").lowercase().padStart(64, '0')
        val amountHex = amount.toString(16).padStart(64, '0')
        return "0x$selector$addressPadded$amountHex"
    }

    /**
     * Encode publicMint(uint8, uint8) transaction data
     */
    fun encodePublicMintData(tier: Int, durationMonths: Int): String {
        return encodeFunctionCall("publicMint", tier, durationMonths)
    }

    /**
     * Encode publicMintWithUSDT(uint8, uint8) transaction data
     */
    fun encodePublicMintWithUSDTData(tier: Int, durationMonths: Int): String {
        return encodeFunctionCall("publicMintWithUSDT", tier, durationMonths)
    }

    /**
     * Format a BigInteger wei value as hex with 0x prefix for eth_sendTransaction
     */
    fun toHexValue(value: BigInteger): String {
        return "0x${value.toString(16)}"
    }

    /**
     * Get AVAX balance (in wei) for an address
     */
    suspend fun getAvaxBalance(address: String): BigInteger = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_getBalance")
            put("params", JSONArray().apply {
                put(address)
                put("latest")
            })
        }
        val body = payload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(RPC_URL).post(body).build()
        val response = client.newCall(request).execute()
        val json = JSONObject(response.body?.string() ?: throw Exception("Empty response"))
        decodeUint256(json.getString("result"))
    }

    /**
     * Get USDT balance (in 6 decimals) for an address
     */
    suspend fun getUsdtBalance(address: String): BigInteger {
        // balanceOf(address) selector = 0x70a08231
        val selector = "70a08231"
        val addressPadded = address.removePrefix("0x").lowercase().padStart(64, '0')
        val data = "0x$selector$addressPadded"
        val result = ethCall(USDT_CONTRACT, data)
        return decodeUint256(result)
    }

    /**
     * Get MOMAI token balance (18 decimals) for an address
     */
    suspend fun getMomaiTokenBalance(address: String): BigInteger {
        val selector = "70a08231"
        val addressPadded = address.removePrefix("0x").lowercase().padStart(64, '0')
        val data = "0x$selector$addressPadded"
        val result = ethCall(MOMAI_TOKEN_CONTRACT, data)
        return decodeUint256(result)
    }

    /**
     * Get NFT balance (number of season pass NFTs) for an address
     */
    suspend fun getNftBalance(address: String): BigInteger {
        // balanceOf(address) selector = 0x70a08231
        val selector = "70a08231"
        val addressPadded = address.removePrefix("0x").lowercase().padStart(64, '0')
        val data = "0x$selector$addressPadded"
        val result = ethCall(NFT_CONTRACT, data)
        return decodeUint256(result)
    }

    // ==================== Internal helpers ====================

    private fun encodeFunctionCall(functionName: String, tier: Int, durationMonths: Int): String {
        val selector = when (functionName) {
            "getPrice" -> "60e5ef3a"
            "getUSDPrice" -> "dbcb3d22"
            "publicMint" -> "b85a786d"
            "publicMintWithUSDT" -> "588f9476"
            else -> throw IllegalArgumentException("Unknown function: $functionName")
        }
        val tierHex = tier.toString(16).padStart(64, '0')
        val durationHex = durationMonths.toString(16).padStart(64, '0')
        return "0x$selector$tierHex$durationHex"
    }

    private fun encodeAllowanceCall(owner: String, spender: String): String {
        val selector = "dd62ed3e"
        val ownerPadded = owner.removePrefix("0x").lowercase().padStart(64, '0')
        val spenderPadded = spender.removePrefix("0x").lowercase().padStart(64, '0')
        return "0x$selector$ownerPadded$spenderPadded"
    }

    private fun decodeUint256(hexResult: String): BigInteger {
        val clean = hexResult.removePrefix("0x")
        if (clean.isEmpty() || clean == "0") return BigInteger.ZERO
        return BigInteger(clean, 16)
    }

    private suspend fun ethCall(to: String, data: String): String = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("jsonrpc", "2.0")
            put("id", 1)
            put("method", "eth_call")
            put("params", JSONArray().apply {
                put(JSONObject().apply {
                    put("to", to)
                    put("data", data)
                })
                put("latest")
            })
        }

        val body = payload.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(RPC_URL)
            .post(body)
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty RPC response")
        val json = JSONObject(responseBody)

        if (json.has("error")) {
            val error = json.getJSONObject("error")
            throw Exception("RPC error: ${error.optString("message", "Unknown")}")
        }

        json.getString("result")
    }
}
