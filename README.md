# Auto ADB

Android app that keeps ADB reachable over the network without a cable:

- Turns **Wireless debugging** back on at boot and whenever Wi-Fi reconnects.
- Reopens the fixed **port 5555** (like `adb tcpip 5555`) after every reboot, so `adb connect <phone>:5555` always works.

No background service, no notification. Needs Android 11+.

## How it works

- **Boot / app update**: `Receiver` sets `adb_wifi_enabled=1`, then connects to the phone's own adbd over wireless debugging (TLS, found via mDNS) and sends `tcpip:5555`. It runs directly in the receiver, not as a job, because jobs can be held back for heat or app standby.
- **Wi-Fi reconnect**: Android sets `adb_wifi_enabled` to 0 when Wi-Fi drops. `AdbJob` is a JobScheduler job triggered by that setting changing, and it waits for Wi-Fi before turning wireless debugging back on.
- **ADB client**: [libadb-android](https://github.com/MuntashirAkon/libadb-android) with a key pair stored in app storage, paired once with the phone.

## Setup

1. Install the APK and open **Auto ADB** once.
2. Grant permission from a computer, which lets the app change the wireless debugging setting:
   ```
   adb shell pm grant dev.lkz.autoadb android.permission.WRITE_SECURE_SETTINGS
   ```
3. Pair: in split screen, open **Developer options → Wireless debugging → Pair device with pairing code** and enter the port and code in the app.
4. Recommended: exempt the app from battery optimization, so the Wi-Fi reconnect job isn't delayed:
   ```
   adb shell dumpsys deviceidle whitelist +dev.lkz.autoadb
   ```

Both checklist items in the app show ☑ when done.

## Build

Requires Nix with flakes:

```
nix develop -c gradle assembleRelease
adb install -r build/outputs/apk/release/auto-adb-release.apk
```

The release APK is signed with the debug key, which is fine for sideloading onto your own phone.

## Caveats

- Port 5555 is plain ADB, not encrypted. Anyone who can reach it still has to be approved on the phone, but keep it on a trusted network such as your tailnet.
- If the phone overheats (thermal status moderate or worse), Android may delay the Wi-Fi reconnect job until it cools. The boot path is not affected.
- Turning wireless debugging off by hand while on Wi-Fi gets undone within about 10 seconds. To keep it off, disable or uninstall the app.
