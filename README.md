# iOS Emulator (Android)

An iOS-inspired interface simulator targeting Android 9+ (API 28+).

## Included
- Selectable iOS 14 through iOS 27 preview labels
- Live IPSW.me device catalogue covering iPhone and iPod models, with iOS 14 through iOS 27 generation filters and per-device firmware history
- iPhone-inspired home screen and app tiles
- Control Center and simple app previews
- Experimental execution information screen
- Android ARM64 VM setup screen with Linux kernel and initramfs document pickers, memory presets, and runtime detection
- Android-only QEMU integration roadmap for a first generic ARM64 Linux guest
- Clearly labeled generic AArch64 VM profile and host-acceleration limitations

## Important limitations
This project is a research prototype, not Apple's iOS operating system. Selecting a version changes the preview label; it does not install or boot that iOS release. The iOS 14–27 range is a catalogue/preview selector only: firmware availability and device compatibility vary by iPhone/iPod model, and missing versions are not fabricated. The experimental execution screen and QEMU ARM64 Lab are informational diagnostics only in the current build. QEMU is not bundled in the current APK, and no guest OS is supplied. The VM setup screen saves Linux kernel/initramfs document references and a memory preset, but cannot start a VM until the native QEMU runtime and launch adapter are integrated. No iOS firmware or Apple GPU driver is supported. The first planned execution milestone is a tiny ARM64 Linux guest under QEMU on Android; that is not iOS. See [the Android-only QEMU plan](native/qemu/ANDROID_PORT_PLAN.md). No iOS firmware or Apple proprietary components are bundled.

## Android QEMU runtime build

The repository now includes a separate manual workflow at
`.github/workflows/build-qemu-runtime.yml`. It builds the AArch64 QEMU system
emulator for Android from source using a pinned GPL-2.0 Android build recipe,
checks the output ELF architecture and 16 KiB load-segment alignment, and
uploads an inspection artifact. Run **Build Kestrel Android QEMU runtime** from
the GitHub Actions tab on the `kestrel-kernel-prototype` branch.

This runtime artifact is deliberately not bundled into the APK yet. It must be
built and inspected first; the Android app still does not launch a guest VM.
The next integration step is to package the verified runtime, safely copy
user-selected Linux kernel/initramfs files into app-private storage, and add a
foreground VM process/serial-console/Stop lifecycle. See
[native/qemu/THIRD_PARTY_NOTICES.md](native/qemu/THIRD_PARTY_NOTICES.md).

## Build APK
1. Open the repository's Actions tab.
2. Select Build Android APK and run the workflow, or push to main.
3. Download the ios-emulator-debug-apk artifact from the completed run.
4. Extract the ZIP and install app-debug.apk on an Android 9+ device.

Minimum Android version: Android 9 (API 28). Build JDK: 17.
