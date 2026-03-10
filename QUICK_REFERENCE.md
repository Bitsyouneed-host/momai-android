# MOM AI Android - Quick Reference Card

## 🚀 Quick Start Commands

```bash
# Open project
cd MOMMYPROJECT/android

# Clean build
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Install on device
./gradlew installDebug
```

---

## 📝 Common Tasks

### Add New Screen

1. Create Composable in `ui/screens/`
2. Add route to `navigation/Screen.kt`
3. Add to NavHost in `MainActivity.kt`

### Add API Endpoint

1. Add function to `ApiService.kt`
2. Call from ViewModel
3. Handle response in UI

### Add New Model

1. Create data class in `models/`
2. Add `@SerializedName` for JSON fields
3. Add to `ApiResponse<T>` if needed

---

## 🔧 Configuration

### API Base URL
**File:** `app/build.gradle`
```gradle
buildTypes {
    debug {
        buildConfigField "String", "API_BASE_URL", "\"http://10.0.2.2:3000/api\""
    }
}
```

### Colors
**File:** `ui/theme/Color.kt`
```kotlin
val BabyBlue = Color(0xFF89CFF0)
```

### Strings
**File:** `res/values/strings.xml`
```xml
<string name="my_string">My Text</string>
```

---

## 🎨 UI Patterns

### Screen Template
```kotlin
@Composable
fun MyScreen(
    navController: NavController,
    viewModel: MyViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    
    Scaffold(
        topBar = { TopAppBar(title = { Text("Title") }) }
    ) { paddingValues ->
        Column(modifier = Modifier.padding(paddingValues)) {
            // Content
        }
    }
}
```

### Button
```kotlin
Button(
    onClick = { /* action */ },
    colors = ButtonDefaults.buttonColors(containerColor = BabyBlue)
) {
    Text("Click Me")
}
```

### TextField
```kotlin
var text by remember { mutableStateOf("") }
OutlinedTextField(
    value = text,
    onValueChange = { text = it },
    label = { Text("Label") }
)
```

### Card
```kotlin
Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = BabyBlue.copy(alpha = 0.1f))
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text("Card Content")
    }
}
```

---

## 🔄 ViewModel Pattern

```kotlin
@HiltViewModel
class MyViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {
    
    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()
    
    fun loadData() {
        viewModelScope.launch {
            _state.value = State.Loading
            try {
                val data = apiService.getData()
                _state.value = State.Success(data)
            } catch (e: Exception) {
                _state.value = State.Error(e.message ?: "Unknown error")
            }
        }
    }
}

sealed class State {
    object Idle : State()
    object Loading : State()
    data class Success<T>(val data: T) : State()
    data class Error(val message: String) : State()
}
```

---

## 🌐 API Calls

### Add Endpoint
```kotlin
// ApiService.kt
@GET("appointments")
suspend fun getAppointments(): ApiResponse<List<Appointment>>

@POST("appointments")
suspend fun createAppointment(@Body request: CreateAppointmentRequest): ApiResponse<Appointment>
```

### Call from ViewModel
```kotlin
viewModelScope.launch {
    try {
        val response = apiService.getAppointments()
        if (response.success && response.data != null) {
            _appointments.value = response.data
        }
    } catch (e: Exception) {
        _error.value = e.message
    }
}
```

---

## 🔐 Security

### Save Token
```kotlin
tokenManager.saveTokens(accessToken, refreshToken)
```

### Get Token
```kotlin
val token = tokenManager.getAccessToken()
```

### Check Auth
```kotlin
val isAuthenticated = tokenManager.hasToken()
```

---

## 📲 Push Notifications

### Send from Backend
```typescript
await admin.messaging().send({
    token: deviceToken,
    notification: {
        title: "Title",
        body: "Message"
    },
    data: {
        type: "appointment_reminder",
        appointmentId: "123"
    },
    android: {
        priority: 'high',
        notification: {
            color: '#89CFF0'
        }
    }
});
```

### Handle in App
```kotlin
// MomAIFirebaseMessagingService.kt
override fun onMessageReceived(remoteMessage: RemoteMessage) {
    val type = remoteMessage.data["type"]
    // Handle notification
}
```

---

## 🎯 Navigation

### Navigate Forward
```kotlin
navController.navigate(Screen.AppointmentDetail.createRoute(appointmentId))
```

### Navigate Back
```kotlin
navController.popBackStack()
```

### Navigate and Clear Stack
```kotlin
navController.navigate(Screen.Home.route) {
    popUpTo(0) { inclusive = true }
}
```

