# WG Scheduler

A minimal Android app that turns a WireGuard tunnel on and off at set times every day. Configure it once, forget about it.

Targets **Android 17 (API 37)**, min SDK 33 (Android 13).

# Disclaimer
Built from scratch using [Claude Opus 4.6](https://claude.ai) by Anthropic.

# Why? 
This app was designed to work around daily internet outages from my homelab (i.e. router is turned off). I wanted something that could automatically turn on my homelab VPN on and off, essentially being 'set and forget', hence this app was created.

## How it works

- Uses `AlarmManager` exact alarms to fire at the configured times daily
- Sends broadcast intents to the official WireGuard Android app:
  - `com.wireguard.android.action.SET_TUNNEL_UP`
  - `com.wireguard.android.action.SET_TUNNEL_DOWN`
- Alarms survive reboots via a `BOOT_COMPLETED` receiver
- Each alarm reschedules itself for the next day after firing

## Setup

1. Open the project in Android Studio and build it, or run:
   ```
   ./gradlew assembleDebug
   ```

2. Install on your device:
   ```
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

3. **In the WireGuard app**: Settings → enable **"Allow remote control of tunnels"**

4. **In WG Scheduler**: enter your tunnel name exactly as it appears in WireGuard, set your ON/OFF times, flip the switch

5. **System settings**: disable battery optimization for WG Scheduler so Android doesn't kill it in the background. On GrapheneOS: Settings → Apps → WG Scheduler → Battery → Unrestricted

6. When first enabling, Android will ask you to grant the **"Alarms & reminders"** permission — the app shows a banner if this hasn't been granted yet

## Permissions

| Permission | Why |
|---|---|
| `CONTROL_TUNNELS` | Send on/off intents to the WireGuard app |
| `SCHEDULE_EXACT_ALARM` | Fire at the exact minute, not batched |
| `RECEIVE_BOOT_COMPLETED` | Re-register alarms after a reboot |
| `POST_NOTIFICATIONS` | Brief notification when tunnel is toggled |

## Notes

- The tunnel name must match exactly (case-sensitive) what you see in the WireGuard app
- If you use **WG Tunnel** (the alternative client) instead of the official app, the intent package in `AlarmReceiver.kt` needs to be changed from `com.wireguard.android` to that app's package name
- Notifications use `IMPORTANCE_LOW` so they show silently
