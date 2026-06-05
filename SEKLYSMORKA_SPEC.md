# SeklysMorka — SMS Remote Control Android App

## Overview

Build a native Android app (Kotlin, compile SDK 36, min SDK 26, target SDK 34) that runs as a background service listening for incoming SMS messages. When a message from an authorized contact matches a configured trigger phrase, the app executes the corresponding command and replies via SMS.

The app should feel like a settings panel — minimal UI, maximum configurability.

---

## Architecture

- **SmsReceiver** — BroadcastReceiver for `android.provider.Telephony.SMS_RECEIVED` with highest priority
- **CommandService** — Foreground service that executes commands and sends SMS replies
- **SettingsActivity** — Main UI, launchable from app icon AND as a Settings dashboard entry via `com.android.settings.action.EXTRA_SETTINGS`
- **Room database** — stores authorized contacts and command configurations
- **SharedPreferences** — global on/off toggle, master PIN

---

## Data Model

### AuthorizedContact
```
id: Long (auto)
name: String
phoneNumber: String (E.164 format)
canWipe: Boolean (default false) — extra permission gate for destructive commands
```

### CommandConfig
```
id: Long (auto)
commandType: Enum (see below)
triggerPhrase: String — the exact SMS text that activates this command (case-insensitive match)
enabled: Boolean (default true)
```

---

## Commands to Implement

Each command has a default trigger phrase (user can customize all of them):

| Command | Default Trigger | What it does | SMS Reply |
|---|---|---|---|
| LOCATE | "where is pizza" | Get GPS location (fine + coarse), reply with Google Maps link | "📍 https://maps.google.com/?q=LAT,LNG (accuracy: Xm)" |
| RING | "ring loud" | Play alarm sound at MAX volume for 60s, ignoring silent/DND mode. Use AudioManager + MediaPlayer with STREAM_ALARM | "🔔 Ringing for 60 seconds" |
| RING_STOP | "stop ringing" | Stop the alarm | "🔕 Stopped" |
| STATUS | "phone status" | Reply with: battery %, charging state, WiFi on/off + SSID, mobile data on/off, GPS on/off, signal strength, ringer mode, uptime | formatted status string |
| WIFI_ON | "wifi on" | Enable WiFi | "📶 WiFi enabled" |
| WIFI_OFF | "wifi off" | Disable WiFi directly via privileged API | "📶 WiFi disabled" |
| MOBILE_DATA_ON | "data on" | Enable mobile data via TelephonyManager.setDataEnabled(true) | "📱 Mobile data enabled" |
| MOBILE_DATA_OFF | "data off" | Disable mobile data via TelephonyManager.setDataEnabled(false) | "📱 Mobile data disabled" |
| GPS_ON | "gps on" | Enable location services | "📍 GPS enabled" |
| GPS_OFF | "gps off" | Disable location services | "📍 GPS disabled" |
| REBOOT | "reboot phone" | Reboot device (requires master PIN in message like wipe) | "♻️ Rebooting..." |
| SILENT_ON | "go silent" | Set ringer to silent | "🔇 Silent mode on" |
| SILENT_OFF | "go loud" | Set ringer to normal | "🔊 Normal mode" |
| LOCK | "lock now" | Lock device immediately (requires Device Admin) | "🔒 Locked" |
| CAMERA_SNAP | "take photo" | Take photo with front camera silently, save to storage, reply with file path (MMS sending is complex — just save and reply with confirmation) | "📸 Photo saved: /path" |
| WIPE | "wipe everything DELETE" | Factory reset. ONLY if the sending contact has `canWipe=true`. Requires a confirmation: the trigger must include the master PIN (e.g., "wipe everything DELETE 1234") | "💀 Wiping device..." or "❌ Unauthorized" |

---

## SMS Processing Flow

1. SmsReceiver gets SMS
2. Normalize sender number to E.164
3. Check if sender is in AuthorizedContact table — if not, ignore completely
4. Compare message body (trimmed, case-insensitive) against all enabled CommandConfig trigger phrases
5. If match found, start CommandService with command type + sender number
6. CommandService executes, sends reply SMS via SmsManager
7. Log the event (simple Room table: timestamp, sender, command, success/fail)

