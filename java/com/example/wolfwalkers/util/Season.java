package com.example.wolfwalkers.util;

import java.time.LocalDate;
import java.time.Month;

/**
 * The Christmas content is only active in December (by the date of the machine that asks: the server for
 * gameplay and world decoration, the client for textures).
 * For testing, start the game with  -Dwolfwalkers.christmas=on  (always) or  =off  (never).
 */
public final class Season {
    private Season() {}

    private static final String OVERRIDE = System.getProperty("wolfwalkers.christmas", "auto");
    private static long checkedAt = 0L;
    private static boolean cached = false;

    public static boolean isChristmas() {
        if ("on".equalsIgnoreCase(OVERRIDE)) return true;
        if ("off".equalsIgnoreCase(OVERRIDE)) return false;
        long now = System.currentTimeMillis();
        if (now - checkedAt > 60_000L) {          // look at the calendar once a minute, not every frame
            cached = LocalDate.now().getMonth() == Month.DECEMBER;
            checkedAt = now;
        }
        return cached;
    }
}
