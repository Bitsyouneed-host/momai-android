package com.momai.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.AuthState
import com.momai.viewmodels.AuthViewModel

@Composable
fun ConnectEmailScreen(
    navController: NavController,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val authState by authViewModel.authState.collectAsState()

    var email by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(0) } // 0=email entry, 1=code entry, 2=success
    var tokensGranted by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // React to auth state changes
    LaunchedEffect(authState) {
        when (val state = authState) {
            is AuthState.Success -> {
                if (step == 0) {
                    step = 1
                    errorMessage = null
                }
            }
            is AuthState.WalletEmailVerified -> {
                tokensGranted = state.tokensGranted
                step = 2
                errorMessage = null
            }
            is AuthState.Authenticated -> {
                if (step == 1) {
                    step = 2
                    errorMessage = null
                }
            }
            is AuthState.Error -> {
                errorMessage = state.message
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Connect Email") },
                navigationIcon = {
                    IconButton(onClick = {
                        authViewModel.resetAuthState()
                        navController.popBackStack()
                    }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BabyBlue,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (step) {
                0 -> {
                    val keyboardController = LocalSoftwareKeyboardController.current
                    val focusManager = LocalFocusManager.current
                    EmailEntryStep(
                        email = email,
                        onEmailChange = { email = it },
                        isLoading = authState is AuthState.Loading,
                        errorMessage = errorMessage,
                        onSendCode = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            errorMessage = null
                            authViewModel.sendWalletTrialCode(email.trim())
                        }
                    )
                }
                1 -> {
                    val keyboardController = LocalSoftwareKeyboardController.current
                    val focusManager = LocalFocusManager.current
                    CodeEntryStep(
                        email = email,
                        code = code,
                        onCodeChange = { code = it },
                        isLoading = authState is AuthState.Loading,
                        errorMessage = errorMessage,
                        onVerify = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            errorMessage = null
                            authViewModel.verifyWalletTrialCode(code.trim())
                        },
                        onResend = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            errorMessage = null
                            code = ""
                            authViewModel.sendWalletTrialCode(email.trim())
                        }
                    )
                }
                2 -> SuccessStep(
                    tokensGranted = tokensGranted,
                    onDone = {
                        authViewModel.resetAuthState()
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

@Composable
private fun EmailEntryStep(
    email: String,
    onEmailChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onSendCode: () -> Unit
) {
    Spacer(modifier = Modifier.height(32.dp))

    Icon(
        Icons.Default.Email,
        contentDescription = null,
        tint = BabyBlue,
        modifier = Modifier.size(64.dp)
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        "Connect Your Email",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        "Verify your email to receive 29 USDT + 10 MOMAI tokens and get gas fees covered! This USDT is for testing while we are on testnet. When we move to mainnet, the app will accept real USDT.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email address") },
        placeholder = { Text("you@example.com") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { if (email.contains("@")) onSendCode() }),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )

    if (errorMessage != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            errorMessage,
            color = Color(0xFFEF4444),
            style = MaterialTheme.typography.bodySmall
        )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = onSendCode,
        enabled = email.contains("@") && !isLoading,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text("Send Verification Code", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun CodeEntryStep(
    email: String,
    code: String,
    onCodeChange: (String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    onVerify: () -> Unit,
    onResend: () -> Unit
) {
    Spacer(modifier = Modifier.height(32.dp))

    Icon(
        Icons.Default.MarkEmailRead,
        contentDescription = null,
        tint = BabyBlue,
        modifier = Modifier.size(64.dp)
    )

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        "Enter Verification Code",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        "We sent a 6-digit code to $email",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    OutlinedTextField(
        value = code,
        onValueChange = { if (it.length <= 6) onCodeChange(it) },
        label = { Text("Verification code") },
        placeholder = { Text("000000") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { if (code.length == 6) onVerify() }),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    )

    if (errorMessage != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            errorMessage,
            color = Color(0xFFEF4444),
            style = MaterialTheme.typography.bodySmall
        )
    }

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = onVerify,
        enabled = code.length == 6 && !isLoading,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp
            )
        } else {
            Text("Verify & Connect", fontWeight = FontWeight.Bold)
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    TextButton(onClick = onResend, enabled = !isLoading) {
        Text("Resend Code", color = BabyBlue)
    }
}

@Composable
private fun SuccessStep(
    tokensGranted: Int,
    onDone: () -> Unit
) {
    Spacer(modifier = Modifier.height(32.dp))

    Icon(
        Icons.Default.Celebration,
        contentDescription = null,
        tint = Color(0xFFF97316),
        modifier = Modifier.size(80.dp)
    )

    Spacer(modifier = Modifier.height(20.dp))

    Text(
        "Welcome to the MVP/Beta!",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF97316).copy(alpha = 0.08f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "The creator has given you:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "29 USDT",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF22C55E)
            )
            if (tokensGranted > 0) {
                Text(
                    "+ $tokensGranted MOMAI Tokens + Gas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF97316)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    Text(
        "We also covered your gas fees so you can start transacting right away! This USDT is for testing while we are on testnet. When we move to mainnet, the app will accept real USDT.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(12.dp))

    Text(
        "Have fun and thank you for playing!",
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = BabyBlue,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onDone,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        Text("Let's Go!", fontWeight = FontWeight.Bold)
    }
}
