# SeigenLock

**SeigenLock** (*Seigen / 制限* — boundary & restriction) is an offline, privacy-first Android app locker built with Kotlin, Jetpack Compose, and the **Monolith Triad · Material 3 Expressive** design system.

It declares **no `INTERNET` permission** — your PIN hash, biometric recovery key, and protected app list stay strictly on-device.

---

## Features

- **Curated Watchlist (`LOCKED` / `PAUSED`)**
  - Add installed apps from the `+` button (`AddAppsScreen`) with live search and multi-select.
  - Pause locking for individual apps right from `ProtectedAppsScreen` (with a confirmation dialog) without removing them from your list.
  - Long-press any row to enter edit mode and bulk-remove apps.
- **6-Digit PIN & Brute-Force Protection**
  - Shape-morphing numeric keypad (`72dp` circle → `24dp` squircle on press) with haptic feedback and spring-animated PIN dots.
  - Optional **Scramble Keypad** setting that randomizes digit placement on every lock screen.
  - Persistent monotonic lockout policy (`LockoutPolicy`): every 3 consecutive wrong attempts triggers a 5-second cooldown using `SystemClock.elapsedRealtime()`.
- **Creator Fingerprint Recovery**
  - Optional `BiometricPrompt` (`BIOMETRIC_STRONG`) recovery flow backed by an Android Keystore key configured with `setInvalidatedByBiometricEnrollment(true)`, so enrolling a new fingerprint invalidates recovery.
  - Gracefully handles devices without fingerprint hardware or enrolled biometrics.
- **Re-Lock Timing & Self-Protection**
  - Choose when unlocked apps re-lock: **Screen Off** (default), **Immediately**, **After 1 Minute**, or **After 5 Minutes**.
  - SeigenLock protects itself with the same lock gate and re-lock timing so locked apps cannot be modified without unlocking first.
- **Security Hardening**
  - PINs are derived with `PBKDF2WithHmacSHA256` (16-byte random salt, 120,000 iterations), verified in constant time with `MessageDigest.isEqual`, and wrapped with an Android Keystore `AES-256-GCM` key before storing in DataStore.
  - `FLAG_SECURE` on PIN/lock/recovery screens (and on the main app when **Hide in Recent Apps** is enabled).
  - `android:allowBackup="false"` in `AndroidManifest.xml`.
  - Back-button interception on `LockGateActivity` routes to the Android Home launcher instead of exposing the locked app.
- **Monolith Triad Dual Theme**
  - Pure OLED Dark (`#0A0A0A`) and Paper White Light (`#FFFFFF`) palettes accented by Cobalt Blue (`#4B8BF5` / `#1E5BB8`), Mineral Jade (`#38B88E` / `#0F664C`), and Mineral Red (`#E05252` / `#B83232`).
  - Live **Dark / Light / System** appearance switching, bundled `Inter` and `JetBrains Mono` fonts, and reduced-motion fallbacks.

---

## App Flow

| Flow | Screens |
| --- | --- |
| **Onboarding** | `Welcome` → `Create Key (1/3)` → `Confirm Key (2/3)` → `Recovery & Access (3/3)` |
| **Main App** | `Protected Apps` (`LOCKED` / `PAUSED` watchlist) ↔ `Add Apps` (`+` FAB) / `Remove Apps` (long-press) / `Settings` |
| **Unlocking** | `Enter Key` (`LockGateActivity`) → `Unlock Success` or `Incorrect Key` (3 fails → 5s pause) → `Forgot Key?` (Creator Fingerprint → Reset PIN) |

---

## Permissions & Privacy

SeigenLock requests only the permissions required to detect and lock foreground apps:

| Permission | Purpose |
| --- | --- |
| `PACKAGE_USAGE_STATS` | Detects foreground app launches via `UsageStatsManager` so locked apps trigger the PIN gate. |
| `SYSTEM_ALERT_WINDOW` | Allows displaying `LockGateActivity` over a locked app when it opens from the launcher or recents. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Keeps `AppLockMonitorService` running while at least one app is locked (pauses polling when the screen turns off). |
| `POST_NOTIFICATIONS` | Displays the low-importance foreground service notification on Android 13+. |
| `RECEIVE_BOOT_COMPLETED` | Restarts `AppLockMonitorService` after device reboot when protected apps are configured. |

To list launchable apps, the manifest uses a `<queries>` intent filter (`ACTION_MAIN` / `CATEGORY_LAUNCHER`) instead of `QUERY_ALL_PACKAGES`. No `INTERNET` permission is declared.

---

## Project Structure

```text
SeigenLock/
├── SeigenLock.figcraft                  # BrandDesign & UI/UX design source (Monolith Triad v3.0)
├── app/
│   ├── src/main/java/com/example/seigenlock/
│   │   ├── SeigenLockApplication.kt     # Manual DI container & notification channel setup
│   │   ├── MainActivity.kt              # Single-activity Compose host, NavHost & self-lock gate
│   │   ├── LockGateActivity.kt          # Dedicated FLAG_SECURE lock screen activity
│   │   ├── data/                        # Models, DataStore repository, app catalog, session unlock store, permissions
│   │   ├── security/                    # PBKDF2/Keystore PIN crypto, lockout policy, biometric recovery
│   │   ├── service/                     # AppLockMonitorService, ScreenStateReceiver, BootCompletedReceiver
│   │   └── ui/
│   │       ├── theme/                   # Monolith Triad colors, typography, motion tokens
│   │       ├── components/              # Logo mark, PIN entry layout, shape-morph keypad, M3 primitives
│   │       └── screens/
│   │           ├── onboarding/          # Welcome, Create/Confirm Key, Recovery & Access
│   │           ├── apps/                # ProtectedAppsScreen (watchlist + edit mode), AddAppsScreen
│   │           ├── settings/            # Settings & Change Key flows
│   │           └── lockgate/            # Enter Key, Unlock Success, 5s Pause, Forgot Key
│   ├── src/main/res/                    # Themes, strings, bundled Inter & JetBrains Mono fonts, icons
│   └── src/test/                        # Unit tests for crypto, lockout, session timing & ViewModels
└── gradle/libs.versions.toml            # Version catalog
```

---

## Tech Stack

- **Language & Build:** Kotlin `2.2.10`, AGP `9.5.3`, Gradle `9.6.0`
- **SDK:** `minSdk 24` · `compileSdk 37` · `targetSdk 37` · Java 11
- **UI:** Jetpack Compose Material 3 (`compose-bom 2026.02.01`), Navigation Compose `2.8.9`
- **Persistence & Security:** DataStore Preferences `1.1.4`, AndroidX Biometric `1.1.0`, Android Keystore
- **Async & Testing:** Kotlin Coroutines / Flow, JUnit `4.13.2`, `kotlinx-coroutines-test 1.10.1`

---

## Getting Started

### Prerequisites

- Android Studio (with SDK Platform 37)
- JDK 11+
- An Android device or emulator running API 24+

### Build & Verify

```bash
git clone https://github.com/MHilmiAdz/SeigenLock.git
cd SeigenLock

# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Run lint checks
./gradlew lintDebug
```

### First-Run Setup on Device

1. Launch **SeigenLock**, tap **Get Started**, and create + confirm your 6-digit PIN.
2. On **Recovery & Access (3 / 3)**:
   - Optionally link **Creator Fingerprint** for PIN recovery.
   - Grant **Usage Access** (detects locked app launches).
   - Grant **Display Over Apps** (presents the lock gate over locked apps).
3. Tap **Continue**, then tap **`+`** to add apps to your protected watchlist.
