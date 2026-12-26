# StepTrack Android starter

A native Android (Kotlin + Jetpack Compose) step counter starter with:
- Phone hardware step-counter sensor
- Foreground tracking service and persistent notification
- Adjustable daily step goal
- Calendar month view
- Current streak calculation scaffold

## Open in Android Studio
1. Extract this ZIP.
2. Open the `StepTrackAndroid` folder in Android Studio.
3. Allow Gradle sync to complete.
4. Connect your Android phone with USB debugging enabled.
5. Run the `app` configuration and grant Activity Recognition permission.

## Important first-version limitations
- Requires a phone with a hardware `TYPE_STEP_COUNTER` sensor.
- The service establishes a daily baseline when it first receives sensor data for a new date. For a production release, midnight rollover handling and durable per-day history need to be hardened and tested against the phone's battery-management behavior.
- The calendar UI is present; historical per-day records and longest-streak persistence are not yet implemented.
- Calories and distance are intentionally omitted until stride length and profile settings are configured.
- This is source code, not a prebuilt APK. Build and test it on the target phone before relying on its counts.
