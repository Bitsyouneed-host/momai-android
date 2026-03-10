package com.momai.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.momai.models.*
import com.momai.models.NFTPassData
import com.momai.services.ApiService
import com.momai.services.TokenManager
import com.momai.ui.theme.BabyBlue
import kotlinx.coroutines.launch

private data class TokenOption(
    val type: String,
    val label: String,
    val symbol: String
)

private val TOKEN_OPTIONS = listOf(
    TokenOption("avax", "AVAX", "AVAX"),
    TokenOption("usdt", "USDT", "USDT"),
    TokenOption("momai", "MOMAI", "MOMAI"),
    TokenOption("nft", "Season Pass", "NFT")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendFundsScreen(navController: NavController) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()

    val tokenManager = remember { TokenManager(context) }
    val apiService = remember { ApiService.create(tokenManager = tokenManager) }

    // "details" -> "code" -> "success"
    var step by remember { mutableStateOf("details") }
    var selectedToken by remember { mutableStateOf("avax") }
    var recipientAddress by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var maskedEmail by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var txHash by remember { mutableStateOf("") }
    var explorerUrl by remember { mutableStateOf("") }

    // Wallet balances
    var avaxBalance by remember { mutableStateOf("0") }
    var usdtBalance by remember { mutableStateOf("0") }
    var momaiBalance by remember { mutableStateOf("0") }
    var seasonPassTokenId by remember { mutableStateOf<String?>(null) }
    var balancesLoaded by remember { mutableStateOf(false) }

    // Season pass on-chain info
    var passInfo by remember { mutableStateOf<NFTPassData?>(null) }

    // Load balances on mount
    LaunchedEffect(Unit) {
        try {
            val response = apiService.getWalletInfo()
            if (response.success && response.data != null) {
                avaxBalance = response.data.nativeBalance?.balance ?: "0"
                usdtBalance = response.data.usdtBalance?.balance ?: "0"
                momaiBalance = response.data.tokens?.balance?.toString() ?: "0"
                seasonPassTokenId = response.data.seasonPass?.tokenId
            }
        } catch (_: Exception) { }
        // Fetch NFT status from contract (via backend)
        try {
            val nftResponse = apiService.getNFTStatus()
            if (nftResponse.success && nftResponse.data?.pass != null) {
                passInfo = nftResponse.data.pass
                if (seasonPassTokenId == null) {
                    seasonPassTokenId = nftResponse.data.pass.tokenId
                }
            }
        } catch (_: Exception) { }
        balancesLoaded = true
    }

    fun getBalanceForToken(type: String): String = when (type) {
        "avax" -> "$avaxBalance AVAX"
        "usdt" -> "$usdtBalance USDT"
        "momai" -> "$momaiBalance MOMAI"
        "nft" -> if (seasonPassTokenId != null) "Token #$seasonPassTokenId" else "None"
        else -> "0"
    }

    fun isValidAddress(addr: String): Boolean =
        addr.matches(Regex("^0x[a-fA-F0-9]{40}$"))

    fun sendCode() {
        if (!isValidAddress(recipientAddress)) {
            errorMessage = "Invalid wallet address"
            return
        }
        if (selectedToken != "nft" && (amount.toDoubleOrNull() == null || amount.toDoubleOrNull()!! <= 0)) {
            errorMessage = "Enter a valid amount"
            return
        }
        if (selectedToken == "nft" && seasonPassTokenId == null) {
            errorMessage = "No season pass found in your wallet"
            return
        }

        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val sendAmount = if (selectedToken == "nft") (seasonPassTokenId ?: "0") else amount
                val response = apiService.sendFundsSendCode(
                    SendFundsSendCodeRequest(
                        tokenType = selectedToken,
                        amount = sendAmount,
                        to = recipientAddress
                    )
                )
                if (response.success && response.data != null) {
                    maskedEmail = response.data.email ?: ""
                    step = "code"
                } else {
                    errorMessage = response.message ?: "Failed to send code"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Failed to send verification code"
            } finally {
                isLoading = false
            }
        }
    }

    fun confirmSend() {
        if (code.length != 6) return
        isLoading = true
        errorMessage = null
        scope.launch {
            try {
                val sendAmount = if (selectedToken == "nft") (seasonPassTokenId ?: "0") else amount
                val nftTokenId = if (selectedToken == "nft") seasonPassTokenId?.toIntOrNull() else null
                val response = apiService.sendFundsConfirm(
                    SendFundsConfirmRequest(
                        code = code,
                        to = recipientAddress,
                        tokenType = selectedToken,
                        amount = sendAmount,
                        tokenId = nftTokenId
                    )
                )
                if (response.success && response.data != null) {
                    txHash = response.data.txHash
                    explorerUrl = response.data.explorer
                    step = "success"
                } else {
                    errorMessage = response.message ?: "Transfer failed"
                }
            } catch (e: retrofit2.HttpException) {
                val body = e.response()?.errorBody()?.string() ?: ""
                errorMessage = when {
                    e.code() == 401 -> "Incorrect verification code"
                    body.contains("insufficient", ignoreCase = true) -> "Insufficient funds"
                    else -> "Transfer failed: ${e.message()}"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "An error occurred"
            } finally {
                isLoading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Send Funds", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BabyBlue,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (step) {
                "details" -> {
                    // Warning banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF7ED)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFF97316),
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    "Blockchain transfers are irreversible",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF97316)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Double-check the recipient address and amount before sending.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF97316).copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // Season Pass NFT Info (read from contract via backend)
                    passInfo?.let { pass ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (pass.isValid) Color(0xFF22C55E).copy(alpha = 0.05f) else Color(0xFFEF4444).copy(alpha = 0.05f),
                            border = BorderStroke(
                                1.dp,
                                if (pass.isValid) Color(0xFF22C55E).copy(alpha = 0.3f) else Color(0xFFEF4444).copy(alpha = 0.3f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = if (pass.isValid) Color(0xFF22C55E) else Color(0xFFEF4444),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            "Season Pass #${pass.tokenId}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (pass.isValid) Color(0xFF22C55E).copy(alpha = 0.1f) else Color(0xFFEF4444).copy(alpha = 0.1f)
                                    ) {
                                        Text(
                                            if (pass.isValid) "Active" else "Expired",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pass.isValid) Color(0xFF22C55E) else Color(0xFFEF4444),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("Tier", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            if (pass.tier == "pro_plus") "Pro+" else pass.tier.replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column {
                                        Text("Calls/Month", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "${pass.callsPerMonth}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Column {
                                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            "${pass.daysRemaining} ${if (pass.daysRemaining == 1) "day" else "days"}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (pass.daysRemaining <= 7) Color(0xFFF97316) else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Token type selector
                    Text(
                        "Select Token",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TOKEN_OPTIONS.forEach { option ->
                            val isSelected = selectedToken == option.type
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedToken = option.type
                                    errorMessage = null
                                },
                                label = { Text(option.label, style = MaterialTheme.typography.labelMedium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BabyBlue,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Balance display
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = BabyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Available Balance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (balancesLoaded) {
                                    Text(
                                        getBalanceForToken(selectedToken),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                            }
                        }
                    }

                    // Recipient address
                    OutlinedTextField(
                        value = recipientAddress,
                        onValueChange = {
                            recipientAddress = it.trim()
                            errorMessage = null
                        },
                        label = { Text("Recipient Address") },
                        placeholder = { Text("0x...") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                    )

                    // Amount field (hidden for NFT)
                    if (selectedToken != "nft") {
                        OutlinedTextField(
                            value = amount,
                            onValueChange = {
                                if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    amount = it
                                    errorMessage = null
                                }
                            },
                            label = {
                                Text("Amount (${TOKEN_OPTIONS.first { it.type == selectedToken }.symbol})")
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Payments, contentDescription = null)
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { focusManager.clearFocus() }
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        // NFT info
                        if (seasonPassTokenId != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.ConfirmationNumber,
                                        contentDescription = null,
                                        tint = BabyBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            "Season Pass NFT",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "Token #$seasonPassTokenId",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Error
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    // Send button
                    Button(
                        onClick = { sendCode() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = !isLoading && recipientAddress.isNotEmpty() &&
                                (selectedToken == "nft" || amount.isNotEmpty()),
                        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Verification Code", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                "code" -> {
                    Text(
                        "Enter the 6-digit code sent to $maskedEmail",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Transfer summary
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Transfer Summary",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Sending", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    if (selectedToken == "nft") "Season Pass #$seasonPassTokenId"
                                    else "$amount ${TOKEN_OPTIONS.first { it.type == selectedToken }.symbol}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("To", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    recipientAddress.take(8) + "..." + recipientAddress.takeLast(6),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = code,
                        onValueChange = {
                            if (it.length <= 6 && it.all { c -> c.isDigit() }) {
                                code = it
                                errorMessage = null
                            }
                        },
                        label = { Text("Verification Code") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = "Code")
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                confirmSend()
                            }
                        ),
                        isError = errorMessage != null,
                        supportingText = errorMessage?.let { { Text(it) } },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = { confirmSend() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = code.length == 6 && !isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm & Send", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    TextButton(
                        onClick = { sendCode() },
                        enabled = !isLoading
                    ) {
                        Text("Resend Code")
                    }
                }

                "success" -> {
                    // Success icon
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF22C55E).copy(alpha = 0.1f),
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            "Transfer Sent!",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Your transaction has been submitted to the blockchain.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Tx hash
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Transaction Hash",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    txHash.take(12) + "..." + txHash.takeLast(8),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(txHash))
                                        Toast.makeText(context, "Hash copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        tint = BabyBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // View on Snowtrace
                    if (explorerUrl.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(explorerUrl)))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("View on Snowtrace")
                        }
                    }

                    // Done button
                    Button(
                        onClick = { navController.popBackStack() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
