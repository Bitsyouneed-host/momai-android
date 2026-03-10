package com.momai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.navigation.material.BottomSheetNavigator
import com.google.accompanist.navigation.material.ExperimentalMaterialNavigationApi
import com.google.accompanist.navigation.material.ModalBottomSheetLayout
import com.google.firebase.messaging.FirebaseMessaging
import com.momai.navigation.Screen
import com.momai.services.TokenManager
import com.momai.ui.screens.auth.LoginScreen
import com.momai.ui.screens.home.HomeScreen
import com.momai.ui.screens.PlaceholderScreen
import com.momai.ui.screens.appointments.AppointmentListScreen
import com.momai.ui.screens.appointments.NewAppointmentScreen
import com.momai.ui.screens.booking.BookingListScreen
import com.momai.ui.screens.booking.MomMeScreen
import com.momai.ui.screens.booking.NewBookingScreen
import com.momai.ui.screens.providers.ProviderListScreen
import com.momai.ui.screens.providers.ProviderSearchScreen
import com.momai.ui.screens.settings.AboutScreen
import com.momai.ui.screens.settings.ChangePasswordScreen
import com.momai.ui.screens.settings.ExportWalletScreen
import com.momai.ui.screens.settings.SendFundsScreen
import com.momai.ui.screens.settings.ConnectEmailScreen
import com.momai.ui.screens.settings.ContactUsScreen
import com.momai.ui.screens.settings.PrivacyPolicyScreen
import com.momai.ui.screens.settings.ProfileScreen
import com.momai.ui.screens.settings.SettingsScreen
import com.momai.ui.screens.settings.InsuranceInfoScreen
import com.momai.ui.screens.settings.TermsAndConditionsScreen
import com.momai.ui.screens.subscription.PaymentScreen
import com.momai.ui.screens.subscription.SubscriptionScreen
import com.momai.ui.theme.MomAITheme
import com.momai.viewmodels.AuthViewModel
import com.reown.appkit.client.AppKit
import com.reown.appkit.ui.appKitGraph
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Main Activity for MOM AI app
 * Sets up Jetpack Compose, navigation, and handles permissions
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenManager: TokenManager

    // Notification permission launcher for Android 13+
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Permission granted, register FCM token
            registerFCMToken()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission on Android 13+
        requestNotificationPermission()

        // Register FCM token if not already registered
        if (tokenManager.hasToken() && !tokenManager.isDeviceTokenRegistered()) {
            registerFCMToken()
        }

        setContent {
            MomAITheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MomAIApp()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // IMPORTANT: Update the activity's intent so the Reown SDK can process wallet callbacks
        setIntent(intent)

        // Forward wallet deep links to AppKit for session/transaction handling
        intent.data?.toString()?.let { uri ->
            if (uri.startsWith("momai://")) {
                Log.d("MainActivity", "Forwarding deep link to AppKit: $uri")
                if (MomAIApplication.isAppKitReady) {
                    AppKit.handleDeepLink(uri) { error ->
                        Log.e("MainActivity", "AppKit deep link error: ${error.throwable.message}")
                    }
                }
            }
        }

        // Handle notification taps
        handleIntent(intent)
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Permission already granted
                    registerFCMToken()
                }
                shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) -> {
                    // Show rationale and request permission
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                else -> {
                    // Request permission
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        } else {
            // No need to request permission on older Android versions
            registerFCMToken()
        }
    }

    private fun registerFCMToken() {
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                tokenManager.saveDeviceToken(token)
                // The actual registration with backend will happen in the app
            }
        }
    }

    private fun handleIntent(intent: Intent?) {
        intent?.extras?.let { extras ->
            // Handle notification data
            val type = extras.getString("type")
            val appointmentId = extras.getString("appointmentId")
            val requestId = extras.getString("requestId")

            // Navigate based on notification type
            // This would be implemented with navigation actions
            when (type) {
                "appointment_reminder" -> {
                    // Navigate to appointment detail
                }
                "booking_complete", "booking_failed" -> {
                    // Navigate to booking detail
                }
            }
        }
    }
}

