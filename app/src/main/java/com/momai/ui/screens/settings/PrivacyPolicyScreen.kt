package com.momai.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.momai.ui.theme.BabyBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyPolicyScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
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
            Text(
                "Privacy Policy",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Last Updated: January 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PolicySection("1. Introduction",
                "Welcome to MOM AI. This Privacy Policy explains how Blakes IT Solutions LLC (\"we,\" \"us,\" or \"our\") collects, uses, discloses, and safeguards your information when you use our mobile application. By using the App, you consent to the data practices described in this policy.")

            PolicySection("2. Company Information",
                "Blakes IT Solutions LLC\n1633 N Pearl St\nDenver, Colorado\n\nContact: blake@bitsyouneed.com")

            PolicySection("3. Information We Collect",
                "We collect information that you provide directly to us, including:\n\n" +
                "\u2022 Personal Information: Name, email address, phone number, and other contact details you provide when creating an account.\n\n" +
                "\u2022 Appointment Information: Details about appointments you schedule, including dates, times, service providers, and notes.\n\n" +
                "\u2022 Insurance Information: If you choose to provide it, we collect insurance provider details, policy numbers, and related information to assist with medical appointment scheduling.\n\n" +
                "\u2022 Blockchain and Wallet Information: If you connect an external cryptocurrency wallet (such as MetaMask, Coinbase Wallet, Trust Wallet, Rainbow, or Core Wallet), we collect and store your public wallet address only. We do NOT have access to your private keys, seed phrases, or wallet passwords for external wallets.\n\n" +
                "\u2022 In-App Created or Imported Wallets: If you create or import a wallet directly in our iOS app, your private keys and recovery phrases are stored ONLY on your device in the iOS Keychain. We do NOT have access to these credentials. If you lose your device without backing up your recovery phrase, your wallet cannot be recovered.\n\n" +
                "\u2022 Email User Generated Wallets: If you register with email, we generate a custodial wallet on your behalf. For these generated wallets, we store encrypted private keys and recovery phrases on our servers using AES-256 encryption to enable wallet functionality. You can export your generated wallet credentials at any time through the app settings.\n\n" +
                "\u2022 MOMAI Token Data: We track MOMAI token balances, token spending history, and token-related transactions to facilitate our token-based service model.\n\n" +
                "\u2022 Usage Data: Information about how you interact with our app, including features used, preferences set, and booking history.\n\n" +
                "\u2022 Device Information: Device type, operating system, unique device identifiers, and push notification tokens.\n\n" +
                "\u2022 Email Verification Data: Email addresses provided for account verification purposes.")

            PolicySection("4. How We Use Your Information",
                "We use the information we collect to:\n\n" +
                "\u2022 Provide, maintain, and improve our services\n" +
                "\u2022 Schedule appointments on your behalf using AI-powered calling\n" +
                "\u2022 Process MOMAI token transactions for service usage\n" +
                "\u2022 Grant promotional tokens and track token balances\n" +
                "\u2022 Send you notifications about your appointments\n" +
                "\u2022 Verify your email address and account identity\n" +
                "\u2022 Communicate with you about our services\n" +
                "\u2022 Protect against fraudulent or illegal activity\n" +
                "\u2022 Comply with legal obligations\n" +
                "\u2022 Analyze usage patterns to improve service quality")

            PolicySection("5. AI-Powered Services",
                "Our app uses artificial intelligence to make phone calls and schedule appointments on your behalf. When you request an appointment:\n\n" +
                "\u2022 Our AI system will call the service provider using the information you provide\n" +
                "\u2022 The AI will communicate your scheduling preferences and personal details necessary for booking\n" +
                "\u2022 Call recordings and transcripts may be retained for quality assurance, dispute resolution, and service improvement\n" +
                "\u2022 You authorize us to act as your agent when making these calls\n" +
                "\u2022 AI interactions are not guaranteed to be successful and may result in failed bookings")

            PolicySection("6. Blockchain and Cryptocurrency Data",
                "When using cryptocurrency features:\n\n" +
                "\u2022 Public Wallet Addresses: We store your public wallet address to identify your account, track token balances, and process token transactions.\n\n" +
                "\u2022 Transaction Data: We may store blockchain transaction hashes for record-keeping and dispute resolution.\n\n" +
                "\u2022 On-Chain Data: Information stored on public blockchains (such as Arbitrum, Avalanche, or Ethereum) is inherently public and not within our control.\n\n" +
                "\u2022 Third-Party Wallet Providers: When you connect external wallets, those providers may collect additional data subject to their own privacy policies. We do NOT have access to private keys for external wallets.\n\n" +
                "\u2022 Generated Wallet Keys: For email users with generated custodial wallets, we store encrypted private keys and recovery phrases using AES-256 encryption to provide wallet services. These are stored securely but you should export and back up your wallet credentials.")

            PolicySection("7. Information Sharing",
                "We may share your information with:\n\n" +
                "\u2022 Service Providers: Third-party companies that help us provide our services (e.g., Twilio for communications, Retell.ai and Bland.ai for AI calling, blockchain infrastructure providers)\n" +
                "\u2022 Business Partners: Healthcare providers and other businesses you request appointments with\n" +
                "\u2022 Blockchain Networks: Transaction data is recorded on public blockchain networks\n" +
                "\u2022 Legal Requirements: When required by law, court order, or to protect our rights\n" +
                "\u2022 Business Transfers: In connection with a merger, acquisition, or sale of assets\n\n" +
                "We do not sell your personal information to third parties for marketing purposes.")

            PolicySection("8. Data Security",
                "We implement appropriate technical and organizational measures to protect your personal information against unauthorized access, alteration, disclosure, or destruction, including:\n\n" +
                "\u2022 Encryption of sensitive data in transit and at rest\n" +
                "\u2022 Secure token storage using industry-standard practices\n" +
                "\u2022 Regular security assessments\n\n" +
                "However, no method of transmission over the Internet or electronic storage is 100% secure. Blockchain transactions are irreversible and publicly visible. You acknowledge and accept these inherent risks.")

            PolicySection("9. Data Retention",
                "We retain your information for as long as your account is active or as needed to provide services. Specifically:\n\n" +
                "\u2022 Account data is retained until you request deletion\n" +
                "\u2022 Transaction records may be retained for legal and accounting purposes\n" +
                "\u2022 Blockchain data is permanent and cannot be deleted\n" +
                "\u2022 AI call recordings may be retained for up to 2 years")

            PolicySection("10. Your Rights",
                "You have the right to:\n\n" +
                "\u2022 Access your personal information\n" +
                "\u2022 Correct inaccurate data\n" +
                "\u2022 Delete your account and associated data (excluding blockchain records)\n" +
                "\u2022 Opt-out of certain data uses\n" +
                "\u2022 Export your data\n" +
                "\u2022 Withdraw consent for data processing\n\n" +
                "To exercise these rights, contact us at blake@bitsyouneed.com. Note that blockchain data cannot be modified or deleted due to the immutable nature of distributed ledger technology.")

            PolicySection("11. Third-Party Services",
                "Our App integrates with third-party services including:\n\n" +
                "\u2022 Cryptocurrency wallets (MetaMask, Coinbase, Trust Wallet, Rainbow, Core)\n" +
                "\u2022 Blockchain networks (Arbitrum, Avalanche)\n" +
                "\u2022 AI service providers (Retell.ai, Bland.ai, Twilio)\n" +
                "\u2022 Cloud infrastructure providers\n\n" +
                "These services have their own privacy policies that govern their data practices. We encourage you to review their policies.")

            PolicySection("12. International Data Transfers",
                "Your information may be transferred to and processed in countries other than your own. By using our services, you consent to such transfers. We take steps to ensure your data is protected in accordance with this policy.")

            PolicySection("13. Children's Privacy",
                "Our service is not intended for children under 18. We do not knowingly collect personal information from children under 18. If you believe a child has provided us with personal information, please contact us immediately.")

            PolicySection("14. California Privacy Rights",
                "California residents have additional rights under the CCPA:\n\n" +
                "\u2022 Right to know what personal information is collected\n" +
                "\u2022 Right to delete personal information\n" +
                "\u2022 Right to opt-out of sale of personal information\n" +
                "\u2022 Right to non-discrimination for exercising privacy rights\n\n" +
                "Contact us to exercise these rights.")

            PolicySection("15. Changes to This Policy",
                "We may update this Privacy Policy from time to time. We will notify you of material changes by posting the new policy in the app and updating the \"Last Updated\" date. Your continued use of the App after changes constitutes acceptance of the updated policy.")

            PolicySection("16. Contact Us",
                "If you have questions about this Privacy Policy, please contact us:\n\nBlakes IT Solutions LLC\n1633 N Pearl St\nDenver, Colorado\nEmail: blake@bitsyouneed.com")

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PolicySection(title: String, content: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            content,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
