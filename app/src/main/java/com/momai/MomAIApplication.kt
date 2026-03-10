package com.momai

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.reown.android.Core
import com.reown.android.CoreClient
import com.reown.android.relay.ConnectionType
import com.reown.appkit.client.AppKit
import com.reown.appkit.client.Modal
import com.momai.wallet.avalancheFuji
import dagger.hilt.android.HiltAndroidApp

/**
 * Main Application class for MOM AI
 * Initializes Firebase, Hilt, and notification channels
 */
@HiltAndroidApp
class MomAIApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Initialize Firebase
        FirebaseApp.initializeApp(this)

        // Initialize Reown AppKit (WalletConnect)
        initializeAppKit()

        // Create notification channels
        createNotificationChannels()
    }

    private fun initializeAppKit() {
        try {
            val projectId = "33fc419560847be572c383817fcaac03"
            val appMetaData = Core.Model.AppMetaData(
                name = "MOM AI",
                description = "AI-powered appointment booking",
                url = "https://momai.app",
                icons = listOf("https://momai.app/icon.png"),
                redirect = "momai://wc"
            )

            CoreClient.initialize(
                projectId = projectId,
                connectionType = ConnectionType.AUTOMATIC,
                application = this,
                metaData = appMetaData,
                onError = { error ->
                    Log.e(TAG, "CoreClient init error: ${error.throwable.message}")
                    isAppKitReady = false
                }
            )

            // Featured wallets: Core, MetaMask, Trust Wallet, Coinbase Wallet
            val recommendedWallets = listOf(
                "f323633c1f67055a45aac84e321af6ffe46322da677ffdd32f9bc1e33bafe29c", // Core
                "c57ca95b47569778a828d19178114f4db188b89b763c899ba0be274e97267d96", // MetaMask
                "4622a2b2d6af1c9844944291e5e7351a6aa24cd7b23099efac1b2fd875da31a0", // Trust Wallet
                "fd20dc426fb37566d803205b19bbc1d4096b248ac04548e3cfb6b3a38bd033aa", // Coinbase Wallet
            )

            // Hide Binance and SafePal from featured list
            val excludedWallets = listOf(
                "8a0ee50d1f22f6651afcae7eb4253e52a3310b90af5daef78a8c4929a9bb99d4", // Binance
                "0b415a746fb9ee99cce155c2ceca0c6f6061b1dbca2d722b3ba16381d0562150", // SafePal
            )

            AppKit.initialize(
                init = Modal.Params.Init(
                    core = CoreClient,
                    includeWalletIds = recommendedWallets,
                    excludedWalletIds = excludedWallets
                ),
                onSuccess = {
                    Log.d(TAG, "AppKit initialized successfully")
                    // Set recommended chains for wallet connections
                    AppKit.setChains(listOf(avalancheFuji))
                    isAppKitReady = true
                },
                onError = { error ->
                    Log.e(TAG, "AppKit init error: ${error.throwable.message}")
                    isAppKitReady = false
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize AppKit", e)
            isAppKitReady = false
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = ContextCompat.getSystemService(
                this,
                NotificationManager::class.java
            ) as NotificationManager

            // Main notification channel
            val mainChannel = NotificationChannel(
                CHANNEL_ID_MAIN,
                "MOM AI Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "General notifications from MOM AI"
                enableLights(true)
                lightColor = ContextCompat.getColor(this@MomAIApplication, R.color.baby_blue)
                enableVibration(true)
                setShowBadge(true)
            }

            // Appointment reminders channel
            val reminderChannel = NotificationChannel(
                CHANNEL_ID_REMINDERS,
                "Appointment Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders for upcoming appointments"
                enableLights(true)
                lightColor = ContextCompat.getColor(this@MomAIApplication, R.color.baby_blue)
                enableVibration(true)
                setShowBadge(true)
            }

            // AI Booking updates channel
            val bookingChannel = NotificationChannel(
                CHANNEL_ID_BOOKING,
                "AI Booking Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Updates about AI booking requests"
                enableLights(true)
                lightColor = ContextCompat.getColor(this@MomAIApplication, R.color.baby_blue)
                enableVibration(false)
                setShowBadge(true)
            }

            // Subscription updates channel
            val subscriptionChannel = NotificationChannel(
                CHANNEL_ID_SUBSCRIPTION,
                "Subscription Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Updates about your subscription"
                enableLights(false)
                enableVibration(false)
                setShowBadge(false)
            }

            // Register all channels
            notificationManager.createNotificationChannels(
                listOf(
                    mainChannel,
                    reminderChannel,
                    bookingChannel,
                    subscriptionChannel
                )
            )
        }
    }

    companion object {
        private const val TAG = "MomAIApplication"
        const val CHANNEL_ID_MAIN = "mom_ai_main"
        const val CHANNEL_ID_REMINDERS = "mom_ai_reminders"
        const val CHANNEL_ID_BOOKING = "mom_ai_booking"
        const val CHANNEL_ID_SUBSCRIPTION = "mom_ai_subscription"

        /** Whether AppKit (WalletConnect) initialized successfully */
        @Volatile
        var isAppKitReady: Boolean = false
            private set
    }
}
