# MOM AI - Android App

The native Android client for **MOM AI** — an AI-powered appointment booking platform with Web3 integration. Users describe what they need, and AI calls or texts businesses to book appointments on their behalf. Built with Kotlin, Jetpack Compose, and Material 3.

## Tech Stack

| Technology | Purpose |
|-----------|---------|
| **Kotlin** | Language |
| **Jetpack Compose** | Declarative UI framework |
| **Material 3** | Design system |
| **Hilt** | Dependency injection |
| **Retrofit + OkHttp** | Networking + HTTP client |
| **Kotlin Coroutines + Flow** | Async operations |
| **EncryptedSharedPreferences** | Secure token storage |
| **Firebase Cloud Messaging** | Push notifications |
| **Reown (WalletConnect)** | External wallet connection (Core app) |
| **ethers / Web3** | On-chain contract reads (balances, NFT status) |

## Getting Started

```bash
git clone https://github.com/Bitsyouneed-host/momai-android.git
cd momai-android
```

1. Open the project in **Android Studio** (Hedgehog or newer)
2. Sync Gradle files
3. Add your `google-services.json` from Firebase Console to `app/`
4. Build and run on device or emulator (API 26+)

### Prerequisites

- Android Studio Hedgehog+
- JDK 17
- Android SDK 34
- Firebase project with FCM enabled
- Physical device recommended (for wallet features)

### Configuration

The backend API URL is configured in `app/build.gradle`:

```gradle
buildConfigField "String", "API_BASE_URL", "\"https://backend-production-5aa0.up.railway.app/api/\""
```

## Features

### Authentication
- **Email Login** — Passwordless OTP (6-digit code sent to email)
- **Wallet Login** — Connect via Core app / WalletConnect
- **Connect Email** — Wallet-only users can link email for bonus rewards (29 USDT + 10 MOMAI + gas)

### AI Booking
- **MOM ME!** — Describe what you need, search providers by zip code, AI calls/texts to book
- **Manual AI Booking** — Enter provider phone number directly
- **Real-time Status** — Track booking progress: pending → calling → in-progress → success/failed
- **Transcripts** — View full AI conversation transcripts and outcomes

### Appointments
- Full CRUD with recurring support
- Calendar integration
- Reminders and invitees
- Filter by status

### Wallet & Web3
- **Balances** — View AVAX, USDT, MOMAI token balances
- **Send Funds** — Transfer AVAX, USDT, MOMAI, or Season Pass NFT (OTP-protected)
- **Export Private Key** — OTP-protected key export for backend-managed wallets
- **NFT Season Pass** — View active pass status, tier, days remaining

### Subscription
- Free / Pro / Pro+ plan tiers
- Pay with AVAX or USDT
- On-chain NFT Season Pass minting
- Real-time Chainlink oracle pricing

### Providers
- Browse and manage favorites
- Search by keyword, category, location
- Google Places integration

### Settings
- Profile management (name, phone, DOB, address, emergency contact)
- Insurance information
- Privacy policy, terms of service

## Architecture

The app follows **MVVM** (Model-View-ViewModel) with clean separation:

```
app/src/main/java/com/momai/
├── di/                         # Hilt dependency injection
│   └── AppModule.kt
├── models/                     # Data models
│   ├── ApiResponse.kt          # Generic API response wrapper
│   ├── Appointment.kt          # Appointment data model
│   ├── BookingRequest.kt       # AI booking request model
│   ├── Provider.kt             # Provider data model
│   ├── Subscription.kt         # Subscription/NFT data
│   └── User.kt                 # User profile + wallet info
├── navigation/
│   └── Screen.kt               # Navigation route definitions
├── services/
│   ├── ApiService.kt           # Retrofit API interface
│   ├── MomAIFirebaseMessagingService.kt  # FCM push handler
│   └── TokenManager.kt         # JWT token storage (encrypted)
├── ui/
│   ├── screens/
│   │   ├── auth/               # Login, Register
│   │   ├── home/               # Home dashboard
│   │   ├── booking/            # AI booking (MomMe, NewBooking, BookingList)
│   │   ├── appointments/       # Appointment list, create
│   │   ├── providers/          # Provider list, search
│   │   ├── settings/           # Profile, wallet, export key, send funds, insurance
│   │   └── subscription/       # Plans, payment
│   └── theme/                  # Material 3 theme (Baby Blue)
│       ├── Color.kt
│       ├── Theme.kt
│       └── Type.kt
├── viewmodels/                 # ViewModels for each feature
│   ├── AuthViewModel.kt
│   ├── BookingViewModel.kt
│   ├── MomMeViewModel.kt
│   ├── AppointmentViewModel.kt
│   ├── ProviderViewModel.kt
│   ├── SubscriptionViewModel.kt
│   └── PaymentViewModel.kt
├── wallet/                     # Web3 integration
│   ├── AppKitConfig.kt         # WalletConnect / Reown config
│   └── ContractHelper.kt       # On-chain reads (balances, NFT)
├── utils/                      # Utility functions
├── MainActivity.kt             # Main activity + navigation host
└── MomAIApplication.kt         # Application class (Hilt, WalletConnect init)
```

