Act as an Expert Android Developer. I am building a custom Digital Wellbeing and App Blocker application for personal use. The app will be sideloaded, so we do not need to worry about Google Play Store policy restrictions. The minimum SDK is API 30 (Android 11).

We will build this iteratively. For this first step, I need you to scaffold the baseline architecture, dependencies, and core configuration files.

### 1. Gradle Configuration (`app/build.gradle.kts`)
Please update my app-level `build.gradle.kts` to include the necessary dependencies for:
* Jetpack Compose (UI)
* Room Database (Local Data)
* Kotlin Coroutines & Flow (Async operations)
* Ensure the `minSdk` is set to 31.

### 2. The Android Manifest (`AndroidManifest.xml`)
Construct the complete Android Manifest. It must include:
* **Permissions:** `android.permission.PACKAGE_USAGE_STATS`, `android.permission.SYSTEM_ALERT_WINDOW`, `android.permission.QUERY_ALL_PACKAGES`, and `android.permission.RECEIVE_BOOT_COMPLETED`.
* **Service Declarations:** * An `AccessibilityService` (for tracking active windows and Play Store intercepts). Include the necessary `intent-filter` and `meta-data` linking to an XML configuration file.
    * A `ForegroundService` (to run the 10-minute timer and maintain background state).
* **Receiver Declaration:** A `BroadcastReceiver` listening for `PACKAGE_ADDED` and `PACKAGE_FULLY_REMOVED` with the `data scheme="package"` intent filter.

### 3. Core File Scaffolding
Create the following initial Kotlin files with basic boilerplate (do not implement the full business logic yet, just the class definitions, interface stubs, and necessary overrides):
* `MainActivity.kt`: A standard Jetpack Compose entry point. Include a basic `Scaffold` and a placeholder text saying "Digital Wellbeing Daemon Active".
* `AppInstallReceiver.kt`: A class extending `BroadcastReceiver`.
* `WindowTrackerService.kt`: A class extending `AccessibilityService`.
* `accessibility_service_config.xml`: The XML configuration file required for the AccessibilityService, placed in the `res/xml/` folder. Configure it to listen for window state changes.

Please execute these creations and modifications directly in my workspace. Once complete, run a Gradle sync to ensure the dependencies resolve correctly.