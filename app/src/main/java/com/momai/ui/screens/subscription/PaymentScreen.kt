package com.momai.ui.screens.subscription

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.MomAIApplication
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.PaymentViewModel
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentScreen(
    navController: NavController,
    planId: String,
    paymentViewModel: PaymentViewModel = hiltViewModel()
) {
    val plan by paymentViewModel.selectedPlan.collectAsState()
    val walletInfo by paymentViewModel.walletInfo.collectAsState()
    val avaxBalance by paymentViewModel.avaxBalance.collectAsState()
    val usdtBalance by paymentViewModel.usdtBalance.collectAsState()
    val avaxPrice by paymentViewModel.avaxPrice.collectAsState()
    val isLoading by paymentViewModel.isLoading.collectAsState()
    val isPaying by paymentViewModel.isPaying.collectAsState()
    val paymentSuccess by paymentViewModel.paymentSuccess.collectAsState()
    val error by paymentViewModel.error.collectAsState()
    val paymentStep by paymentViewModel.paymentStep.collectAsState()
    val hasNFT by paymentViewModel.hasNFT.collectAsState()

    var selectedPaymentToken by remember { mutableStateOf("native") }
    var selectedDuration by remember { mutableStateOf(1) }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Set up AppKit delegate to forward wallet responses to PaymentViewModel
    DisposableEffect(Unit) {
        if (MomAIApplication.isAppKitReady) {
            try {
                val delegate = object : AppKit.ModalDelegate {
                    override fun onSessionApproved(approvedSession: Modal.Model.ApprovedSession) {}
                    override fun onSessionRejected(rejectedSession: Modal.Model.RejectedSession) {}
                    override fun onSessionUpdate(updatedSession: Modal.Model.UpdatedSession) {}
                    override fun onSessionExtend(session: Modal.Model.Session) {}
                    override fun onSessionEvent(sessionEvent: Modal.Model.SessionEvent) {}
                    override fun onSessionDelete(deletedSession: Modal.Model.DeletedSession) {}
                    override fun onSessionRequestResponse(response: Modal.Model.SessionRequestResponse) {
                        Log.d("PaymentScreen", "Session request response received")
                        paymentViewModel.onSessionRequestResponse(response)
                    }
                    override fun onProposalExpired(proposal: Modal.Model.ExpiredProposal) {}
                    override fun onRequestExpired(request: Modal.Model.ExpiredRequest) {}
                    override fun onConnectionStateChange(state: Modal.Model.ConnectionState) {}
                    override fun onError(error: Modal.Model.Error) {
                        Log.e("PaymentScreen", "AppKit error: ${error.throwable.message}")
                    }
                }
                AppKit.setDelegate(delegate)
            } catch (e: Exception) {
                Log.e("PaymentScreen", "Failed to set AppKit delegate", e)
            }
        }
        onDispose { }
    }

    LaunchedEffect(planId) {
        paymentViewModel.loadPlan(planId)
        paymentViewModel.loadWalletInfo()
        paymentViewModel.fetchCryptoPrice()
    }

    LaunchedEffect(paymentSuccess) {
        if (paymentSuccess) {
            val isExternal = try {
                MomAIApplication.isAppKitReady && AppKit.getAccount()?.address != null
            } catch (_: Throwable) { false }
            if (isExternal) {
                Toast.makeText(context, "NFT minted! Close the app, reopen, and tap Verify Season Pass on the home screen to claim your MOMAI tokens.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "Subscription activated!", Toast.LENGTH_LONG).show()
            }
            navController.popBackStack()
            navController.popBackStack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Payment",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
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
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = BabyBlue)
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            plan?.let { selectedPlan ->
                // Plan summary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF9333EA), Color(0xFF3B82F6))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Text(
                                selectedPlan.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            selectedPlan.description?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "${selectedPlan.callsPerMonth} AI calls/month",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }

                // Features
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "What's Included",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BabyBlue
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        selectedPlan.features.forEach { feature ->
                            Row(
                                modifier = Modifier.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF22C55E),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(feature, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                // Duration selector
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Duration",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BabyBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to "1 Month", 3 to "3 Months", 12 to "12 Months").forEach { (months, label) ->
                                val isSelected = selectedDuration == months
                                val discount = when (months) { 3 -> "10% off"; 12 -> "25% off"; else -> null }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) BabyBlue else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedDuration = months }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) BabyBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                    discount?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF22C55E),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Your Wallet card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Your Wallet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BabyBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        walletInfo?.let { wallet ->
                            // Address row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = BabyBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    wallet.address.take(6) + "..." + wallet.address.takeLast(4),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(wallet.address))
                                        Toast.makeText(context, "Address copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        modifier = Modifier.size(16.dp),
                                        tint = BabyBlue
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // AVAX Balance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "AVAX Balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "$avaxBalance AVAX",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BabyBlue
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // USDT Balance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "USDT Balance",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "$usdtBalance USDT",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BabyBlue
                                )
                            }

                            // Refresh button
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = { paymentViewModel.loadWalletInfo() },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Refresh Balance")
                            }
                        } ?: run {
                            Text(
                                "No wallet found",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Fund wallet info
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = BabyBlue.copy(alpha = 0.1f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = BabyBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Fund Your Wallet",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BabyBlue
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Send AVAX (Avalanche C-Chain) to your wallet address above. Once funded, click Pay below to subscribe.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Payment method
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Payment Method",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BabyBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // AVAX option
                        val avaxAmount = if (avaxPrice > 0) {
                            selectedPlan.priceCrypto / avaxPrice
                        } else 0.0
                        PaymentMethodOption(
                            label = "AVAX",
                            description = "Native token on Avalanche",
                            price = if (avaxPrice > 0) {
                                "${String.format("%.4f", avaxAmount)} AVAX"
                            } else "Loading price...",
                            isSelected = selectedPaymentToken == "native",
                            onClick = { selectedPaymentToken = "native" }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // USDT option
                        PaymentMethodOption(
                            label = "USDT",
                            description = "Stablecoin on Avalanche",
                            price = "$${String.format("%.2f", selectedPlan.priceCrypto)} USDT",
                            isSelected = selectedPaymentToken == "usdt",
                            onClick = { selectedPaymentToken = "usdt" }
                        )
                    }
                }

                // Order summary
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Order Summary",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BabyBlue
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "${selectedPlan.name} Plan (${selectedDuration}mo)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                getFormattedPrice(selectedPlan.priceCrypto, selectedPaymentToken, avaxPrice, selectedDuration),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Divider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Total",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                getFormattedPrice(selectedPlan.priceCrypto, selectedPaymentToken, avaxPrice, selectedDuration),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = BabyBlue
                            )
                        }
                    }
                }

                // Already subscribed banner
                if (hasNFT) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF22C55E).copy(alpha = 0.1f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF22C55E),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "You already have a Season Pass!",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF22C55E)
                                )
                                Text(
                                    "Your subscription is active.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Error
                error?.let { errorMsg ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFEF4444).copy(alpha = 0.1f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Error,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                }

                // Pay button
                Button(
                    onClick = {
                        paymentViewModel.pay(
                            planId = planId,
                            tokenType = if (selectedPaymentToken == "native") "native" else "usdt",
                            durationMonths = selectedDuration
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    enabled = !isPaying && walletInfo != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BabyBlue,
                        disabledContainerColor = BabyBlue.copy(alpha = 0.4f)
                    )
                ) {
                    if (isPaying) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(paymentStep.ifEmpty { "Processing Payment..." })
                    } else {
                        Icon(
                            Icons.Default.Payment,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Pay ${getFormattedPrice(selectedPlan.priceCrypto, selectedPaymentToken, avaxPrice, selectedDuration)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun getFormattedPrice(priceCrypto: Double, tokenType: String, avaxPrice: Double, durationMonths: Int = 1): String {
    var total = priceCrypto * durationMonths
    if (durationMonths == 3) total *= 0.90
    else if (durationMonths >= 12) total *= 0.75
    return if (tokenType == "usdt") {
        "$${String.format("%.2f", total)} USDT"
    } else {
        if (avaxPrice > 0) {
            val avaxAmount = total / avaxPrice
            "${String.format("%.4f", avaxAmount)} AVAX"
        } else {
            "Loading..."
        }
    }
}

@Composable
private fun PaymentMethodOption(
    label: String,
    description: String,
    price: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = if (isSelected) BabyBlue else MaterialTheme.colorScheme.outlineVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = BabyBlue)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            price,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = BabyBlue,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
