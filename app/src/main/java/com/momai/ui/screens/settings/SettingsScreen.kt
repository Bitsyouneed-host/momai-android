package com.momai.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.MomAIApplication
import com.momai.models.User
import com.momai.navigation.Screen
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.AuthViewModel
import com.momai.viewmodels.SubscriptionViewModel
import com.reown.appkit.client.AppKit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    user: User?,
    authViewModel: AuthViewModel = hiltViewModel(),
    subscriptionViewModel: SubscriptionViewModel = hiltViewModel(),
    onLogout: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val subscriptionStatus by subscriptionViewModel.subscriptionStatus.collectAsState()
    var verifyingPass by remember { mutableStateOf(false) }
    var verifyResult by remember { mutableStateOf<String?>(null) }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log Out") },
            text = { Text("Are you sure you want to log out?") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    authViewModel.logout()
                    onLogout()
                }) {
                    Text("Log Out", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { if (!isDeletingAccount) showDeleteAccountDialog = false },
            title = { Text("Delete Account") },
            text = {
                Text("Are you sure you want to delete your account? This action cannot be undone. All your data will be permanently deleted.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        isDeletingAccount = true
                        authViewModel.deleteAccount(
                            onSuccess = {
                                isDeletingAccount = false
                                showDeleteAccountDialog = false
                                onLogout()
                            },
                            onError = { errorMsg ->
                                isDeletingAccount = false
                                showDeleteAccountDialog = false
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(errorMsg)
                                }
                            }
                        )
                    },
                    enabled = !isDeletingAccount
                ) {
                    Text(
                        if (isDeletingAccount) "Deleting..." else "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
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
            // Profile Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate(Screen.Profile.route) }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(BabyBlue.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = BabyBlue,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = listOfNotNull(user?.firstName, user?.lastName)
                                .joinToString(" ")
                                .ifEmpty { "Set up profile" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = user?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Insurance Section
            SettingsCard(title = "Health") {
                SettingsRow(
                    icon = Icons.Default.HealthAndSafety,
                    label = "Insurance Information",
                    subtitle = if (user?.insurance?.hasInsurance == true) (user?.insurance?.provider ?: "Added") else "Not set",
                    onClick = { navController.navigate(Screen.InsuranceInfo.route) }
                )
                Divider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRow(
                    icon = Icons.Default.ContactPhone,
                    label = "Emergency Contact",
                    subtitle = user?.emergencyContact?.name ?: "Not set",
                    onClick = { navController.navigate(Screen.EmergencyContact.route) }
                )
            }

            // Preferences
            SettingsCard(title = "Preferences") {
                SettingsRow(
                    icon = Icons.Default.Notifications,
                    label = "Notifications",
                    onClick = { navController.navigate(Screen.NotificationSettings.route) }
                )
            }

            // Wallet Section
            SettingsCard(title = "Wallet") {
                val effectiveAddress = user?.effectiveWalletAddress
                if (effectiveAddress != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = BabyBlue,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Wallet Address",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = effectiveAddress.take(8) + "..." + effectiveAddress.takeLast(6),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            user?.wallet?.let { wallet ->
                                val details = listOfNotNull(
                                    wallet.chain,
                                    wallet.provider?.replaceFirstChar { it.uppercase() }
                                ).joinToString(" · ")
                                if (details.isNotEmpty()) {
                                    Text(
                                        text = details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                        IconButton(onClick = {
                            clipboardManager.setText(AnnotatedString(effectiveAddress))
                        }) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy",
                                tint = BabyBlue
                            )
                        }
                    }
                    // Send Funds button
                    Divider(modifier = Modifier.padding(horizontal = 16.dp))
                    SettingsRow(
                        icon = Icons.Default.Send,
                        label = "Send Funds",
                        subtitle = "Send tokens or NFTs to another wallet",
                        onClick = { navController.navigate(Screen.SendFunds.route) }
                    )
                    // Verify Season Pass button — for external wallets
                    val isExternalWallet = remember {
                        try {
                            MomAIApplication.isAppKitReady && AppKit.getAccount()?.address != null
                        } catch (_: Throwable) { false }
                    }
                    if (isExternalWallet) {
                        Divider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Default.Verified,
                            label = if (verifyingPass) "Verifying..." else "Verify Season Pass",
                            subtitle = verifyResult ?: "Check on-chain NFT & claim MOMAI tokens",
                            onClick = {
                                if (!verifyingPass) {
                                    verifyingPass = true
                                    verifyResult = null
                                    subscriptionViewModel.verifyExternalPass { result ->
                                        verifyResult = result
                                        verifyingPass = false
                                    }
                                }
                            }
                        )
                    }
                    // Export Private Key button (only for email users with local generated wallets)
                    if (user?.authMethod == "email" && user?.wallet?.provider == "local") {
                        Divider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsRow(
                            icon = Icons.Default.Key,
                            label = "Export Private Key",
                            onClick = { navController.navigate(Screen.ExportWallet.route) }
                        )
                    }
                } else {
                    SettingsRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        label = "Connect Wallet",
                        subtitle = "No wallet connected",
                        onClick = { }
                    )
                }
            }

            // Subscription
            SettingsCard(title = "Subscription") {
                SettingsRow(
                    icon = Icons.Default.Star,
                    label = "Manage Subscription",
                    subtitle = user?.subscription?.tier?.replaceFirstChar { it.uppercase() } ?: "Free",
                    onClick = { navController.navigate(Screen.Subscription.route) }
                )
            }

            // Account
            SettingsCard(title = "Account") {
                SettingsRow(
                    icon = Icons.Default.Info,
                    label = "About",
                    onClick = { navController.navigate(Screen.About.route) }
                )
            }

            // Legal & Support
            SettingsCard(title = "Legal & Support") {
                SettingsRow(
                    icon = Icons.Default.PrivacyTip,
                    label = "Privacy Policy",
                    onClick = { navController.navigate(Screen.PrivacyPolicy.route) }
                )
                Divider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRow(
                    icon = Icons.Default.Description,
                    label = "Terms & Conditions",
                    onClick = { navController.navigate(Screen.TermsAndConditions.route) }
                )
                Divider(modifier = Modifier.padding(horizontal = 16.dp))
                SettingsRow(
                    icon = Icons.Default.Email,
                    label = "Contact Us",
                    onClick = { navController.navigate(Screen.ContactUs.route) }
                )
            }

            // Delete Account
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDeleteAccountDialog = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete Account",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Logout
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLogoutDialog = true }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Logout,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Log Out",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column { content() }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    label: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = BabyBlue,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
