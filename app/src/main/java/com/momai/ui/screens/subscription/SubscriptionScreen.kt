package com.momai.ui.screens.subscription

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.models.PlanInfo
import com.momai.navigation.Screen
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.SubscriptionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    navController: NavController,
    subscriptionViewModel: SubscriptionViewModel = hiltViewModel()
) {
    val subStatus by subscriptionViewModel.subscriptionStatus.collectAsState()
    val plansData by subscriptionViewModel.plans.collectAsState()
    val isLoading by subscriptionViewModel.isLoading.collectAsState()
    var selectedPlanId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        subscriptionViewModel.fetchPlans()
        subscriptionViewModel.fetchSubscriptionStatus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Subscription",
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero header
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
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Upgrade to Pro",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            "Let MOM AI handle your appointments with automated phone calls",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Current status card
            subStatus?.let { status ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Current Plan",
                            style = MaterialTheme.typography.titleSmall,
                            color = BabyBlue,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = status.tier.replace("_", " ").replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (status.status == "active") {
                                Text(
                                    "Active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF22C55E),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        // Show total available calls (subscription + MOMAI tokens)
                        val subCallsRemaining = status.calls?.remaining ?: 0
                        val momaiTokens = status.tokens?.balance ?: 0
                        val totalAvailable = subCallsRemaining + momaiTokens

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Available Calls",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                "$totalAvailable available",
                                style = MaterialTheme.typography.bodyMedium,
                                color = BabyBlue,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        status.calls?.let { calls ->
                            if (calls.limit > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "Plan calls: ${calls.used} / ${calls.limit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = if (calls.limit > 0) calls.used.toFloat() / calls.limit else 0f,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp),
                                    color = BabyBlue,
                                    trackColor = BabyBlue.copy(alpha = 0.2f)
                                )
                            }
                        }
                        if (momaiTokens > 0) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Token,
                                    contentDescription = null,
                                    tint = Color(0xFFF97316),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "MOMAI Tokens: $momaiTokens (1 token = 1 call)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFF97316)
                                )
                            }
                        }
                    }
                }
            }

            // Plans
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = BabyBlue)
                }
            }

            plansData?.plans?.forEach { plan ->
                val isCurrentPlan = plan.id == (subStatus?.tier ?: "free")
                val isSelected = selectedPlanId == plan.id
                val isFreeOrByok = plan.id == "free" || plan.id == "byok"
                PlanCard(
                    plan = plan,
                    isCurrentPlan = isCurrentPlan,
                    isSelected = isSelected,
                    isDisabled = isFreeOrByok && !isCurrentPlan,
                    onClick = {
                        if (!isCurrentPlan && !isFreeOrByok) {
                            navController.navigate(Screen.Paywall.createRoute(plan.id))
                        }
                    }
                )
            }

            // Call Packs section
            plansData?.callPacks?.let { packs ->
                if (packs.isNotEmpty()) {
                    Text(
                        "Call Packs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    packs.forEach { pack ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        pack.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "${pack.calls} extra calls",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "$${String.format("%.2f", pack.priceCrypto)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = BabyBlue
                                )
                            }
                        }
                    }
                }
            }

            // Accepted payment methods
            plansData?.let { data ->
                if (data.acceptedCrypto.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                "Payment Methods",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = BabyBlue
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                data.acceptedCrypto.forEach { crypto ->
                                    AssistChip(
                                        onClick = { },
                                        label = { Text(crypto) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.CurrencyBitcoin,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PlanCard(
    plan: PlanInfo,
    isCurrentPlan: Boolean,
    isSelected: Boolean,
    isDisabled: Boolean = false,
    onClick: () -> Unit
) {
    val isPopular = plan.id == "pro"
    val borderColor = when {
        isDisabled -> Color.Transparent
        isCurrentPlan -> Color(0xFF22C55E)
        isSelected -> BabyBlue
        isPopular -> Color(0xFF9333EA)
        else -> Color.Transparent
    }
    val cardAlpha = if (isDisabled) 0.5f else 1f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .then(
                if (borderColor != Color.Transparent)
                    Modifier.border(2.dp, borderColor, RoundedCornerShape(16.dp))
                else Modifier
            )
            .clickable(enabled = !isCurrentPlan && !isDisabled, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            plan.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (isPopular) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF9333EA)
                            ) {
                                Text(
                                    "POPULAR",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isCurrentPlan) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF22C55E)
                            ) {
                                Text(
                                    "CURRENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    plan.description?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    if (plan.priceCrypto > 0) {
                        Text(
                            "$${plan.priceCrypto.toInt()}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = BabyBlue
                        )
                        Text(
                            "/month",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "Free",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF22C55E)
                        )
                    }
                }
            }

            if (plan.callsPerMonth > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${plan.callsPerMonth} AI calls/month",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = BabyBlue
                )
            }

            if (plan.features.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                plan.features.forEach { feature ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color(0xFF22C55E),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            feature,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
