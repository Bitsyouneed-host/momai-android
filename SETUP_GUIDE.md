# MOM AI Android App - Setup Guide

Complete step-by-step guide to set up and run the MOM AI Android application.

## 📋 Table of Contents

1. [Prerequisites](#prerequisites)
2. [Initial Setup](#initial-setup)
3. [Firebase Configuration](#firebase-configuration)
4. [Backend Setup](#backend-setup)
5. [Running the App](#running-the-app)
6. [Testing](#testing)
7. [Troubleshooting](#troubleshooting)
8. [Next Steps](#next-steps)

---

## Prerequisites

### Required Software

1. **Android Studio Hedgehog (2023.1.1) or later**
   - Download from: https://developer.android.com/studio
   - Install with default settings

2. **JDK 17 or later**
   - Included with Android Studio
   - Or download from: https://www.oracle.com/java/technologies/downloads/

3. **Android SDK**
   - API Level 26 (Android 8.0) - Minimum
   - API Level 34 (Android 14) - Target
   - Install via Android Studio SDK Manager

4. **Git** (for version control)
   - Download from: https://git-scm.com/

### Optional but Recommended

- Physical Android device for testing (USB debugging enabled)
- Google account for Firebase and Play Console
- ngrok for easy backend testing: https://ngrok.com/

---

## Initial Setup

### Step 1: Open Project in Android Studio

1. Launch Android Studio
2. Click **File > Open**
3. Navigate to `MOMMYPROJECT/android`
4. Click **OK**

Android Studio will automatically:
- Detect it's a Gradle project
- Start syncing dependencies
- Download required SDK components

**Wait for Gradle sync to complete** (may take 5-10 minutes on first run)

### Step 2: Install Android SDK Components

If prompted, install:
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0
- Android Emulator
- Intel x86 Emulator Accelerator (HAXM) or ARM equivalent

To manually check:
1. Click **Tools > SDK Manager**
2. Verify **SDK Platforms** tab has API 34 installed
3. Verify **SDK Tools** tab has latest versions

### Step 3: Create or Configure Emulator

#### Option A: Create New Emulator
1. Click **Tools > Device Manager**
2. Click **Create Device**
3. Select **Phone > Pixel 6** (or similar)
4. Click **Next**
5. Select **Tiramisu (API 33)** or **UpsideDownCake (API 34)**
6. Download if needed, then click **Next**
7. Name it "MOM_AI_Emulator"
8. Click **Finish**

#### Option B: Use Physical Device
1. Enable Developer Options on your Android device:
   - Go to **Settings > About Phone**
   - Tap **Build Number** 7 times
2. Enable **USB Debugging** in Developer Options
3. Connect device via USB
4. Accept USB debugging prompt on device

---

## Firebase Configuration

Firebase is required for push notifications (FCM).

### Step 1: Create Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Click **Add Project** (or use existing project)
3. Enter project name: "MOM AI"
4. Accept terms and click **Continue**
5. Disable Google Analytics (optional)
6. Click **Create Project**

### Step 2: Add Android App to Firebase

1. In Firebase Console, click **Add App** (Android icon)
2. Enter package name: `com.momai`
3. Enter app nickname: "MOM AI Android"
4. Leave SHA-1 blank for now (add later for production)
5. Click **Register App**

### Step 3: Download google-services.json

1. Click **Download google-services.json**
2. Save the file
3. Move it to `android/app/` directory

**File location should be:**
```
android/
  app/
    google-services.json  ← HERE
    build.gradle
    src/
```

### Step 4: Enable Firebase Cloud Messaging

1. In Firebase Console, go to **Project Settings**
2. Click **Cloud Messaging** tab
3. Note your **Server Key** (needed for backend)
4. Firebase Cloud Messaging API should be enabled

### Step 5: Update Backend with FCM Credentials

In your backend `.env` file, add:
```env
FCM_SERVER_KEY=your_firebase_server_key_here
```

---

## Backend Setup

The Android app needs the backend API running.

### Step 1: Start Backend Server

Navigate to backend directory:
```bash
cd MOMMYPROJECT/backend
```

Install dependencies (if not done):
```bash
npm install
```

Start the server:
```bash
npm run dev
```

Server should start on `http://localhost:3000`

### Step 2: Configure API Base URL

The Android app needs to know where the backend is.

#### For Android Emulator

Edit `android/app/build.gradle`:

```gradle
buildTypes {
    debug {
        buildConfigField "String", "API_BASE_URL", "\"http://10.0.2.2:3000/api\""
    }
}
```

The emulator uses `10.0.2.2` to access host machine's `localhost`.

#### For Physical Device (Same Network)

1. Find your computer's IP address:
   
   **macOS/Linux:**
   ```bash
   ifconfig | grep "inet " | grep -v 127.0.0.1
   ```
   
   **Windows:**
   ```bash
   ipconfig
   ```
   Look for IPv4 address (e.g., 192.168.1.XXX)

2. Update API URL:
   ```gradle
   buildConfigField "String", "API_BASE_URL", "\"http://YOUR_IP:3000/api\""
   ```

#### For Physical Device (Using ngrok)

Best option for development across networks:

1. Install ngrok: https://ngrok.com/download

2. In a new terminal (keep backend running):
   ```bash
   ngrok http 3000
   ```

3. Copy the HTTPS forwarding URL (e.g., `https://abc123.ngrok.io`)

4. Update API URL:
   ```gradle
   buildConfigField "String", "API_BASE_URL", "\"https://abc123.ngrok.io/api\""
   ```

### Step 3: Sync Gradle

After changing API URL:
1. Click **File > Sync Project with Gradle Files**
2. Wait for sync to complete

---

## Running the App

### Step 1: Build the Project

1. Click **Build > Make Project** (or press Ctrl+F9 / Cmd+F9)
2. Wait for build to complete
3. Check **Build** tab at bottom for errors

### Step 2: Run on Emulator

1. Click **Run** button (green play icon) or press Shift+F10
2. Select "MOM_AI_Emulator" from device list
3. Click **OK**

App will:
- Install on emulator
- Launch automatically
- Show login screen

### Step 3: Run on Physical Device

1. Ensure device is connected via USB
2. Click **Run** button
3. Select your device from list
4. Click **OK**

If device not showing:
- Check USB debugging is enabled
- Accept connection prompt on device
- Try different USB cable/port

### Step 4: First Launch

On first launch, the app will:
1. Request notification permission (Android 13+)
2. Register for push notifications
3. Show login screen

---

## Testing

### Create Test Account

1. Click **Sign Up** on login screen
2. Enter test credentials:
   - First Name: Test
   - Last Name: User
   - Email: test@example.com
   - Password: Test1234!
3. Click **Sign Up**

### Test Basic Features

1. **Login** - Sign in with test account
2. **Home Screen** - Verify dashboard loads
3. **Navigation** - Tap bottom nav items
4. **Logout** - Sign out from settings

### Test Push Notifications

1. Ensure app is running
2. Use your backend or a tool like Postman to send test notification
3. Notification should appear in system tray

### Check Logs

View logs in Android Studio:
1. Click **Logcat** tab at bottom
2. Select your device/emulator
3. Filter by package: `com.momai`

Look for:
- `[AuthViewModel]` - Auth operations
- `[ApiService]` - API calls
- `[FCM]` - Push notification events

---

## Troubleshooting

### Issue: Gradle Sync Failed

**Solution:**
1. Click **File > Invalidate Caches / Restart**
2. Select **Invalidate and Restart**
3. Wait for re-indexing
4. Try sync again

### Issue: Cannot Resolve Dependencies

**Solution:**
1. Check internet connection
2. Clear Gradle cache:
   ```bash
   cd android
   ./gradlew clean
   ```
3. Sync again

### Issue: Build Errors

**Solution:**
1. Clean project: **Build > Clean Project**
2. Rebuild: **Build > Rebuild Project**
3. Check JDK version: **File > Project Structure > SDK Location**

### Issue: Cannot Connect to Backend

**Symptoms:**
- Login fails with network error
- "Unable to connect" messages

**Solutions:**

1. **Verify backend is running:**
   ```bash
   curl http://localhost:3000/api/health
   # Should return 200 OK
   ```

2. **Check API URL:**
   - Emulator: Must use `10.0.2.2`, not `localhost`
   - Physical device: Must use computer's IP or ngrok URL

3. **Check firewall:**
   - Allow incoming connections on port 3000
   - Temporarily disable firewall to test

4. **Verify same network:**
   - Device and computer on same WiFi
   - Or use ngrok

5. **Check Android logs:**
   - Look for network errors in Logcat
   - Check OkHttp logs for request details

### Issue: google-services.json Error

**Error Message:**
```
File google-services.json is missing
```

**Solution:**
1. Download from Firebase Console
2. Place in `android/app/` directory
3. Sync Gradle
4. Clean and rebuild

### Issue: Push Notifications Not Working

**Solutions:**

1. **Check google-services.json:**
   - File exists in `app/` directory
   - Matches Firebase project

2. **Check notification permission:**
   - Android 13+: Must grant permission
   - Settings > Apps > MOM AI > Notifications

3. **Check FCM token:**
   - Look for token in Logcat: `[FCM] Token:`
   - Token should be registered with backend

4. **Test notification:**
   ```bash
   # Use Firebase Console > Cloud Messaging > Send test message
   # Or use backend API to send notification
   ```

### Issue: App Crashes on Launch

**Solutions:**

1. **Check Logcat for error:**
   - Click **Logcat** tab
   - Look for red error messages
   - Note the stack trace

2. **Common causes:**
   - Missing dependencies
   - Incorrect API URL format
   - Hilt injection issues

3. **Reset app data:**
   - Uninstall app from device/emulator
   - Reinstall

### Issue: White Screen / Compose Not Rendering

**Solution:**
1. Check Compose version compatibility
2. Update dependencies:
   ```bash
   ./gradlew --refresh-dependencies
   ```
3. Ensure theme is applied in MainActivity

---

## Next Steps

### Development Tasks

Now that the app is running, you can:

1. **Implement Remaining Screens**
   - Complete RegisterScreen with full form
   - Create AppointmentListScreen
   - Create BookingScreen
   - Add all other screens

2. **Add ViewModels**
   - AppointmentViewModel
   - BookingViewModel
   - ProviderViewModel
   - SettingsViewModel

3. **Implement Features**
   - Calendar integration
   - Google Calendar OAuth
   - AI booking flow
   - Provider search
   - Subscription management

4. **Testing**
   - Write unit tests for ViewModels
   - Add UI tests with Compose testing
   - Integration tests for API calls

5. **Polish**
   - Add loading states
   - Error handling
   - Empty states
   - Animations and transitions

### Backend Integration Tasks

Ensure backend supports Android:

1. **Add FCM Support**
   - Install `firebase-admin`
   - Create FCM notification service
   - Send to both APNs and FCM

2. **Update Device Token Endpoint**
   - Accept `platform` field ("android" or "ios")
   - Store device tokens with platform type

3. **Test Notifications**
   - Appointment reminders
   - Booking updates
   - Subscription alerts

### Production Preparation

Before releasing:

1. **Configure Release Build**
   - Generate signing key
   - Update build.gradle
   - Test release build

2. **Set Up Google Play Console**
   - Create app listing
   - Add screenshots
   - Configure billing products

3. **Add Crash Reporting**
   - Firebase Crashlytics
   - Or Sentry

4. **Optimize**
   - Enable ProGuard/R8
   - Reduce APK size
   - Test on multiple devices

---

## Useful Commands

### Gradle

```bash
# Clean build
./gradlew clean

# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Check dependencies
./gradlew dependencies

# Refresh dependencies
./gradlew --refresh-dependencies
```

### ADB (Android Debug Bridge)

```bash
# List connected devices
adb devices

# Install APK
adb install app/build/outputs/apk/debug/app-debug.apk

# Uninstall app
adb uninstall com.momai

# View logs
adb logcat | grep "com.momai"

# Clear app data
adb shell pm clear com.momai

# Take screenshot
adb shell screencap -p /sdcard/screenshot.png
adb pull /sdcard/screenshot.png
```

---

## Resources

### Official Documentation

- [Android Developers](https://developer.android.com/)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Kotlin](https://kotlinlang.org/docs/home.html)
- [Firebase for Android](https://firebase.google.com/docs/android/setup)

### Libraries Used

- [Retrofit](https://square.github.io/retrofit/)
- [Hilt](https://developer.android.com/training/dependency-injection/hilt-android)
- [Coil](https://coil-kt.github.io/coil/)
- [Accompanist](https://google.github.io/accompanist/)

### Community

- [Android Developers on Twitter](https://twitter.com/AndroidDev)
- [Kotlin Slack](https://kotlinlang.slack.com/)
- [r/androiddev](https://reddit.com/r/androiddev)

---

## Support

If you encounter issues not covered here:

1. Check existing GitHub issues
2. Review backend logs
3. Check API documentation
4. Contact: support@momai.app

---

**Happy Coding! 🚀**