---

## UI Screens

### Main Settings Screen
- Global toggle: service on/off (big switch at top)
- Master PIN field (used for wipe confirmation)
- "Authorized Contacts" section → list + add/remove
- "Commands" section → list of all commands, each showing trigger phrase, enabled toggle
- "Command Log" → scrollable recent log
- "Test Mode" toggle — when on, commands are parsed but NOT executed, just logged (for safe testing)

### Add Contact Dialog
- Contact picker OR manual phone number entry
- Name field
- "Allow wipe" checkbox (off by default, with warning text)

### Edit Command Screen
- Command name (read-only)
- Trigger phrase (editable text field)
- Enabled toggle
- Description of what it does

### Design
- Theme is `Theme.Material3.DayNight.NoActionBar`. Use `SwitchMaterial` for switch rows, matching the current layouts.
- Dark theme support
- Keep it clean and utilitarian — this is a power-user tool

---

## Permissions Required

```xml
<uses-permission android:name="android.permission.RECEIVE_SMS" />
<uses-permission android:name="android.permission.READ_SMS" />
<uses-permission android:name="android.permission.SEND_SMS" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.WAKE_LOCK" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_CAMERA" />
<uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
<uses-permission android:name="android.permission.CHANGE_WIFI_STATE" />
<uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />
<uses-permission android:name="android.permission.READ_PHONE_STATE" />
<uses-permission android:name="android.permission.READ_CONTACTS" />
<uses-permission android:name="android.permission.USE_FULL_SCREEN_INTENT" />
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
```

Also register as Device Admin for lock/wipe:
```xml
<receiver android:name=".receivers.AdminReceiver"
    android:permission="android.permission.BIND_DEVICE_ADMIN">
    <meta-data android:name="android.app.device_admin"
        android:resource="@xml/device_admin_policies" />
    <intent-filter>
        <action android:name="android.app.action.DEVICE_ADMIN_ENABLED" />
    </intent-filter>
</receiver>
```

device_admin_policies.xml:
```xml
<device-admin>
    <uses-policies>
        <force-lock />
        <wipe-data />
    </uses-policies>
</device-admin>
```

---

## Boot Persistence

Register a BOOT_COMPLETED receiver that restarts the foreground service if the global toggle is on.

---

---

## System App Deployment

This app will be installed as a **system privileged app** (`/system/priv-app/`). This means:

- **All permissions are granted automatically** — no runtime permission prompts needed
- **No restrictions on WiFi/mobile data toggling** — use `WifiManager.setWifiEnabled()` directly, use `TelephonyManager.setDataEnabled()` directly
- **Full Device Admin capabilities** when registered as a device admin
- **Cannot be uninstalled** by non-root users
- **App binary survives factory reset** if placed in the system partition; app data and configuration are still reset
- **WRITE_SECURE_SETTINGS, MODIFY_PHONE_STATE, CONNECTIVITY_INTERNAL** are all available

### Additional privileged permissions to declare:

```xml
<uses-permission android:name="android.permission.WRITE_SECURE_SETTINGS" />
<uses-permission android:name="android.permission.WRITE_SETTINGS" />
<uses-permission android:name="android.permission.MODIFY_PHONE_STATE" />
<uses-permission android:name="android.permission.CONNECTIVITY_INTERNAL" />
<uses-permission android:name="android.permission.CHANGE_NETWORK_STATE" />
<uses-permission android:name="android.permission.INTERACT_ACROSS_USERS" />
<uses-permission android:name="android.permission.MANAGE_DEVICE_ADMINS" />
<uses-permission android:name="android.permission.MASTER_CLEAR" />
<uses-permission android:name="android.permission.REBOOT" />
```

### Privapp permissions whitelist

Generate a file `privapp-permissions-seklysmorka.xml` to be placed at `/system/etc/permissions/`:

