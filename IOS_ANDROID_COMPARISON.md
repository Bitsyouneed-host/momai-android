# iOS vs Android Implementation Comparison

This document outlines the key differences and parallels between the iOS (Swift) and Android (Kotlin) implementations of MOM AI.

## 📱 Platform Overview

| Aspect | iOS | Android |
|--------|-----|---------|
| **Language** | Swift 5+ | Kotlin 1.9+ |
| **UI Framework** | SwiftUI | Jetpack Compose |
| **Architecture** | MVVM | MVVM |
| **Dependency Injection** | Manual / Property Wrappers | Hilt |
| **Networking** | URLSession | Retrofit + OkHttp |
| **Local Storage** | Keychain | EncryptedSharedPreferences |
| **Push Notifications** | APNs | Firebase Cloud Messaging (FCM) |
| **Payments** | StoreKit | Google Play Billing |
| **Min Version** | iOS 15.0 | Android 8.0 (API 26) |

---

## 🏗️ Architecture Mapping

### File Structure Comparison

#### iOS
```
ios/MOM_AI/MOM_AI/
├── App/
│   ├── MOM_AIApp.swift          # App entry point
│   └── ContentView.swift        # Root view
├── Models/
├── Services/
├── ViewModels/
└── Views/
```

#### Android
```
android/app/src/main/java/com/momai/
├── MomAIApplication.kt          # App entry point
├── MainActivity.kt              # Main activity
├── di/                          # Hilt modules
├── models/
├── services/
├── viewmodels/
└── ui/
    ├── theme/
    └── screens/
```

---

## 🎨 UI Framework Comparison

### SwiftUI vs Jetpack Compose

Both are modern declarative UI frameworks with similar concepts:

| SwiftUI | Jetpack Compose | Purpose |
|---------|-----------------|---------|
| `@State` | `remember { mutableStateOf() }` | Local state |
| `@Binding` | `MutableState<T>` | Two-way binding |
| `@ObservedObject` | `collectAsState()` | Observable state |
| `@EnvironmentObject` | `hiltViewModel()` | Dependency injection |
| `@Published` | `StateFlow` / `MutableStateFlow` | Reactive streams |
| `VStack` | `Column` | Vertical layout |
| `HStack` | `Row` | Horizontal layout |
| `ZStack` | `Box` | Layered layout |
| `List` | `LazyColumn` | Scrollable list |
| `NavigationView` | `NavHost` | Navigation |
| `TabView` | `Scaffold` + `NavigationBar` | Tab navigation |

### Example: Login Screen

**iOS (SwiftUI):**
```swift
struct LoginScreen: View {
    @StateObject private var viewModel = AuthViewModel()
    @State private var email = ""
    @State private var password = ""
    
    var body: some View {
        VStack {
            TextField("Email", text: $email)
            SecureField("Password", text: $password)
            Button("Login") {
                viewModel.login(email: email, password: password)
            }
        }
    }
}
```

**Android (Jetpack Compose):**
```kotlin
@Composable
fun LoginScreen(viewModel: AuthViewModel = hiltViewModel()) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    
    Column {
        TextField(value = email, onValueChange = { email = it }, label = { Text("Email") })
        TextField(value = password, onValueChange = { password = it }, label = { Text("Password") })
        Button(onClick = { viewModel.login(email, password) }) {
            Text("Login")
        }
    }
}
```

---

## 🔐 Authentication & Storage

### Token Storage

**iOS:**
```swift
// KeychainService.swift
class KeychainService {
    func saveToken(_ token: String, forKey key: String) {
        let data = token.data(using: .utf8)!
        let query: [String: Any] = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrAccount as String: key,
            kSecValueData as String: data
        ]
        SecItemAdd(query as CFDictionary, nil)
    }
}
```

**Android:**
```kotlin
// TokenManager.kt
class TokenManager @Inject constructor(context: Context) {
    private val sharedPreferences = EncryptedSharedPreferences.create(
        context,
        "mom_ai_secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
    
    fun saveToken(token: String) {
        sharedPreferences.edit().putString("token", token).apply()
    }
}
```

---

## 🌐 Networking

