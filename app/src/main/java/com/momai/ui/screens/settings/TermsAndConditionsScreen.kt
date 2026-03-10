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
fun TermsAndConditionsScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Terms & Conditions", fontWeight = FontWeight.Bold) },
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
                "Terms and Conditions",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Last Updated: January 2026",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            TermsSection("1. Agreement to Terms",
                "By accessing or using the MOM AI mobile application (\"App\"), you agree to be bound by these Terms and Conditions (\"Terms\"). If you do not agree to these Terms, do not use the App.\n\n" +
                "These Terms constitute a legally binding agreement between you and Blakes IT Solutions LLC (\"Company,\" \"we,\" \"us,\" or \"our\").\n\n" +
                "PLEASE READ THESE TERMS CAREFULLY, INCLUDING THE SECTIONS ON CRYPTOCURRENCY RISKS, LIMITATION OF LIABILITY, AND DISPUTE RESOLUTION.")

            TermsSection("2. Description of Service",
                "MOM AI is an appointment scheduling application that uses artificial intelligence to:\n\n" +
                "\u2022 Make phone calls to businesses and service providers on your behalf\n" +
                "\u2022 Schedule, cancel, and reschedule appointments based on your preferences\n" +
                "\u2022 Send reminders and notifications about your appointments\n" +
                "\u2022 Store and manage your appointment history\n" +
                "\u2022 Sync with your device calendar\n" +
                "\u2022 Process payments through MOMAI cryptocurrency tokens\n\n" +
                "By using our service, you authorize MOM AI to act as your agent when communicating with third parties to schedule appointments.")

            TermsSection("3. Eligibility and User Accounts",
                "To use the App, you must:\n\n" +
                "\u2022 Be at least 18 years old\n" +
                "\u2022 Have the legal capacity to enter into binding contracts\n" +
                "\u2022 Provide accurate and complete registration information\n" +
                "\u2022 Verify your email address when required\n" +
                "\u2022 Maintain the security of your account credentials and wallet\n" +
                "\u2022 Notify us immediately of any unauthorized use\n" +
                "\u2022 Accept responsibility for all activities under your account\n\n" +
                "We reserve the right to suspend or terminate accounts that violate these Terms without prior notice or refund.")

            TermsSection("4. AI Calling Services",
                "When you request an appointment through our AI calling service:\n\n" +
                "\u2022 You authorize us to place calls on your behalf using AI technology\n" +
                "\u2022 You confirm that the information you provide is accurate and complete\n" +
                "\u2022 You understand that appointment confirmations depend on provider availability\n" +
                "\u2022 You acknowledge that AI interactions may not always be successful\n" +
                "\u2022 You agree that we are not responsible for actions taken by third-party providers\n" +
                "\u2022 You understand that call recordings and transcripts may be retained\n\n" +
                "WE MAKE REASONABLE EFFORTS TO ACCURATELY CONVEY YOUR REQUESTS, BUT WE CANNOT AND DO NOT GUARANTEE APPOINTMENT OUTCOMES. AI TECHNOLOGY IS INHERENTLY IMPERFECT AND MAY MISUNDERSTAND, MISCOMMUNICATE, OR FAIL ENTIRELY.")

            TermsSection("5. MOMAI Tokens and Cryptocurrency",
                "IMPORTANT - PLEASE READ CAREFULLY:\n\n" +
                "The App utilizes MOMAI tokens (\"Tokens\") for service payments. By using Tokens, you acknowledge and agree:\n\n" +
                "\u2022 NO INVESTMENT OR SECURITY: MOMAI Tokens are utility tokens for use within the App only. They are NOT investments, securities, commodities, or any form of financial instrument. We make NO representations regarding future value.\n\n" +
                "\u2022 NO GUARANTEED VALUE: Tokens have NO guaranteed monetary value. Their value may fluctuate or become worthless. You should NOT purchase or acquire Tokens with any expectation of profit.\n\n" +
                "\u2022 IRREVERSIBLE TRANSACTIONS: Blockchain transactions are final and irreversible. We cannot reverse, cancel, or refund Token transactions once confirmed on the blockchain.\n\n" +
                "\u2022 TOKEN SPENDING: Tokens are spent when booking requests are initiated. Tokens are NOT refunded if bookings fail, are cancelled by providers, or if you miss appointments.\n\n" +
                "\u2022 ESCROW AND REFUNDS: Tokens may be held in escrow during pending bookings. Refund policies for cancelled bookings are at our sole discretion and subject to change.\n\n" +
                "\u2022 WALLET SECURITY: You are solely responsible for securing your cryptocurrency wallet, private keys, and seed phrases. We are NOT responsible for lost, stolen, or compromised wallets.\n\n" +
                "\u2022 REGULATORY UNCERTAINTY: Cryptocurrency regulations vary by jurisdiction and may change. You are responsible for compliance with applicable laws in your jurisdiction.")

            TermsSection("6. Wallet Connection and Security",
                "EXTERNAL WALLETS (MetaMask, Coinbase, Trust Wallet, etc.):\n" +
                "\u2022 You are solely responsible for maintaining the security of your wallet\n" +
                "\u2022 We do NOT have access to your private keys or seed phrases\n" +
                "\u2022 We are NOT responsible for any losses due to wallet compromise, phishing, malware, or user error\n" +
                "\u2022 Lost or stolen wallet credentials cannot be recovered by us\n\n" +
                "IN-APP CREATED OR IMPORTED WALLETS (iOS):\n" +
                "\u2022 Private keys and recovery phrases are stored ONLY on your device\n" +
                "\u2022 We do NOT have access to these credentials\n" +
                "\u2022 If you lose your device without backing up your recovery phrase, your wallet CANNOT be recovered by anyone\n" +
                "\u2022 You are solely responsible for backing up your recovery phrase\n\n" +
                "GENERATED CUSTODIAL WALLETS (Email users):\n" +
                "\u2022 We generate and manage a wallet on your behalf\n" +
                "\u2022 Encrypted private keys and recovery phrases are stored on our servers\n" +
                "\u2022 While we use AES-256 encryption, you should export and back up your wallet\n" +
                "\u2022 We are NOT responsible for losses if our systems are compromised\n" +
                "\u2022 You can export your wallet credentials through app settings\n\n" +
                "FOR ALL WALLET TYPES:\n" +
                "\u2022 You are responsible for ensuring sufficient gas fees for transactions\n" +
                "\u2022 You acknowledge that cryptocurrency carries inherent risks\n" +
                "\u2022 BY USING WALLET FEATURES, YOU ASSUME ALL RISKS ASSOCIATED WITH CRYPTOCURRENCY OWNERSHIP AND TRANSACTIONS.")

            TermsSection("7. User Responsibilities",
                "You agree to:\n\n" +
                "\u2022 Provide accurate contact and personal information\n" +
                "\u2022 Keep appointments or cancel with appropriate notice\n" +
                "\u2022 Use the App only for lawful purposes\n" +
                "\u2022 Not misuse or abuse the AI calling system\n" +
                "\u2022 Not use the App to harass businesses or individuals\n" +
                "\u2022 Not attempt to exploit, hack, or manipulate the Token system\n" +
                "\u2022 Not use the App for fraudulent bookings or spam calls\n" +
                "\u2022 Respect the terms of service of third-party providers\n" +
                "\u2022 Comply with all applicable laws and regulations")

            TermsSection("8. Fees, Payments, and Refunds",
                "\u2022 Token-Based Services: Certain features require MOMAI Tokens. Token costs are displayed before initiating actions.\n\n" +
                "\u2022 Promotional Tokens: Free promotional tokens may be granted at our discretion and may be revoked or expire without notice.\n\n" +
                "\u2022 No Cash Value: Tokens cannot be exchanged for cash, fiat currency, or other cryptocurrencies through us.\n\n" +
                "\u2022 Refund Policy: Token refunds are NOT guaranteed. Refunds for failed bookings, cancellations, or technical issues are at our sole discretion.\n\n" +
                "\u2022 Price Changes: We reserve the right to change Token costs for services at any time without prior notice.\n\n" +
                "\u2022 Gas Fees: You are responsible for all blockchain transaction fees (gas) associated with Token transactions.")

            TermsSection("9. Intellectual Property",
                "The App, including its content, features, functionality, MOMAI brand, and technology, is owned by Blakes IT Solutions LLC and is protected by copyright, trademark, and other intellectual property laws. You may not copy, modify, distribute, reverse engineer, or create derivative works from any part of the App without our express written consent.")

            TermsSection("10. DISCLAIMER OF WARRANTIES",
                "THE APP AND ALL SERVICES ARE PROVIDED \"AS IS\" AND \"AS AVAILABLE\" WITHOUT WARRANTIES OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO IMPLIED WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE, AND NON-INFRINGEMENT.\n\n" +
                "WE DO NOT WARRANT THAT:\n\n" +
                "\u2022 The App will be uninterrupted, secure, or error-free\n" +
                "\u2022 AI calls will always be successful or accurate\n" +
                "\u2022 Appointments will be confirmed as requested\n" +
                "\u2022 Third-party providers will honor scheduled appointments\n" +
                "\u2022 Token transactions will process without delays or errors\n" +
                "\u2022 The blockchain networks will function properly\n" +
                "\u2022 Token values will remain stable or increase\n\n" +
                "WE ARE NOT RESPONSIBLE FOR THE ACTIONS, POLICIES, SERVICES, OR FAILURES OF THIRD-PARTY BUSINESSES, WALLET PROVIDERS, OR BLOCKCHAIN NETWORKS.")

            TermsSection("11. LIMITATION OF LIABILITY",
                "TO THE MAXIMUM EXTENT PERMITTED BY APPLICABLE LAW:\n\n" +
                "BLAKES IT SOLUTIONS LLC, ITS OFFICERS, DIRECTORS, EMPLOYEES, AGENTS, AND AFFILIATES SHALL NOT BE LIABLE FOR ANY:\n\n" +
                "\u2022 INDIRECT, INCIDENTAL, SPECIAL, CONSEQUENTIAL, OR PUNITIVE DAMAGES\n" +
                "\u2022 LOSS OF PROFITS, REVENUE, DATA, OR GOODWILL\n" +
                "\u2022 LOSS OF CRYPTOCURRENCY OR TOKEN VALUE\n" +
                "\u2022 FAILED OR MISSED APPOINTMENTS\n" +
                "\u2022 UNAUTHORIZED ACCESS TO YOUR WALLET OR ACCOUNT\n" +
                "\u2022 ERRORS OR OMISSIONS IN AI COMMUNICATIONS\n" +
                "\u2022 ACTIONS OF THIRD-PARTY SERVICE PROVIDERS\n" +
                "\u2022 BLOCKCHAIN NETWORK FAILURES OR DELAYS\n" +
                "\u2022 ANY DAMAGES EXCEEDING THE AMOUNT YOU PAID TO US IN THE PAST 12 MONTHS (OR \$100, WHICHEVER IS GREATER)\n\n" +
                "SOME JURISDICTIONS DO NOT ALLOW LIMITATION OF LIABILITY FOR CERTAIN DAMAGES. IN SUCH JURISDICTIONS, OUR LIABILITY IS LIMITED TO THE MAXIMUM EXTENT PERMITTED BY LAW.")

            TermsSection("12. ASSUMPTION OF RISK",
                "BY USING THE APP, YOU EXPRESSLY ACKNOWLEDGE AND ASSUME THE FOLLOWING RISKS:\n\n" +
                "\u2022 AI technology may produce inaccurate, incomplete, or failed results\n" +
                "\u2022 Cryptocurrency values are highly volatile and may decrease to zero\n" +
                "\u2022 Blockchain transactions are irreversible\n" +
                "\u2022 Wallet security is your sole responsibility\n" +
                "\u2022 Third-party providers may cancel, change, or fail to honor appointments\n" +
                "\u2022 Regulatory changes may affect Token usability\n" +
                "\u2022 Technical failures may result in lost Tokens or failed transactions\n\n" +
                "YOU AGREE THAT WE ARE NOT RESPONSIBLE FOR ANY LOSSES RESULTING FROM THESE RISKS.")

            TermsSection("13. Indemnification",
                "You agree to indemnify, defend, and hold harmless Blakes IT Solutions LLC and its officers, directors, employees, agents, and affiliates from and against any and all claims, damages, losses, liabilities, costs, and expenses (including reasonable attorneys' fees) arising from or related to:\n\n" +
                "\u2022 Your use of the App\n" +
                "\u2022 Your violation of these Terms\n" +
                "\u2022 Your violation of any applicable laws or regulations\n" +
                "\u2022 Your violation of any third-party rights\n" +
                "\u2022 Any content or information you provide\n" +
                "\u2022 Your cryptocurrency or wallet activities")

            TermsSection("14. Dispute Resolution and Arbitration",
                "PLEASE READ THIS SECTION CAREFULLY. IT AFFECTS YOUR LEGAL RIGHTS.\n\n" +
                "\u2022 Informal Resolution: Before filing any legal claim, you agree to contact us at blake@bitsyouneed.com and attempt to resolve the dispute informally for at least 30 days.\n\n" +
                "\u2022 Binding Arbitration: Any dispute not resolved informally shall be resolved by binding arbitration administered by the American Arbitration Association under its Consumer Arbitration Rules. Arbitration shall take place in Denver, Colorado.\n\n" +
                "\u2022 CLASS ACTION WAIVER: YOU AGREE TO RESOLVE DISPUTES ONLY ON AN INDIVIDUAL BASIS AND WAIVE ANY RIGHT TO PARTICIPATE IN CLASS ACTIONS, CLASS ARBITRATIONS, OR REPRESENTATIVE ACTIONS.\n\n" +
                "\u2022 Small Claims Exception: Either party may bring claims in small claims court if eligible.\n\n" +
                "\u2022 Injunctive Relief: We may seek injunctive relief in any court for intellectual property violations.")

            TermsSection("15. Termination",
                "We may terminate or suspend your access to the App at any time, with or without cause, with or without notice. Upon termination:\n\n" +
                "\u2022 Your right to use the App will immediately cease\n" +
                "\u2022 You may lose access to any remaining Tokens in your account\n" +
                "\u2022 We are not obligated to provide refunds for unused Tokens\n" +
                "\u2022 Provisions of these Terms that should survive termination will remain in effect")

            TermsSection("16. Governing Law",
                "These Terms shall be governed by and construed in accordance with the laws of the State of Colorado, United States, without regard to its conflict of law provisions. You consent to the exclusive jurisdiction of the state and federal courts located in Denver, Colorado for any legal proceedings not subject to arbitration.")

            TermsSection("17. Severability",
                "If any provision of these Terms is found to be unenforceable or invalid, that provision shall be limited or eliminated to the minimum extent necessary, and the remaining provisions shall remain in full force and effect.")

            TermsSection("18. Entire Agreement",
                "These Terms, together with our Privacy Policy, constitute the entire agreement between you and Blakes IT Solutions LLC regarding the App and supersede all prior agreements and understandings.")

            TermsSection("19. Changes to Terms",
                "We reserve the right to modify these Terms at any time. We will notify you of material changes through the App or by email. Your continued use of the App after changes become effective constitutes acceptance of the new Terms. If you do not agree to the modified Terms, you must stop using the App.")

            TermsSection("20. Contact Information",
                "For questions about these Terms, contact us:\n\nBlakes IT Solutions LLC\n1633 N Pearl St\nDenver, Colorado\nEmail: blake@bitsyouneed.com")

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun TermsSection(title: String, content: String) {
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
