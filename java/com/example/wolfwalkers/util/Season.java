package com.example.wolfwalkers.util;

import java.time.LocalDate;
import java.time.Month;

/**
 * The December date restriction is DISABLED: the Christmas content is active all year by default.
 * Start the game with  -Dwolfwalkers.christmas=off  (never),  =auto  (December only, by the date of the
 * machine that asks) or  =on  (always, the default).
 */
public final class Season {
    private Season() {}

    private static final String OVERRIDE = System.getProperty("wolfwalkers.christmas", "on");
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
