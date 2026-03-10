package com.momai.ui.screens.auth

import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.momai.ui.theme.BabyBlue
import com.momai.viewmodels.AuthState
import com.momai.viewmodels.AuthStep
import com.momai.viewmodels.AuthViewModel
import com.momai.MomAIApplication
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal
import com.reown.appkit.ui.openAppKit
import kotlinx.coroutines.launch

private const val TAG = "LoginScreen"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    navController: NavController,
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    val authState by viewModel.authState.collectAsState()
    val authStep by viewModel.authStep.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // Set up AppKit delegate to handle wallet session events
    DisposableEffect(Unit) {
        if (MomAIApplication.isAppKitReady) {
            try {
                val delegate = object : AppKit.ModalDelegate {
                    override fun onSessionApproved(approvedSession: Modal.Model.ApprovedSession) {
                        Log.d(TAG, "Session approved")
                        try {
                            val account = AppKit.getAccount()
                            val address = account?.address
                            if (address != null && address.startsWith("0x")) {
                                Log.d(TAG, "Wallet address: $address")
                                viewModel.walletLogin(address)
                            } else {
                                Log.w(TAG, "No valid address from AppKit.getAccount()")
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to get account after session approval", e)
                        }
                    }

                    override fun onSessionRejected(rejectedSession: Modal.Model.RejectedSession) {
                        Log.d(TAG, "Session rejected")
                    }

                    override fun onSessionUpdate(updatedSession: Modal.Model.UpdatedSession) {}
                    override fun onSessionExtend(session: Modal.Model.Session) {}
                    override fun onSessionEvent(sessionEvent: Modal.Model.SessionEvent) {}
                    override fun onSessionDelete(deletedSession: Modal.Model.DeletedSession) {}
                    override fun onSessionRequestResponse(response: Modal.Model.SessionRequestResponse) {}
                    override fun onProposalExpired(proposal: Modal.Model.ExpiredProposal) {}
                    override fun onRequestExpired(request: Modal.Model.ExpiredRequest) {}
                    override fun onConnectionStateChange(state: Modal.Model.ConnectionState) {
                        Log.d(TAG, "Connection state: ${state.isAvailable}")
                    }
                    override fun onError(error: Modal.Model.Error) {
                        Log.e(TAG, "AppKit error: ${error.throwable.message}")
                    }
                }
                AppKit.setDelegate(delegate)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to set AppKit delegate", e)
            }
        } else {
            Log.w(TAG, "AppKit not ready, skipping delegate setup")
        }

        onDispose { }
    }

    // Handle successful authentication (skip if wallet email verification in progress)
    LaunchedEffect(authState, authStep) {
        if (authState is AuthState.Authenticated &&
            authStep != AuthStep.WALLET_EMAIL_ENTRY &&
            authStep != AuthStep.WALLET_EMAIL_CODE
        ) {
            onLoginSuccess()
            viewModel.resetAuthState()
        }
    }

    // Handle wallet email verified — navigate immediately, show snackbar in background
    LaunchedEffect(authState) {
        if (authState is AuthState.WalletEmailVerified) {
            val tokens = (authState as AuthState.WalletEmailVerified).tokensGranted
            // Navigate first — don't block on snackbar
            onLoginSuccess()
            viewModel.resetAuthState()
            // Fire-and-forget snackbar (will show briefly on the new screen)
            coroutineScope.launch {
                snackbarHostState.showSnackbar(
                    message = "Welcome to the Beta! 29 USDT + $tokens MOMAI tokens sent to your wallet!",
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Show error snackbar
    LaunchedEffect(authState) {
        if (authState is AuthState.Error) {
            snackbarHostState.showSnackbar(
                message = (authState as AuthState.Error).message,
                duration = SnackbarDuration.Short
            )
        }
    }

    // Wallet email verification dialogs
    if (authStep == AuthStep.WALLET_EMAIL_ENTRY) {
        WalletEmailEntryDialog(
            authState = authState,
            onSendCode = { email -> viewModel.sendWalletTrialCode(email) },
            onSkip = {
                viewModel.skipWalletEmailVerification()
            }
        )
    }

    if (authStep == AuthStep.WALLET_EMAIL_CODE) {
        val pendingEmail by viewModel.pendingEmail.collectAsState()
        WalletEmailCodeDialog(
            authState = authState,
            email = pendingEmail,
            onVerifyCode = { code -> viewModel.verifyWalletTrialCode(code) },
            onResendCode = { viewModel.sendWalletTrialCode(pendingEmail) },
            onSkip = {
                viewModel.skipWalletEmailVerification()
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Logo
            Surface(
                modifier = Modifier.size(120.dp),
                shape = MaterialTheme.shapes.large,
                color = BabyBlue.copy(alpha = 0.2f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "MOM",
                        style = MaterialTheme.typography.headlineLarge,
                        color = BabyBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            when (authStep) {
                AuthStep.EMAIL_ENTRY,
                AuthStep.WALLET_EMAIL_ENTRY,
                AuthStep.WALLET_EMAIL_CODE -> EmailEntryStep(
                    authState = authState,
                    onSendCode = { email -> viewModel.sendEmailCode(email) },
                    onOpenWallet = {
                        if (!MomAIApplication.isAppKitReady) {
                            Log.w(TAG, "AppKit not ready, showing message")
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "Wallet connect is initializing, please try again in a moment",
                                    duration = SnackbarDuration.Short
                                )
                            }
                            return@EmailEntryStep
                        }
                        try {
                            navController.openAppKit(
                                shouldOpenChooseNetwork = false,
                                onError = { error ->
                                    Log.e(TAG, "Failed to open AppKit: $error")
                                }
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Exception opening AppKit", e)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(
                                    message = "Failed to open wallet connect. Please try again.",
                                    duration = SnackbarDuration.Short
                                )
                            }
                        }
                    }
                )
                AuthStep.CODE_ENTRY -> {
                    val pendingEmail by viewModel.pendingEmail.collectAsState()
                    CodeEntryStep(
                        authState = authState,
                        email = pendingEmail,
                        onVerifyCode = { code -> viewModel.verifyEmailCode(pendingEmail, code) },
                        onResendCode = { viewModel.sendEmailCode(pendingEmail) },
                        onGoBack = { viewModel.goBackToEmailEntry() }
                    )
                }
                AuthStep.PROFILE_COMPLETION -> ProfileCompletionStep(
                    authState = authState,
                    onCompleteProfile = { first, last, phone ->
                        viewModel.completeProfile(first, last, phone)
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
private fun EmailEntryStep(
    authState: AuthState,
    onSendCode: (String) -> Unit,
    onOpenWallet: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    Text(
        text = "Welcome!",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )

    Text(
        text = "Enter your email to get started",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(40.dp))

    OutlinedTextField(
        value = email,
        onValueChange = {
            email = it
            emailError = null
        },
        label = { Text("Email") },
        leadingIcon = {
            Icon(Icons.Default.Email, contentDescription = "Email")
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                if (validateEmail(email, onError = { emailError = it })) {
                    onSendCode(email)
                }
            }
        ),
        isError = emailError != null,
        supportingText = emailError?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = {
            if (validateEmail(email, onError = { emailError = it })) {
                onSendCode(email)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = authState !is AuthState.Loading,
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        if (authState is AuthState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Continue with Email", style = MaterialTheme.typography.labelLarge)
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // Divider
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Divider(modifier = Modifier.weight(1f))
        Text(
            text = "OR",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Divider(modifier = Modifier.weight(1f))
    }

    Spacer(modifier = Modifier.height(24.dp))

    // Connect Wallet button — opens Reown AppKit modal
    OutlinedButton(
        onClick = onOpenWallet,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = authState !is AuthState.Loading
    ) {
        Icon(
            Icons.Default.AccountBalanceWallet,
            contentDescription = "Wallet",
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text("Connect Wallet", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CodeEntryStep(
    authState: AuthState,
    email: String,
    onVerifyCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onGoBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onGoBack) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.weight(1f))
    }

    Text(
        text = "Check Your Email",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = "We sent a 6-digit code to",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
    Text(
        text = email,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(32.dp))

    // OTP Code field
    OutlinedTextField(
        value = code,
        onValueChange = {
            if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                code = it
            }
        },
        label = { Text("Verification Code") },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                if (code.length == 6) {
                    onVerifyCode(code)
                }
            }
        ),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(24.dp))

    Button(
        onClick = {
            if (code.length == 6) {
                onVerifyCode(code)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = code.length == 6 && authState !is AuthState.Loading,
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        if (authState is AuthState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Verify Code", style = MaterialTheme.typography.labelLarge)
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    TextButton(
        onClick = onResendCode,
        enabled = authState !is AuthState.Loading
    ) {
        Text("Resend Code")
    }
}

@Composable
private fun ProfileCompletionStep(
    authState: AuthState,
    onCompleteProfile: (String, String, String?) -> Unit
) {
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var firstNameError by remember { mutableStateOf<String?>(null) }
    var lastNameError by remember { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    Text(
        text = "Complete Your Profile",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(8.dp))

    Text(
        text = "Tell us a bit about yourself",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    Spacer(modifier = Modifier.height(32.dp))

    OutlinedTextField(
        value = firstName,
        onValueChange = {
            firstName = it
            firstNameError = null
        },
        label = { Text("First Name") },
        leadingIcon = {
            Icon(Icons.Default.Person, contentDescription = "First Name")
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) }
        ),
        isError = firstNameError != null,
        supportingText = firstNameError?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedTextField(
        value = lastName,
        onValueChange = {
            lastName = it
            lastNameError = null
        },
        label = { Text("Last Name") },
        leadingIcon = {
            Icon(Icons.Default.Person, contentDescription = "Last Name")
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Down) }
        ),
        isError = lastNameError != null,
        supportingText = lastNameError?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("Phone (optional)") },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                if (validateProfile(firstName, lastName, { firstNameError = it }, { lastNameError = it })) {
                    onCompleteProfile(firstName, lastName, phone.ifBlank { null })
                }
            }
        ),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = {
            if (validateProfile(firstName, lastName, { firstNameError = it }, { lastNameError = it })) {
                onCompleteProfile(firstName, lastName, phone.ifBlank { null })
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        enabled = authState !is AuthState.Loading,
        colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
    ) {
        if (authState is AuthState.Loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text("Get Started", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun WalletEmailEntryDialog(
    authState: AuthState,
    onSendCode: (String) -> Unit,
    onSkip: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var emailError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { /* Don't dismiss on outside click */ },
        title = {
            Text(
                "Verify Your Email",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    "Confirm your email to receive 10 free MOMAI tokens and gas for your wallet!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = null
                    },
                    label = { Text("Email") },
                    leadingIcon = {
                        Icon(Icons.Default.Email, contentDescription = "Email")
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Done
                    ),
                    isError = emailError != null,
                    supportingText = emailError?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (validateEmail(email, onError = { emailError = it })) {
                        onSendCode(email)
                    }
                },
                enabled = authState !is AuthState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
            ) {
                if (authState is AuthState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Send Code")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        }
    )
}

@Composable
private fun WalletEmailCodeDialog(
    authState: AuthState,
    email: String,
    onVerifyCode: (String) -> Unit,
    onResendCode: () -> Unit,
    onSkip: () -> Unit
) {
    var code by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { /* Don't dismiss on outside click */ },
        title = {
            Text(
                "Enter Verification Code",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    "We sent a 6-digit code to",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    email,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                            code = it
                        }
                    },
                    label = { Text("Verification Code") },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onResendCode,
                    enabled = authState !is AuthState.Loading
                ) {
                    Text("Resend Code", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (code.length == 6) onVerifyCode(code) },
                enabled = code.length == 6 && authState !is AuthState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
            ) {
                if (authState is AuthState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Verify")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        }
    )
}

private fun validateEmail(email: String, onError: (String) -> Unit): Boolean {
    if (email.isBlank()) {
        onError("Email is required")
        return false
    }
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
        onError("Please enter a valid email")
        return false
    }
    return true
}

private fun validateProfile(
    firstName: String,
    lastName: String,
    onFirstNameError: (String) -> Unit,
    onLastNameError: (String) -> Unit
): Boolean {
    var valid = true
    if (firstName.isBlank()) {
        onFirstNameError("First name is required")
        valid = false
    }
    if (lastName.isBlank()) {
        onLastNameError("Last name is required")
        valid = false
    }
    return valid
}