```xml
<?xml version="1.0" encoding="utf-8"?>
<permissions>
    <privapp-permissions package="com.seklysmorka.remote">
        <permission name="android.permission.WRITE_SECURE_SETTINGS" />
        <permission name="android.permission.WRITE_SETTINGS" />
        <permission name="android.permission.MODIFY_PHONE_STATE" />
        <permission name="android.permission.CONNECTIVITY_INTERNAL" />
        <permission name="android.permission.CHANGE_NETWORK_STATE" />
        <permission name="android.permission.INTERACT_ACROSS_USERS" />
        <permission name="android.permission.MANAGE_DEVICE_ADMINS" />
        <permission name="android.permission.MASTER_CLEAR" />
        <permission name="android.permission.REBOOT" />
        <permission name="android.permission.READ_PRIVILEGED_PHONE_STATE" />
    </privapp-permissions>
</permissions>
```

### Installation script

Include an `install.sh` script that takes a LineageOS/AOSP source root, copies the debug APK to `packages/apps/SeklysMorka/SeklysMorka.apk`, writes the matching `Android.bp`, and copies `privapp-permissions-seklysmorka.xml` into that app directory.

---

## Important Implementation Notes (System App)

- **No permission workarounds needed.** Do NOT use reflection hacks, Settings panels, or user-interaction fallbacks. Call the APIs directly since we have privileged access.
- **WiFi**: `WifiManager.setWifiEnabled(true/false)` — works directly as system app.
- **Mobile data**: `TelephonyManager.setDataEnabled(true/false)` — works directly with MODIFY_PHONE_STATE.
- **Wipe**: Use `DevicePolicyManager.wipeData()` or send `Intent("android.intent.action.FACTORY_RESET")` — both available as system app.
- **Lock**: `DevicePolicyManager.lockNow()` — requires the app's device admin receiver to be active/registered.
- **Reboot**: `PowerManager.reboot(null)` — available with system privilege.
- **GPS toggle**: `Settings.Secure.putInt(contentResolver, Settings.Secure.LOCATION_MODE, MODE)` — works with WRITE_SECURE_SETTINGS.
- **SMS sending**: Use `SmsManager.getDefault().sendTextMessage()`. For long replies (status), use `sendMultipartTextMessage()`.
- **Location**: Use FusedLocationProviderClient, request a single high-accuracy fix with 15-second timeout. Fall back to last known location on failure.
- **Ring**: `AudioManager` to force max STREAM_ALARM volume, then play ringtone via MediaPlayer on STREAM_ALARM. Bypasses DND/silent. Store MediaPlayer reference in service to allow stop.
- **Foreground service types**: CommandService declares `foregroundServiceType="location|camera|specialUse"`. It starts with `FOREGROUND_SERVICE_TYPE_SPECIAL_USE` (no runtime permissions required), then upgrades to `FOREGROUND_SERVICE_TYPE_LOCATION` before LOCATE and `FOREGROUND_SERVICE_TYPE_CAMERA` before CAMERA_SNAP. This avoids a SecurityException on Android 14+ where starting a FGS with location/camera type requires the corresponding runtime permission to already be granted.
- **Camera**: Camera2 API. Open front camera, capture single JPEG, save to app-private storage. Dedicate a `CameraCommand` class for this.
- **Wipe flow**: Parse PIN from message (last token after trigger phrase). Compare against stored master PIN. Only proceed if contact has `canWipe=true` AND PIN matches.
- **Reboot flow**: Same PIN check as wipe.
- **Test mode**: All command logic runs but actual system changes are skipped. SMS reply is sent with "[TEST] " prefix.

---

## Project Setup

- Kotlin
- Gradle with Kotlin DSL (build.gradle.kts)
- Room for database
- Coroutines for async work
- ViewBinding for UI
- Material 3 components
- Min SDK 26, Target SDK 34
- Package name: `com.seklysmorka.remote`
- `android:sharedUserId="android.uid.system"` in manifest (optional — only if signing with platform key, otherwise skip)

---

## Build Output

The project should be buildable with `./gradlew assembleDebug` and produce an APK. Include the `install.sh` script and `privapp-permissions-seklysmorka.xml` in the project root for source-tree installation into a ROM build.
