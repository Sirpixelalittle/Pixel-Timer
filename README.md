# Pixel Timer

Pixel Timer is an Android app for a temporary root attempt using CVE-2026-98260. It adapts the [SamTimer](https://github.com/yoro1836/SamTimer) app interface to per-device Pixel payloads.

Supported stock profiles (all require 4 KiB pages):

| Devices | Codename(s) | Build | Kernel | Payload | Status |
|---|---|---|---|---|---|
| Pixel 8 Pro | `husky` | `CP3A.261005.005` | `6.1.162-android14-11-g9dd05ae3a1de-ab16261587` | `libtimer_husky.so` | device-tested |
| Pixel 9a | `tegu` | `CP4A.261205.008.B2` | `6.1.172-android14-11-g685790ab5382-ab16614533` | `libtimer_pixel9.so` | device-tested |
| Pixel 9 / 9 Pro / 9 Pro XL / 9 Pro Fold | `tokay` / `caiman` / `komodo` / `comet` | `CP4A.261205.008.B2` | `6.1.172-android14-11-g685790ab5382-ab16614533` | `libtimer_pixel9.so` | device-tested |
| Pixel 10a | `stallion` | `CP4A.261205.008.B4` | `6.1.172-android14-11-g7275f8d02a81-ab16585500` | `libtimer_stallion.so` | kernel-image verified |
| Pixel 10 / 10 Pro / 10 Pro XL / 10 Pro Fold | `frankel` / `blazer` / `mustang` / `rango` | `CP4A.261205.008.B3` | `6.12.81-android16-6-ge0dafbce8d5c-ab16588451-4k` | `libtimer_pixel10.so` | device-tested (Pixel 10) |
| Pixel 11 / 11 Pro / 11 Pro XL / 11 Pro Fold | `cubs` / `grizzly` / `kodiak` / `yogi` | `CP4A.261205.008.A2` / `.B2` | `6.12.81-android16-6-gda51e9e59a3c-ab16583845-4k` | `libtimer_pixel11.so` | device-tested (Pixel 11 Pro XL) |

The whole Pixel 9 family (`tegu`, `tokay`, `caiman`, `komodo`, `comet`) ships the same GKI kernel image (sha256 `3e6c9d95…`), so one payload serves all five devices. The Pixel 8 Pro, Pixel 9 and Pixel 9a profiles have been verified on physical devices; the remaining Pixel 9 models share the identical kernel image and payload. The Pixel 11 series profile was validated on a Pixel 11 Pro XL and the Pixel 10 series profile on a Pixel 10 (the four models in each family share the same kernel image and payload). The Pixel 10a profile is derived from the exact stock kernel image (allocation call sites, KASLR geometry, BTF struct layouts, LSM/cred layout, SELinux/cred symbols) and builds cleanly, but its on-device root chain has not been validated yet. The app refuses to run on any other device or kernel.

Root is temporary and clears on reboot. A failed attempt can leave the device unstable until a reboot. Use only on a device you own or are authorized to test.

## What the app does

1. Uses Shizuku's shell UserService (uid 2000) to run the native payload matching the exact device profile.
2. Checks the exact device, kernel release, and page size before the payload touches tracing or timers. The native payload repeats the check.
3. Gains a temporary root worker and attempts to late-load the bundled KernelSU Next v3.4.2 `ksud` for the profile's KMI (`android14-6.1` for the 6.1 builds, `android16-6.12` for the 6.12 builds).
4. Reports success only if the `kernelsu` module appears in `/proc/modules`.

The app includes an optional auto-root switch. It waits for Shizuku after reboot, and disables itself if a run fails or the device profile changes.

## Requirements

- One of the supported stock builds and kernels above.
- Shizuku running through wireless debugging, with permission granted to Pixel Timer.
- The [KernelSU Next v3.4.2 manager](https://github.com/KernelSU-Next/KernelSU-Next/releases/tag/v3.4.2) to grant `su` after the module loads. Use the manager from the same release as the bundled `ksud`.

## Build and install

Open this directory in Android Studio, or run:

```sh
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

The build compiles `app/src/main/cpp/timer.c` once per kernel profile into ARM64 payloads:

- `offsets.h` → `libtimer_husky.so` (Pixel 8 Pro)
- `offsets_pixel9.h` (`-DPIXEL_PROFILE_PIXEL9`) → `libtimer_pixel9.so` (Pixel 9 series: `tegu`, `tokay`, `caiman`, `komodo`, `comet`)
- `offsets_stallion.h` (`-DPIXEL_PROFILE_STALLION`) → `libtimer_stallion.so` (Pixel 10a)
- `offsets_pixel10.h` (`-DPIXEL_PROFILE_PIXEL10`) → `libtimer_pixel10.so` (Pixel 10 series)
- `offsets_pixel11.h` (`-DPIXEL_PROFILE_PIXEL11`) → `libtimer_pixel11.so` (Pixel 11 series)

Set `ANDROID_NDK_HOME` or `ndk.dir` if the Android NDK is not found. The app version is **1.5** (`versionCode 6`).

Start Shizuku, launch Pixel Timer, and tap **Root now**. Wait for the result before attempting another run. If the app times out or reports a failed root attempt, reboot before retrying. The manager can be installed from the link shown after a successful load.

## Source and credits

- Android app: adapted from [SamTimer](https://github.com/yoro1836/SamTimer), including its Shizuku and Compose structure. The forked app also credited RiosWesley and fntz1.
- Native timer exploit: adapted from SamTimer's CVE-2026-98260 code, with the Pixel 8 Pro profile, the shared Pixel 9 series profile and temporary root worker from the local proof of concept, plus Pixel 10 series, Pixel 10a and Pixel 11 series kernel profiles. The original exploit credits woshigenm/CVE-2026-98260 and the aurora port.
- Root manager and late-load binary: [KernelSU Next](https://github.com/KernelSU-Next/KernelSU-Next).
