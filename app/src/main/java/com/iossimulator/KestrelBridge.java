// SPDX-License-Identifier: GPL-3.0-or-later
package com.iossimulator;

/** Small JNI boundary for the Kestrel native compatibility prototype. */
public final class KestrelBridge {
    private static final boolean LOADED;

    static {
        boolean loaded;
        try {
            System.loadLibrary("kestrel_android");
            loaded = true;
        } catch (UnsatisfiedLinkError error) {
            loaded = false;
        }
        LOADED = loaded;
    }

    private KestrelBridge() {}

    public static boolean isLoaded() {
        return LOADED;
    }

    public static String getBuildInfo() {
        if (!LOADED) return "Kestrel native library is not available for this device.";
        return nativeGetBuildInfo();
    }

    public static String runSelfTest() {
        if (!LOADED) return "NOT LOADED: native library could not be loaded.";
        return nativeRunSelfTest();
    }

    private static native String nativeGetBuildInfo();
    private static native String nativeRunSelfTest();
}
