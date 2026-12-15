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
- The current prototype is not yet linked into the Android APK.

## Planned engineering sequence

1. Stabilize and test the task, memory, IPC, and syscall abstractions.
2. Add an Android NDK/JNI bridge and report actual host ARM64 capabilities.
3. Define a documented, testable compatibility subset before implementing any Darwin-facing interfaces.
4. Evaluate integration with a legally obtained, compatible guest userspace and compare against the upstream iDroid architecture.
5. Treat each iOS release as a separate compatibility target; selecting a version in the UI is not evidence that its ABI is supported.

The upstream iDroid project is a reference, not code copied into this prototype. Any future reuse must follow its GPL-3.0 license and contributor requirements. No Apple firmware or proprietary binaries are included.

## Build and test

```sh
cmake -S . -B build
cmake --build build
ctest --test-dir build --output-on-failure
```