/**
 * Main composable for the app
 * Handles navigation and authentication state
 */
@OptIn(ExperimentalMaterialApi::class, ExperimentalMaterialNavigationApi::class)
@Composable
fun MomAIApp(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val sheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true
    )
    val bottomSheetNavigator = BottomSheetNavigator(sheetState)
    val navController = rememberNavController(bottomSheetNavigator)
    val isAuthenticated by authViewModel.isAuthenticated.collectAsState()
    val user by authViewModel.currentUser.collectAsState()
    val tokenBalance by authViewModel.tokenBalance.collectAsState()

    // Determine start destination based on auth state
    val startDestination = if (isAuthenticated) {
        Screen.Home.route
    } else {
        Screen.Login.route
    }

    LaunchedEffect(isAuthenticated) {
        if (!isAuthenticated) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    ModalBottomSheetLayout(
        bottomSheetNavigator = bottomSheetNavigator,
        sheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        NavHost(
            navController = navController,
            startDestination = startDestination
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    navController = navController,
                    onLoginSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Home.route) {
                HomeScreen(
                    navController = navController,
                    user = user,
                    tokenBalance = tokenBalance?.balance ?: 0
                )
            }

            // Bottom nav tabs
            composable(Screen.AppointmentList.route) {
                AppointmentListScreen(navController = navController)
            }
            composable(Screen.BookingList.route) {
                BookingListScreen(navController = navController)
            }
            composable(Screen.ProviderList.route) {
                ProviderListScreen(navController = navController)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    navController = navController,
                    user = user,
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Quick action destinations
            composable(Screen.MomMe.route) {
                MomMeScreen(navController = navController, user = user)
            }
            composable(Screen.NewAppointment.route) {
                NewAppointmentScreen(navController = navController)
            }
            composable(Screen.NewAIBooking.route) {
                NewBookingScreen(navController = navController)
            }
            composable(Screen.ProviderSearch.route) {
                ProviderSearchScreen(navController = navController, user = user)
            }
            composable(Screen.Subscription.route) {
                SubscriptionScreen(navController = navController)
            }
            composable(Screen.Paywall.route) { backStackEntry ->
                val planId = backStackEntry.arguments?.getString("planId") ?: "pro"
                PaymentScreen(
                    navController = navController,
                    planId = planId
                )
            }

            // Settings sub-screens (placeholders for now)
            composable(Screen.Profile.route) {
                ProfileScreen(navController = navController)
            }
            composable(Screen.InsuranceInfo.route) {
                InsuranceInfoScreen(navController = navController)
            }
            composable(Screen.EmergencyContact.route) {
                PlaceholderScreen(title = "Emergency Contact", navController = navController)
            }
            composable(Screen.NotificationSettings.route) {
                PlaceholderScreen(title = "Notifications", navController = navController)
            }

            // Legal & Support screens
            composable(Screen.PrivacyPolicy.route) {
                PrivacyPolicyScreen(navController = navController)
            }
            composable(Screen.TermsAndConditions.route) {
                TermsAndConditionsScreen(navController = navController)
            }
            composable(Screen.ContactUs.route) {
                ContactUsScreen(navController = navController)
            }
            composable(Screen.About.route) {
                AboutScreen(navController = navController)
            }
            composable(Screen.ChangePassword.route) {
                ChangePasswordScreen(navController = navController)
            }
            composable(Screen.ExportWallet.route) {
                ExportWalletScreen(navController = navController)
            }
            composable(Screen.SendFunds.route) {
                SendFundsScreen(navController = navController)
            }
            composable(Screen.ConnectEmail.route) {
                ConnectEmailScreen(navController = navController)
            }

            // AppKit (WalletConnect) bottom sheet routes
            appKitGraph(navController)
        }
    }
}
