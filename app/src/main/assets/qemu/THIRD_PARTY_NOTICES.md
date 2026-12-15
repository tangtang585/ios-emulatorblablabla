# Third-party notices: Kestrel Android QEMU runtime

The Android ARM64 QEMU runtime is built from source during the
`Build Kestrel Android QEMU runtime` workflow and is packaged into the
integrated Kestrel APK by that workflow. The APK includes the three runtime
ELF files under the arm64-v8a native library directory.

## QEMU

- Project: QEMU
- Source: https://www.qemu.org/
- Source release used by the build recipe: QEMU 11.1.2
- License: GNU General Public License, version 2 (GPL-2.0)
- License text: https://www.gnu.org/licenses/old-licenses/gpl-2.0.html

## Android build recipe and compatibility patches

- Project: ExTV/Podroid
- Pinned source revision: https://github.com/ExTV/Podroid/tree/7f2fa7bbb66ffc23c1b77add95b19f4ab892d295
- Relevant build inputs: `Dockerfile`, `build-tools/cross-android-aarch64.ini`,
  and `podroid-launcher.c`
- Repository license: GPL-2.0
- The build workflow checks out this exact source revision and compiles the
  QEMU runtime; it does not download or redistribute an unexplained prebuilt
  binary.

The resulting runtime package includes QEMU, libslirp, and the small launcher
from that build recipe. Preserve these notices and the corresponding source
references when redistributing the runtime. The complete pinned build recipe
and QEMU source release are the corresponding source inputs for this build.

## Kestrel boundary

The generic QEMU `virt` machine is for an ARM64 Linux guest validation only.
It is not an iPhone hardware model and does not boot IPSW or iOS firmware.
