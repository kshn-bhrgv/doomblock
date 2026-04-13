Act as an Expert Android Developer. I need you to write the Kotlin code for a custom, locally-run Digital Wellbeing and App Blocker application. This app is for personal use, will be sideloaded, and does not require root access.

Please provide the implementation in logical steps, starting with the Database Schema, then the Services, and finally the UI.

### 1. Core Objectives & Functional Requirements
* **Play Store Intercept:** Display a custom warning overlay whenever I try to install "Instagram" from the Google Play Store.
* **Usage Interruption:** While using the Instagram app, trigger an aggressive, full-screen overlay message every 10 minutes to break the doomscrolling habit.
* **Comprehensive Time Tracking:** Track the usage time of all applications on the device, providing daily and weekly statistical charts.
* **"Ghost App" Retention:** The app must retain and display the original, human-readable names of apps even after they have been uninstalled.
* **Instagram Lifecycle Tracking:** Maintain a precise log/count of every time Instagram is installed and uninstalled, alongside its historical time usage.

### 2. Technical Stack & Architecture
* **Language & UI:** Kotlin and Jetpack Compose.
* **Database:** Room Database.
* **Async/Threading:** Kotlin Coroutines and Flow.
* **Permissions:** Assume the user will manually grant `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW` (Display over other apps), and Accessibility permissions.

### 3. Specific Implementation Details to Follow

**A. The Event-Driven App Directory (Solving the Ghost App Problem)**
* **Bootstrap:** On the very first app launch, use `PackageManager` to scan all currently installed apps and store their `packageName` and `appName` in a Room `AppDirectory` table. Mark a `SharedPreferences` boolean so this bulk scan only happens once.
* **Real-time Updates:** Implement a `BroadcastReceiver` listening for `android.intent.action.PACKAGE_ADDED` and `android.intent.action.PACKAGE_FULLY_REMOVED` (with `data scheme="package"` in the manifest).
* On `PACKAGE_ADDED`, fetch the human-readable name via `PackageManager` and insert/update it in the `AppDirectory`.
* On `PACKAGE_FULLY_REMOVED`, do *not* delete the record from the `AppDirectory`. Simply log the uninstall event.

**B. Tracking Usage & The Interceptor**
* **Usage Stats:** Use `UsageStatsManager` to aggregate daily/weekly usage times.
* **Play Store Intercept:** Implement an `AccessibilityService`. Listen to `TYPE_WINDOW_CONTENT_CHANGED`. If the foreground app is `com.android.vending` (Play Store), scan the UI nodes. If text matches "Instagram" and an "Install" button node is present, trigger a custom `WindowManager` overlay.
* **10-Minute Interrupt:** Use the same `AccessibilityService` to track when `com.instagram.android` is the active window. Start a timer in a foreground service. At 10 minutes, inflate a custom layout using `WindowManager` with `SYSTEM_ALERT_WINDOW`.

**C. UI & Data Visualization**
* Create a Jetpack Compose dashboard.
* Query the Room database to show a list of applications in descending order of time used. Ensure you join the usage data with the `AppDirectory` table so human-readable names are always shown, even for deleted apps.
* Include placeholders or implementation for charting this daily/weekly data (e.g., using the Vico charting library or standard Compose canvas).

### Output Request
Please start by providing the following:
1.  The `AndroidManifest.xml` setup (Permissions, Service declarations, and the BroadcastReceiver intent-filters).
2.  The Room Database entities (`AppDirectory`, `UsageLog`, `InstallHistory`) and the DAO interface.
3.  The `BroadcastReceiver` implementation for catching installs/uninstalls.

Once provided, I will prompt you for the `AccessibilityService` and Jetpack Compose UI.