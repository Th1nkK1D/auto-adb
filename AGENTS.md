# Agent notes

## Commits

Use [Conventional Commits](https://www.conventionalcommits.org/): `<type>(<optional scope>): <summary>`

- Types: `feat`, `fix`, `refactor`, `perf`, `docs`, `build`, `chore`, `test`, `ci`, `style`, `revert`.
- Summary in imperative mood, lowercase, no trailing period, at most 72 characters.
- Breaking changes: add `!` after the type (`feat!: …`) and a `BREAKING CHANGE:` footer.

Examples:

```
feat: reopen port 5555 at boot
fix(job): wait for wi-fi behind a vpn
build: pin build-tools to 36.0.0
```

## Environment

Build inside the Nix flake's dev shell. Don't install the Android SDK, Gradle or a JDK any other way.

```
nix develop -c gradle assembleRelease
adb install -r build/outputs/apk/release/auto-adb-release.apk
```

- The `aapt2` Gradle downloads from Maven doesn't run on NixOS. The flake's `GRADLE_OPTS` points Gradle at the SDK's own copy, so keep it.
- If `~/.gradle` or `~/.android` isn't writable (e.g. in a sandbox), set `GRADLE_USER_HOME=$PWD/.gradle-home` and `ANDROID_USER_HOME=$PWD/.android-home`. Both are gitignored.

## Test device

The phone is in a server box, reachable only over adb at `polygon7a:5555` on the tailnet. Rebooting it, turning off Wi-Fi or wireless debugging, or running `adb usb` can cut off access. Ask before doing any of these.

Useful checks:

```
adb shell dumpsys jobscheduler dev.lkz.autoadb    # queued jobs and recent runs
adb logcat | grep auto-adb                         # app log
adb shell dumpsys thermalservice | grep "Thermal Status"
```

## Pitfalls already found

- `registerNetworkCallback` with a `PendingIntent` fires once, then Android releases it about 5 s later. It can't watch for Wi-Fi reconnects.
- The job's Wi-Fi `NetworkRequest` must not require `NOT_VPN`, or the job never runs while Tailscale is on.
- Boot work runs directly in `Receiver` (via `goAsync`), not as a job. Jobs are held back by heat (thermal status moderate or worse) and by the standby bucket, which can batch network jobs for up to 31 minutes.
- No AndroidX or UI libraries. Keep the APK small; most of its ~4 MB is Conscrypt.
