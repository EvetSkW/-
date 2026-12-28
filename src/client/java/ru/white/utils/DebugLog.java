package ru.white.utils;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class DebugLog {

    // true — только когда сам разрабатываешь. В сборке для людей ВСЕГДА false.
    public static final boolean ENABLED = false;

    public static void print(String message) {
        if (ENABLED) {
            System.out.println(message);
        }
    }

    public static void print(String prefix, String message) {
        if (ENABLED) {
            System.out.println("[" + prefix + "] " + message);
        }
    }

    public static void error(String message, Throwable throwable) {
        if (ENABLED) {
            System.out.println(message);
            if (throwable != null) {
                throwable.printStackTrace();
            }
        }
    }

    private DebugLog() {
    }
}