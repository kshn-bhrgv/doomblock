# DoomBlock

A personal, sideloaded Android Digital Wellbeing app built with Jetpack Compose. Tracks screen time, enforces per-app daily limits, and monitors Instagram usage patterns.

## Features

### Dashboard
- **ActivityRings** — concentric glowing arcs showing today's top-5 apps as a fraction of their daily goal
- Live per-app usage sorted by time spent

### Stats Screen
- **Daily** — 24-bar hourly chart showing which hours you used your phone; tap any bar for a tooltip; navigate to any past day
- **Weekly** — smooth Catmull-Rom terrain wave over a Mon–Sun calendar week; tap for per-day values; navigate to any past week
- **Monthly** — radial sunburst chart (one spoke per calendar day); tap spokes for daily values; navigate to any past month
- Per-app breakdowns for each period with total, avg/day, peak

### App Detail Screen
- Per-tab `< >` navigation: Daily (hourly, per-app), Weekly (Mon–Sun), Monthly (calendar month)
- Per-app daily goal — set, edit, or remove via a time-picker dialog; circular gauge when a limit is set
- Ghost app support — human-readable names retained after uninstall

### Permissions & Onboarding
- First-launch permission screen explaining why each permission is needed
- Re-shown on subsequent launches if Usage Access (required) is revoked
- Permissions: Usage Stats (required), Display Over Other Apps, Accessibility Service

### Background Services
- **WindowTrackerService** (AccessibilityService) — monitors foreground app changes
- **TimerForegroundService** — manages usage timers
- **AppInstallReceiver** — logs app install/uninstall events to local DB

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2026.02.01) |
| Architecture | MVVM — AndroidViewModel + StateFlow |
| Database | Room 2.7.0 (KSP) |
| Charts | Compose Canvas — custom `HourlyBarChart`, `UsageWave`, `RadialChart`, `ActivityRings` |
| Navigation | Navigation Compose |
| Min SDK | 31 (Android 12) |
| Build | AGP 9.1.0, Gradle 8.x |

## Data Accuracy

All usage queries use `UsageStatsManager.queryAndAggregateUsageStats(startMs, endMs)` clipped to exact midnight-to-now windows — not the system's `INTERVAL_DAILY` buckets, which can bleed across day boundaries.

Hourly data is derived from raw `UsageEvents` (ACTIVITY_RESUMED / ACTIVITY_PAUSED) and distributed into 1-hour buckets.

## Permissions

| Permission | Purpose |
|---|---|
| `PACKAGE_USAGE_STATS` | Read per-app screen time from UsageStatsManager |
| `SYSTEM_ALERT_WINDOW` | Show overlay warnings when a limit is reached |
| `BIND_ACCESSIBILITY_SERVICE` | Monitor foreground app changes in real time |
| `RECEIVE_BOOT_COMPLETED` | Restart monitoring after device reboot |
| `QUERY_ALL_PACKAGES` | Resolve app names for all installed packages |

## Pending

- Home-screen widget (today's total + top app)
- Play Store intercept overlay (block Instagram installs)
- 10-minute Instagram interrupt overlay
- Goal breach local notifications
- Pull-to-refresh, empty-state illustrations

## Setup

1. Clone the repo and open in Android Studio Ladybug or newer
2. Build and sideload onto your device (`./gradlew installDebug`)
3. Grant Usage Access, Display Over Other Apps, and Accessibility Service when prompted on first launch
