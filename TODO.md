# DoomBlock — TODO

## Done
- [x] Room DB (AppDirectory, UsageLog, InstallHistory, AppGoals)
- [x] AccessibilityService (WindowTrackerService — stubs wired)
- [x] ForegroundService (TimerForegroundService — stub)
- [x] BroadcastReceiver (AppInstallReceiver — install/uninstall logging)
- [x] AppDirectory bootstrap (one-time PackageManager scan on first launch)
- [x] UsageStatsManager integration — `queryAndAggregateUsageStats` for exact midnight-to-now windows
- [x] Dashboard screen — ActivityRings (top-5 apps, concentric glowing arcs)
- [x] Stats screen — HourlyBarChart (Daily), UsageWave (Weekly), RadialChart (Monthly)
- [x] Stats navigation — `< >` per tab; Daily=calendar day, Weekly=Mon–Sun, Monthly=1st–last
- [x] App Detail screen — Daily/Weekly/Monthly tabs, each with independent `< >` navigation
- [x] Per-app daily goal — Room-persisted, set/edit/remove via time-picker dialog
- [x] Chart tap interaction — tooltip on UsageWave, spoke-select on RadialChart, bar tooltip on HourlyBarChart
- [x] Hourly chart — 24-bar per-app breakdown derived from raw UsageEvents
- [x] Ghost app support — human-readable names retained after uninstall
- [x] Permission onboarding screen — explains each permission; re-shown if Usage Access is revoked
- [x] Dark theme (SpaceBlack / NavyDeep / IndigoPrimary palette)

## Pending

### Core Features
- [ ] **Widget** — home-screen widget showing today's total screen time + top app; tap opens Dashboard
- [ ] Play Store intercept overlay (AccessibilityService node scan for Instagram install button)
- [ ] 10-minute Instagram interrupt overlay (WindowManager full-screen alert)
- [ ] Goal breach notification — local notification when daily limit is reached for any app

### Settings Screen
- [ ] Permission status cards (Usage Access, Overlay, Accessibility) with deep-link buttons
- [ ] Global daily screen-time goal (in addition to per-app goals)
- [ ] Notification channel config

### Polish
- [ ] Pull-to-refresh on Dashboard and Stats screens
- [ ] Empty-state illustrations (no usage data yet)
- [ ] Haptic feedback on goal-picker interactions