### API Calls

**iOS:**
```swift
// APIService.swift
class APIService {
    func login(email: String, password: String) async throws -> AuthResponse {
        var request = URLRequest(url: URL(string: "\(baseURL)/auth/login")!)
        request.httpMethod = "POST"
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        
        let body = LoginRequest(email: email, password: password)
        request.httpBody = try JSONEncoder().encode(body)
        
        let (data, _) = try await URLSession.shared.data(for: request)
        return try JSONDecoder().decode(ApiResponse<AuthResponse>.self, from: data).data!
    }
}
```

**Android:**
```kotlin
// ApiService.kt
interface ApiService {
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<AuthResponse>
}

// Usage in ViewModel
viewModelScope.launch {
    val response = apiService.login(LoginRequest(email, password))
    if (response.success && response.data != null) {
        // Handle success
    }
}
```

---

## 📲 Push Notifications

### Backend Integration Required

**iOS (APNs):**
```swift
// AppDelegate.swift
func application(_ application: UIApplication,
                didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data) {
    let token = deviceToken.map { String(format: "%02.2hhx", $0) }.joined()
    // Send token to backend
}
```

**Android (FCM):**
```kotlin
// MomAIFirebaseMessagingService.kt
class MomAIFirebaseMessagingService : FirebaseMessagingService() {
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // Send token to backend
    }
    
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        // Handle notification
    }
}
```

### Backend Changes Needed

**Current (iOS only):**
```typescript
// backend/src/services/notification.ts
import apn from 'apn';

export async function sendPushNotification(deviceToken: string, payload: any) {
    const provider = new apn.Provider({ /* APNs config */ });
    const notification = new apn.Notification();
    notification.alert = payload.message;
    await provider.send(notification, deviceToken);
}
```

**Updated (iOS + Android):**
```typescript
// backend/src/services/notification.ts
import apn from 'apn';
import admin from 'firebase-admin';

// Initialize Firebase Admin
admin.initializeApp({
    credential: admin.credential.cert(serviceAccount)
});

export async function sendPushNotification(
    deviceToken: string, 
    payload: any, 
    platform: 'ios' | 'android'
) {
    if (platform === 'ios') {
        // Send via APNs
        const provider = new apn.Provider({ /* config */ });
        const notification = new apn.Notification();
        notification.alert = payload.message;
        await provider.send(notification, deviceToken);
    } else if (platform === 'android') {
        // Send via FCM
        await admin.messaging().send({
            token: deviceToken,
            notification: {
                title: payload.title,
                body: payload.message
            },
            data: payload.data,
            android: {
                priority: 'high'
            }
        });
    }
}
```

---

## 💳 Payments & Subscriptions

### In-App Purchases

**iOS (StoreKit):**
```swift
// SubscriptionService.swift
import StoreKit

class SubscriptionService: ObservableObject {
    func purchase(productId: String) async throws {
        guard let product = try await Product.products(for: [productId]).first else {
            throw SubscriptionError.productNotFound
        }
        
        let result = try await product.purchase()
        
        switch result {
        case .success(let verification):
            let transaction = try checkVerified(verification)
            await transaction.finish()
            // Send receipt to backend
        case .pending, .userCancelled:
            break
        @unknown default:
            break
        }
    }
}
```

**Android (Google Play Billing):**
```kotlin
// SubscriptionService.kt
import com.android.billingclient.api.*

class SubscriptionService(context: Context) {
    private val billingClient = BillingClient.newBuilder(context)
        .setListener { billingResult, purchases ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                purchases?.forEach { purchase ->
                    // Verify and send to backend
                }
            }
        }
        .enablePendingPurchases()
        .build()
    
    fun purchase(productId: String, activity: Activity) {
        val productDetailsParams = QueryProductDetailsParams.newBuilder()
            .setProductList(listOf(
                QueryProductDetailsParams.Product.newBuilder()
                    .setProductId(productId)
                    .setProductType(BillingClient.ProductType.SUBS)
                    .build()
            ))
            .build()
        
        billingClient.queryProductDetailsAsync(productDetailsParams) { result, productDetailsList ->
            // Launch purchase flow
        }
    }
}
```

