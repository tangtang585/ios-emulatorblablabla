// SPDX-License-Identifier: GPL-3.0-or-later
#include <jni.h>

#include "kestrel/kernel.hpp"

#include <cstdint>
#include <string>
#include <vector>

namespace {
kestrel::Kernel g_kernel;

jstring to_java(JNIEnv* env, const std::string& value) {
    return env->NewStringUTF(value.c_str());
}
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_iossimulator_KestrelBridge_nativeRunSelfTest(JNIEnv* env, jclass) {
    try {
        const kestrel::TaskId task = g_kernel.create_task();
        if (task == 0) return to_java(env, "FAIL: task creation");

        const auto mapped = g_kernel.map_memory(task, 0x1000, 0x1000);
        if (mapped != kestrel::Status::Ok) {
            return to_java(env, "FAIL: virtual memory map (" +
                std::to_string(static_cast<int>(mapped)) + ")");
        }

        const kestrel::Bytes input{0x4b, 0x45, 0x53, 0x54, 0x52, 0x45, 0x4c};
        const auto written = g_kernel.write_memory(task, 0x1010, input);
        if (written != kestrel::Status::Ok) return to_java(env, "FAIL: memory write");

        const auto output = g_kernel.read_memory(task, 0x1010, input.size());
        if (!output || *output != input) return to_java(env, "FAIL: memory read/verify");

        const kestrel::PortName port = g_kernel.create_port(task);
        if (port == 0) return to_java(env, "FAIL: IPC port creation");

        const auto sent = g_kernel.send_message(task, port, kestrel::Message{1, input});
        if (sent != kestrel::Status::Ok) return to_java(env, "FAIL: IPC send");

        const auto received = g_kernel.receive_message(task, port);
        if (!received || received->id != 1 || received->payload != input) {
            return to_java(env, "FAIL: IPC receive/verify");
        }

        return to_java(env,
            "PASS: Android JNI is connected to Kestrel.\n"
            "Task creation: OK\n"
            "Virtual memory map/read/write: OK\n"
            "Message-port IPC send/receive: OK\n"
            "Syscall/ARM64 iOS compatibility: not implemented yet");
    } catch (...) {
        return to_java(env, "FAIL: native exception");
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_iossimulator_KestrelBridge_nativeGetBuildInfo(JNIEnv* env, jclass) {
#if defined(__aarch64__)
    constexpr const char* arch = "AArch64";
#elif defined(__x86_64__)
    constexpr const char* arch = "x86_64";
#elif defined(__arm__)
    constexpr const char* arch = "ARM32";
#else
    constexpr const char* arch = "unknown";
#endif
    return to_java(env, std::string("Kestrel native library loaded\nBuild architecture: ") + arch);
}
