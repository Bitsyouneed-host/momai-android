package com.momai.wallet

import com.reown.appkit.client.Modal

/**
 * Avalanche Fuji Testnet chain configuration for Reown AppKit
 */
val avalancheFuji = Modal.Model.Chain(
    chainName = "Avalanche Fuji",
    chainNamespace = "eip155",
    chainReference = "43113",
    requiredMethods = listOf(
        "eth_sendTransaction",
        "personal_sign",
        "eth_signTypedData"
    ),
    optionalMethods = listOf(
        "eth_signTypedData_v4",
        "wallet_switchEthereumChain"
    ),
    events = listOf("chainChanged", "accountsChanged"),
    token = Modal.Model.Token(
        name = "Avalanche",
        symbol = "AVAX",
        decimal = 18
    ),
    rpcUrl = "https://api.avax-test.network/ext/bc/C/rpc",
    blockExplorerUrl = "https://testnet.snowtrace.io"
)