---

## 📅 Calendar Integration

### Native Calendar Access

**iOS (EventKit):**
```swift
import EventKit

let eventStore = EKEventStore()

func requestCalendarAccess() async -> Bool {
    try? await eventStore.requestAccess(to: .event)
}

func addEvent(title: String, startDate: Date, endDate: Date) {
    let event = EKEvent(eventStore: eventStore)
    event.title = title
    event.startDate = startDate
    event.endDate = endDate
    event.calendar = eventStore.defaultCalendarForNewEvents
    
    try? eventStore.save(event, span: .thisEvent)
}
```

**Android (Calendar Provider):**
```kotlin
import android.provider.CalendarContract

fun addEvent(context: Context, title: String, startTime: Long, endTime: Long) {
    val values = ContentValues().apply {
        put(CalendarContract.Events.DTSTART, startTime)
        put(CalendarContract.Events.DTEND, endTime)
        put(CalendarContract.Events.TITLE, title)
        put(CalendarContract.Events.CALENDAR_ID, 1)
        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
    }
    
    context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
}
```

---

## 🔄 Async Programming

### Concurrency Models

**iOS (Swift Concurrency):**
```swift
func loadData() async throws -> [Appointment] {
    let data = try await apiService.getAppointments()
    return data
}

// Usage in SwiftUI
.task {
    do {
        appointments = try await viewModel.loadData()
    } catch {
        print("Error: \(error)")
    }
}
```

**Android (Kotlin Coroutines):**
```kotlin
fun loadData() {
    viewModelScope.launch {
        try {
            val data = apiService.getAppointments()
            _appointments.value = data
        } catch (e: Exception) {
            println("Error: $e")
        }
    }
}

// Usage in Compose
LaunchedEffect(Unit) {
    viewModel.loadData()
}
```

---

## 🎨 Theme & Styling

### Baby Blue Theme Implementation

**iOS:**
```swift
// Color+Extensions.swift
extension Color {
    static let babyBlue = Color(hex: "89CFF0")
    static let babyBlueDark = Color(hex: "64B4DC")
    static let babyBlueLight = Color(hex: "ADD8E6")
}

// Usage
Text("Hello")
    .foregroundColor(.babyBlue)
    .background(Color.babyBlueLight)
```

**Android:**
```kotlin
// Color.kt
val BabyBlue = Color(0xFF89CFF0)
val BabyBlueDark = Color(0xFF64B4DC)
val BabyBlueLight = Color(0xFFADD8E6)

// Usage
Text(
    text = "Hello",
    color = BabyBlue,
    modifier = Modifier.background(BabyBlueLight)
)
```

---

## 🧪 Testing

### Unit Testing

**iOS:**
```swift
import XCTest
@testable import MOM_AI

class AuthViewModelTests: XCTestCase {
    func testLogin() async throws {
        let viewModel = AuthViewModel()
        await viewModel.login(email: "test@example.com", password: "password")
        XCTAssertTrue(viewModel.isAuthenticated)
    }
}
```

**Android:**
```kotlin
import org.junit.Test
import org.junit.Assert.*

class AuthViewModelTest {
    @Test
    fun `test login success`() = runTest {
        val viewModel = AuthViewModel(mockApiService, mockTokenManager)
        viewModel.login("test@example.com", "password")
        assertTrue(viewModel.isAuthenticated.value)
    }
}
```

---

## 📦 Dependency Management

**iOS (Swift Package Manager / CocoaPods):**
```swift
// Package.swift
dependencies: [
    .package(url: "https://github.com/Alamofire/Alamofire.git", from: "5.8.0")
]
```

**Android (Gradle):**
```gradle
// build.gradle
dependencies {
    implementation 'com.squareup.retrofit2:retrofit:2.9.0'
}
```

---

## 🚀 Build & Deployment

### Building for Production

**iOS:**
```bash
# Archive in Xcode
# Product > Archive

# Or via command line
xcodebuild archive \
    -workspace MOM_AI.xcworkspace \
    -scheme MOM_AI \
    -archivePath build/MOM_AI.xcarchive

# Export IPA
xcodebuild -exportArchive \
    -archivePath build/MOM_AI.xcarchive \
    -exportPath build/ \
    -exportOptionsPlist ExportOptions.plist
```

