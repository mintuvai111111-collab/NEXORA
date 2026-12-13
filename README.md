# NEXORA RADAR AI PRO (Version 1.0)
### Advanced Market Intelligence — Native Android Studio Project (Kotlin + Jetpack Compose)

> **Educational Disclaimer:** NEXORA RADAR AI PRO is strictly an educational Forex technical analysis and market intelligence tool. It never promises 100% prediction accuracy, never guarantees financial profits, and never executes real-money trades or connects to private brokerage accounts.

---

## Architecture Overview
- **Language & UI:** Kotlin 2.0, Jetpack Compose, Material 3, Edge-to-Edge Canvas Rendering
- **Architecture:** Clean MVVM + Repository Pattern + Multi-Layer Analytical Engine (Layers 1–9)
- **Concurrency:** Kotlin Coroutines + `StateFlow` / `Flow` (`flatMapLatest` job cancellation, incremental state cache, off-main-thread `Dispatchers.Default` math)
- **Storage:** Room Database (Watchlist, OHLCV Cache, Analysis History) + Jetpack DataStore (Preferences & Language EN/BN)
- **Security:** Android Keystore AES-256-GCM encryption for user-configured API keys, HTTPS-only OkHttp client with TLS 1.2/1.3 enforcement, `cleartextTrafficPermitted="false"`, zero secrets in source code or logs
- **Overlay Service:** `FloatingRadarOverlayService` (`FOREGROUND_SERVICE_SPECIAL_USE` + `SYSTEM_ALERT_WINDOW`) with draggable 180dp×230dp glassmorphism card, minimize/expand, lock, hide/show, and close/restore

---

## 1. Setup Instructions
1. Install **Android Studio Ladybug (2024.2.1)** or newer with **JDK 17** and **Android SDK Platform 35**.
2. Open the `android-project/` directory in Android Studio (**File -> Open -> select `android-project`**).
3. Allow Gradle Sync to download dependencies (`AGP 8.7.3`, `Kotlin 2.0.21`, `Compose BOM 2024.10.01`, `Room 2.6.1`, `OkHttp 4.12.0`).
4. Optional: Configure a public/legitimate FX market data provider key inside **Data Provider Settings** on the device (stored encrypted in Android Keystore—never hardcode API keys in source files).

---

## 2. Build & Unit Test Instructions
Run all unit tests (indicators, timeframe resampling, multi-layer engine, session clock) from terminal inside `android-project/`:
```bash
./gradlew testDebugUnitTest
```
Build the debug APK:
```bash
./gradlew assembleDebug
```
Output location:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 3. Release APK Generation Instructions
1. Generate a signing keystore in Android Studio (**Build -> Generate Signed Bundle / APK**) or via `keytool`:
```bash
keytool -genkey -v -keystore nexora-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias nexora_key
```
2. Configure signing properties locally in `local.properties` or CI environment variables (never commit keystore passwords to Git).
3. Build release APK with R8 minification & resource shrinking:
```bash
./gradlew assembleRelease
```
Output location:
`app/build/outputs/apk/release/app-release.apk`

---

## 4. Android Permissions & Play-Compliant Foreground Service
- `INTERNET` & `ACCESS_NETWORK_STATE`: Validated HTTPS market data fetches only.
- `SYSTEM_ALERT_WINDOW`: Requested explicitly by user toggle in **Floating AI Assistant Settings** (`Settings.ACTION_MANAGE_OVERLAY_PERMISSION`).
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE`: Keeps the floating assistant responsive above other apps with a transparent persistent notification.
- `POST_NOTIFICATIONS`: Runtime permission on Android 13+ (API 33+) controlled in **Notification Settings**.