## Screens

| Screen | Route | Description |
|--------|-------|-------------|
| LoginScreen | `/login` | Email OTP + wallet connect |
| RegisterScreen | `/register` | Profile completion |
| HomeScreen | `/home` | Dashboard, quick actions, subscription status |
| MomMeScreen | `/mom-me` | AI-powered provider search & book |
| NewBookingScreen | `/new-booking` | Manual AI booking |
| BookingListScreen | `/bookings` | Booking request list |
| AppointmentListScreen | `/appointments` | Appointment list |
| NewAppointmentScreen | `/new-appointment` | Create appointment |
| ProviderListScreen | `/providers` | Provider directory |
| ProviderSearchScreen | `/provider-search` | Google Places search |
| SettingsScreen | `/settings` | Settings hub |
| ProfileScreen | `/profile` | Edit profile |
| WalletSection | `/settings` | Wallet balances, address |
| SendFundsScreen | `/send-funds` | Transfer AVAX/USDT/MOMAI/NFT |
| ExportWalletScreen | `/export-wallet` | OTP-protected key export |
| SubscriptionScreen | `/subscription` | Plan selection |
| PaymentScreen | `/payment` | AVAX/USDT payment for NFT mint |
| InsuranceInfoScreen | `/insurance` | Insurance details |
| ConnectEmailScreen | `/connect-email` | Link email to wallet account |

## Blockchain Config

| Config | Value |
|--------|-------|
| **Network** | Avalanche Fuji Testnet (Chain ID: 43113) |
| **RPC** | `https://api.avax-test.network/ext/bc/C/rpc` |
| **Explorer** | [testnet.snowtrace.io](https://testnet.snowtrace.io) |

### Contract Addresses

| Contract | Address |
|----------|---------|
| MomAISeasonPass (ERC-721) | `0x88a5036f9DCd85bcAC8564CB2Ef4781F8Bb14595` |
| MomAIToken (ERC-20) | `0x9b1341ce9a841318C9e111aFB73F94ef62Efd783` |
| MockUSDT (ERC-20) | `0xb64808c1Aaf5374794aE91C7C6331f48367fec32` |

## Build

```bash
# Debug build
./gradlew assembleDebug

# Release build (requires signing config)
./gradlew assembleRelease
```

The debug APK is output to `app/build/outputs/apk/debug/app-debug.apk`.

## Download

To try the app without building from source, download the latest APK from our [releases repo](https://github.com/Bitsyouneed-host/momai-android-apk).

## Security

- JWT tokens stored in EncryptedSharedPreferences
- No API keys or secrets hardcoded in source
- `google-services.json` is gitignored
- `local.properties` is gitignored
- Keystore files are gitignored

## Related Repositories

- [momai-web](https://github.com/Bitsyouneed-host/momai-web) — React web app
- [momai-backend](https://github.com/Bitsyouneed-host/momai-backend) — Node.js/Express API
- [momai-contracts](https://github.com/Bitsyouneed-host/momai-contracts) — Solidity smart contracts
- [momai-ios](https://github.com/Bitsyouneed-host/momai-ios) — iOS app (Swift/SwiftUI) *(coming soon)*
- [momai-android-apk](https://github.com/Bitsyouneed-host/momai-android-apk) — Download the latest APK

## License

Proprietary. All rights reserved.