**Android:**
```bash
# Build release APK
./gradlew assembleRelease

# Build App Bundle (for Play Store)
./gradlew bundleRelease

# Output:
# APK: app/build/outputs/apk/release/app-release.apk
# Bundle: app/build/outputs/bundle/release/app-release.aab
```

---

## 🔧 Configuration Files

### App Configuration

**iOS:**
```
Info.plist                    # App metadata & permissions
MOM_AI.xcodeproj             # Xcode project
Podfile                       # CocoaPods dependencies
```

**Android:**
```
AndroidManifest.xml          # App metadata & permissions
build.gradle (root)          # Project-level config
app/build.gradle             # App-level config
google-services.json         # Firebase config
```

---

## 📊 Key Differences Summary

### Advantages of Native Approach

**iOS Advantages:**
- Direct access to Apple ecosystem (Handoff, Universal Clipboard, etc.)
- StoreKit integration built-in
- Native look and feel on iOS

**Android Advantages:**
- More open ecosystem
- Easier beta testing (no TestFlight requirement)
- More flexible notification handling
- Sideloading support for testing

### Development Considerations

| Consideration | iOS | Android |
|--------------|-----|---------|
| **IDE** | Xcode only | Android Studio, IntelliJ, VS Code |
| **Build Speed** | Slower | Faster (incremental builds) |
| **Device Testing** | Requires Apple Developer ($99/year) | Free (USB debugging) |
| **App Review** | 1-3 days, strict guidelines | Few hours, more lenient |
| **Fragmentation** | Low (recent OS adoption high) | High (many OS versions in use) |
| **Debugging** | Xcode debugger | Android Studio debugger + adb |

---

## 🔄 Shared Backend Endpoints

Both platforms use the same REST API:

```
POST   /api/auth/register
POST   /api/auth/login
GET    /api/users/me
GET    /api/appointments
POST   /api/appointments
GET    /api/providers
POST   /api/booking/request
GET    /api/subscription/status
```

**Key Differences:**
- Device token registration includes `platform` field
- Push notification payloads formatted for each platform
- Receipt verification (Apple vs Google)

---

## 🎯 Feature Parity Checklist

Ensure both platforms have:

- [x] User authentication (login, register, logout)
- [x] JWT token management
- [x] Secure credential storage
- [ ] Complete appointment CRUD
- [ ] AI booking flow
- [ ] Provider management
- [ ] Calendar sync (Google Calendar both, Apple Calendar iOS only)
- [ ] Push notifications
- [ ] In-app purchases
- [ ] Crypto payments (Privy)
- [ ] 2FA support
- [ ] Settings screens
- [ ] Medical info forms

---

## 📱 Platform-Specific Features

### iOS Only
- Apple Watch companion app (future)
- Siri Shortcuts
- Apple Calendar native integration
- Face ID / Touch ID (built-in)

### Android Only
- Android Wear OS companion app (future)
- Google Assistant integration
- More customization options
- Widget support (future)

---

## 🔮 Future Considerations

### Cross-Platform Alternative

If maintaining two native apps becomes too expensive:

**React Native:**
- Single codebase for both platforms
- JavaScript/TypeScript
- ~80% code sharing
- Requires complete rewrite

**Flutter:**
- Single codebase
- Dart language
- ~90% code sharing
- Requires complete rewrite

**Current Decision:**
Keep native apps for best performance and platform-specific features.

---

## 📚 Resources

### iOS Development
- [Swift.org](https://swift.org/)
- [Apple Developer](https://developer.apple.com/)
- [SwiftUI Documentation](https://developer.apple.com/xcode/swiftui/)

### Android Development
- [Kotlin](https://kotlinlang.org/)
- [Android Developers](https://developer.android.com/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)

### Backend
- [Node.js](https://nodejs.org/)
- [Express.js](https://expressjs.com/)
- [MongoDB](https://www.mongodb.com/)

---

**Maintained by: MOM AI Development Team**
**Last Updated: 2026-01-26**