---

## 🐛 Debugging

### Log Messages
```kotlin
Log.d("TAG", "Debug message")
Log.i("TAG", "Info message")
Log.e("TAG", "Error message")
```

### View Logs
```bash
# In terminal
adb logcat | grep "com.momai"

# Or use Logcat in Android Studio
```

### Print State
```kotlin
LaunchedEffect(state) {
    println("State changed: $state")
}
```

---

## 📦 Gradle Tasks

```bash
# List all tasks
./gradlew tasks

# Dependencies
./gradlew dependencies

# Refresh dependencies
./gradlew --refresh-dependencies

# Build all variants
./gradlew build

# Generate APK
./gradlew assembleDebug
./gradlew assembleRelease

# Generate App Bundle
./gradlew bundleRelease

# Run unit tests
./gradlew testDebugUnitTest

# Run instrumented tests
./gradlew connectedAndroidTest
```

---

## 🔍 ADB Commands

```bash
# List devices
adb devices

# Install APK
adb install app-debug.apk

# Uninstall app
adb uninstall com.momai

# Clear app data
adb shell pm clear com.momai

# View logs
adb logcat

# Take screenshot
adb shell screencap -p /sdcard/screenshot.png
adb pull /sdcard/screenshot.png

# Record screen
adb shell screenrecord /sdcard/demo.mp4

# Start activity
adb shell am start -n com.momai/.MainActivity
```

---

## 🎨 Material 3 Components

### Common Modifiers
```kotlin
Modifier
    .fillMaxSize()
    .fillMaxWidth()
    .height(50.dp)
    .padding(16.dp)
    .background(BabyBlue)
    .clickable { /* action */ }
```

### Layouts
```kotlin
Column { /* Vertical */ }
Row { /* Horizontal */ }
Box { /* Layered */ }
LazyColumn { items(list) { /* item */ } }
```

### Text
```kotlin
Text(
    text = "Hello",
    style = MaterialTheme.typography.headlineMedium,
    color = MaterialTheme.colorScheme.primary
)
```

---

## 🚨 Common Issues

### Gradle Sync Failed
```bash
./gradlew clean
File > Invalidate Caches / Restart
```

### Cannot Connect to Backend
- Emulator: Use `10.0.2.2` not `localhost`
- Physical: Use computer IP or ngrok
- Check firewall settings

### App Crashes
- Check Logcat for stack trace
- Verify API responses
- Check null safety

### Firebase Not Working
- Verify `google-services.json` exists
- Check Firebase project configuration
- Rebuild project

---

## 📚 Resources

### Official Docs
- [Android](https://developer.android.com/)
- [Kotlin](https://kotlinlang.org/)
- [Compose](https://developer.android.com/jetpack/compose)
- [Hilt](https://dagger.dev/hilt/)

### Project Docs
- `README.md` - Full documentation
- `SETUP_GUIDE.md` - Setup instructions
- `IOS_ANDROID_COMPARISON.md` - Platform differences
- `ANDROID_PROJECT_SUMMARY.md` - Project overview

---

## 🎯 File Locations

```
Models:           app/src/main/java/com/momai/models/
ViewModels:       app/src/main/java/com/momai/viewmodels/
Screens:          app/src/main/java/com/momai/ui/screens/
Services:         app/src/main/java/com/momai/services/
Navigation:       app/src/main/java/com/momai/navigation/
Theme:            app/src/main/java/com/momai/ui/theme/
Resources:        app/src/main/res/
Manifest:         app/src/main/AndroidManifest.xml
Build:            app/build.gradle
```

---

## 💡 Pro Tips

1. **Use Live Preview** - Compose previews speed up UI development
2. **Hot Reload** - Changes apply without full rebuild
3. **R8/ProGuard** - Always test release builds
4. **Logcat Filters** - Create custom filters for your package
5. **Emulator Shortcuts** - Learn keyboard shortcuts (Cmd+M, etc.)
6. **Git Branches** - Use feature branches for new screens
7. **Code Review** - Review before merging to main

---

## 🔥 Keyboard Shortcuts

**Android Studio:**
- `Cmd/Ctrl + B` - Go to declaration
- `Cmd/Ctrl + N` - Find class
- `Cmd/Ctrl + Shift + N` - Find file
- `Cmd/Ctrl + Alt + L` - Reformat code
- `Shift + F10` - Run
- `Cmd/Ctrl + F9` - Build
- `Cmd/Ctrl + Shift + F` - Find in files

---

**Last Updated:** 2026-01-26  
**Version:** 1.0.0