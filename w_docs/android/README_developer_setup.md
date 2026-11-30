# Wak3r Android App

## Developer Setup

### Development Environment

- **Android Studio:** Otter 2 Feature Drop | 2025.2.2 or newer
- **Gradle JDK** (IDE runtime): Version 21 (Project code compiles with JVM target 21)

> If your local IDE versions differ, that’s acceptable as long as the Android Gradle Plugin and language versions in the project's build files are respected.

#### Installed SDK Components

- Android SDK Platform 36
- Android SDK Build-Tools
- Android SDK Command-line Tools
- (Optional) Android Emulator

### Technology Stack

- **Language:** Java + Kotlin
- **Build System:** Gradle + Android Gradle Plugin (AGP)
- **Min SDK:** 24
- **Target/Compile SDK:** 36

---

## Testing Devices

### Physical Device

- **Model:** FP6 (or any other Android device)
- **Android Version:** Android 14+ recommended
- **Activate Developer Mode:**  
  `Settings → About phone →` Tap `Build number` seven times.
- **Activate Wireless Debugging:**  
  `Settings → System → Developer options → Wireless debugging`. Use "Pair device with QR code" or "Pair device with pairing code" in Android Studio.

### Virtual Device (Emulator)

- **Device:** Medium Phone (or similar)
- **API Level:** 34+
- **System Image:** AOSP or Google APIs (x86_64)

---

## Build APK with Android Studio

1. Open the project in Android Studio.
2. From the menu, navigate to **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
3. The output will be located at:  
   `app/build/outputs/apk/debug/app-debug.apk`
