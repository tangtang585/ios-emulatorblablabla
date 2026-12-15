# Kestrel kernel compatibility prototype

Kestrel is an original, host-process compatibility-layer prototype for the Android iOS-runtime research project. It is **not** a bootable operating-system kernel and it does not run iOS, XNU, firmware, or IPA applications.

## First milestone

This C++20 core currently models a small subset of kernel-style primitives:

- isolated task records
- page-aligned guest-memory regions with bounds checking
- bounded message queues as a starting point for Mach-style IPC
- a registered syscall-dispatch interface with explicit unsupported-call results
- host-side smoke tests

## What it does not do

- It does not execute AArch64 guest instructions.
- It does not implement Apple's XNU ABI, Mach traps, IOKit, launchd, dyld, code signing, or sandboxing.
- It does not load or decrypt Apple firmware or applications.
- It does not provide GPU translation or hardware passthrough.
- The native compatibility prototype is linked into the Android APK through JNI.

## Planned engineering sequence

1. Stabilize and test the task, memory, IPC, and syscall abstractions.
2. Maintain the Android NDK/JNI bridge and report actual host ARM64 capabilities.
3. Inspect user-selected IPSW ZIP structure with strict entry and decompression limits; do not extract or execute firmware.
4. Build a separate, bootable experimental ARM64 research kernel under QEMU before attempting any Darwin-facing compatibility work.
5. Evaluate integration with a legally obtained, compatible guest userspace and compare against upstream projects.
6. Treat each iOS release as a separate compatibility target; selecting a version in the UI is not evidence that its ABI is supported.

The upstream iDroid project is a reference, not code copied into this prototype. Any future reuse must follow its GPL-3.0 license and contributor requirements. No Apple firmware or proprietary binaries are included.

## Build and test

```sh
cmake -S . -B build
cmake --build build
ctest --test-dir build --output-on-failure
```


## Kestrel v0.2 Android milestone

The Android app includes a bounded IPSW archive inspector. It scans a limited amount of ZIP content and reports selected manifest / boot-related paths when found. It is a partial structural inspection only: it does not authenticate, decrypt, extract, install, or boot Apple firmware.

The QEMU ARM64 screen remains a capability / research report. QEMU is not bundled and no guest kernel is booted by this milestone. The next engineering target is an independent minimal ARM64 kernel that can be built and tested in QEMU; that would still be separate from Apple's XNU kernel.

 
## Kestrel v0.3 — BIG UPDATE: Apple firmware catalogue

The Android firmware catalogue queries the public IPSW.me v4 device endpoint for:
- iPhone 11 — `iPhone12,1`
- iPhone 12 — `iPhone13,2`
- iPhone 13 — `iPhone14,5`

It filters catalogue entries for iOS 26 or iOS 27, displays reported signing state, build ID and file size, and offers an external Apple CDN link only for entries reported as signed. Signing information from a third-party catalogue may be delayed or stale; it is not live Apple TSS restore authorization. The feature does not download, decrypt, authenticate, install, or boot iOS.
