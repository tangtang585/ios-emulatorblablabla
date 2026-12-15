# Android-only QEMU integration plan

Kestrel's first execution target is the Android app on an ARM64 phone/tablet. The first guest is a small, known ARM64 Linux image on QEMU's generic `virt` machine. This is a validation guest, not iOS.

## Why Linux comes first

A QEMU system emulator must prove that it can create a virtual machine, load a guest kernel, provide a serial console and stop cleanly on the Android host. Until this works, an IPSW picker or iPhone-shaped UI is not evidence of firmware execution.

A successful Linux boot proves only that the QEMU host port and generic ARM64 machine work. It does not prove iPhone hardware emulation, XNU compatibility, Apple secure boot, SEP support, or iOS boot.

## Host target

- Android application only; no desktop dependency for the intended user workflow.
- Primary ABI: `arm64-v8a`.
- Native build: Android NDK + CMake.
- UI and lifecycle: Kotlin/Android; emulator core: native C/C++.
- Keep the emulator in a foreground, user-started session with explicit Stop and bounded resource settings.
- Do not assume KVM is available to an ordinary Android app. Start with TCG/software translation and measure it.
- Do not assume Vulkan support means an iOS-compatible GPU driver exists.

## Current implementation status

- The Android app has a generic QEMU `virt` setup screen, host diagnostics,
  user-selected Linux kernel/initramfs document references, and automatic
  conservative guest RAM selection.
- The GitHub Actions workflow builds an Android ARM64 QEMU runtime from
  source using a pinned GPL-2.0 Android build recipe. It unpacks the recipe's
  nested archive, validates AArch64 ELF files and 16 KiB load-segment
  alignment, then packages the libraries into an integrated debug APK.
- The Android app's QEMU screen invokes the packaged launcher with a generic
  AArch64 `virt` machine, TCG single-thread mode, a user-selected Linux
  kernel, optional initramfs, bounded guest RAM, serial output and a Stop
  control. Runtime launch and actual guest boot still require on-device tests
  with a compatible ARM64 Linux kernel/initramfs.

## Staged implementation

1. **Host feasibility probe:** report ABI, Android API, memory class/available RAM, storage, CPU features exposed to the app, and supported graphics APIs. Treat missing or inaccessible fields as unknown, not as unsupported hardware.
2. **QEMU source and license audit:** select a pinned upstream QEMU release; preserve GPL notices and source-offer obligations. Identify Android-specific portability patches separately.
3. **Minimal native build:** build only the AArch64 system emulator and the `virt` machine with the smallest practical device set. Exclude unused targets to reduce APK size.
4. **Runtime packaging:** package the native executable and required shared libraries for `arm64-v8a`; keep guest images user-imported rather than bundling copyrighted OS images.
5. **First guest boot:** let the user select a compatible, legally obtained minimal ARM64 Linux kernel/initramfs; show serial output, exit status, elapsed time and memory use.
6. **Stability and limits:** add conservative RAM/CPU caps, cancellation, process cleanup, crash reporting and thermal/performance notes. Avoid background execution by default.
7. **Only after the generic guest works:** investigate an iPhone platform model and Darwin/XNU compatibility as separate research milestones.

## Device constraints

The current development device is reported as an OPPO Pad SE with Android 16, ARM64 and 4 GB RAM. That is a tight budget for full-system emulation. Initial tests should use a very small guest memory allocation and a text console. Performance will depend on the exact SoC, Android kernel configuration, thermal limits and QEMU translation performance.

The app must not promise a usable iOS desktop or smooth graphics on this hardware. If a stage exceeds the device's safe memory or thermal budget, report that limitation rather than silently killing other apps.

## iOS firmware boundary

An IPSW is not a generic ARM64 disk image. Genuine iOS boot would additionally require a sufficiently accurate iPhone SoC/platform model, device tree and boot chain, security components, XNU support, Apple device drivers and graphics/display integration. Apple signing and restore authorization are separate from QEMU CPU emulation. Do not claim IPSW boot until a compatible firmware image demonstrably reaches a real iOS boot state.

No Apple firmware, keys, proprietary drivers or security-bypass code belong in this repository.
