package com.example.wolfwalkers.pack;

/**
 * Hunger and thirst decay of a wolf, as pure arithmetic (no Minecraft classes, so it can be tested on its own).
 *
 * <h3>Time model</h3>
 * Everything is measured in <b>game ticks of the world clock</b> ({@code level.getGameTime()}), never in "calls":
 * <ul>
 *   <li>It is the same clock in every dimension, so changing dimension cannot restart or skew a timer.</li>
 *   <li>Sleeping only moves the day time, not the game time, so sleeping does not speed anything up.</li>
 *   <li>It is saved with the world, and each wolf stores the tick of its last update in its own NBT
 *       ({@link State#last}), so reloading an entity or the world does not reset the timer.</li>
 *   <li>The amount drained is {@code elapsed ticks x rate}, so it does not depend on how often the wolf is visited,
 *       nor on how many wolves are loaded.</li>
 *   <li>Time while the wolf was unloaded (player offline, far away) is NOT simulated beyond
 *       {@link #MAX_CATCH_UP_TICKS}, so coming back never finds a wolf that starved in the meantime.</li>
 * </ul>
 * At 20 TPS one game second is one real second, so {@link #HUNGER_DRAIN_TICKS} = 72000 is 60 real minutes. If the
 * server lags, game time (and so the needs) slows down with it, which is what a "world clock" system should do.
 */
public final class NeedsDecay {
    /** Game ticks for hunger to go from 100 to 0 under normal conditions: 60 minutes at 20 ticks per second. */
    public static final long HUNGER_DRAIN_TICKS = 60L * 60L * 20L;
    /** Same for thirst. Kept separate so each need can be tuned on its own. */
    public static final long THIRST_DRAIN_TICKS = 60L * 60L * 20L;

    /** Updates closer together than this are skipped (the time is not lost: it is added to the next update). */
    public static final long MIN_STEP_TICKS = 100L;
    /** The most time a single update will simulate (30 s). Anything beyond it is time the wolf was not loaded. */
    public static final long MAX_CATCH_UP_TICKS = 600L;
    /** A wolf is visited once every this many ticks (10 s), staggered by entity id. */
    public static final long PERIOD_TICKS = 200L;

    // ---- moderate modifiers (all multiply the base rate; never below 0.9x nor above 1.4x in total)
    static final float FACTOR_MIN = 0.90F;
    static final float FACTOR_MAX = 1.40F;
    /** Fighting (it has a target): +25 %. */
    static final float FIGHTING = 1.25F;
    /** Running (moving fast): +15 %. */
    static final float RUNNING = 1.15F;
    /** Horizontal speed squared (blocks/tick) above which a wolf counts as running (about 5.3 blocks/s). */
    static final double RUNNING_SPEED_SQR = 0.07D;
    /** Personality: +-0.1 % per point of (roam - restful), so +-8 % at the extremes of the 30 personalities. */
    static final float TRAIT_STEP = 0.001F;

    private NeedsDecay() { }

    /** The part of a wolf's needs that decays with time. Plain values so it is trivial to load from / save to NBT. */
    public static final class State {
        public float hunger;
        public float thirst;
        /** Game tick of the last update that was applied. */
        public long last;

        public State(float hunger, float thirst, long last) {
            this.hunger = hunger;
            this.thirst = thirst;
            this.last = last;
        }
    }

    /** Is it this wolf's turn? One tick in {@link #PERIOD_TICKS} of the (per second) pack pass, spread by entity id. */
    public static boolean due(long now, int entityId) {
        return (now / 20L + entityId) % (PERIOD_TICKS / 20L) == 0;
    }

    /**
     * Multiplier of the base rate for what the wolf is doing right now. Resting changes nothing (1.0): a sitting or
     * sleeping wolf is neither faster nor slower. Personality adds a small, bounded difference.
     *
     * @param fighting        the wolf has an attack target
     * @param horizontalSpeedSqr squared horizontal speed in blocks per tick
     * @param roam            personality trait 0..100 (likes to walk)
     * @param restful         personality trait 0..100 (likes to rest)
     */
    public static float factor(boolean fighting, double horizontalSpeedSqr, int roam, int restful) {
        float f = 1.0F + (roam - restful) * TRAIT_STEP;
        if (fighting) {
            f *= FIGHTING;
        } else if (horizontalSpeedSqr > RUNNING_SPEED_SQR) {
            f *= RUNNING;
        }
        return Math.max(FACTOR_MIN, Math.min(FACTOR_MAX, f));
    }

    /**
     * Applies the time that has passed since {@code s.last} to hunger and thirst.
     *
     * @return the number of ticks that were simulated (0 = nothing was applied; the caller should then also skip
     *         anything else that is driven by elapsed time)
     */
    public static long advance(State s, long now, float factor) {
        long raw = now - s.last;
        if (raw < 0) {                       // the world clock went backwards (restored backup, ...): resynchronise
            s.last = now;                    // instead of freezing the wolf's needs until the clock catches up
            return 0L;
        }
        if (raw < MIN_STEP_TICKS) return 0L; // too soon: keep `last`, the time adds up for the next update
        long dt = Math.min(raw, MAX_CATCH_UP_TICKS);
        s.last = now;
        float f = Math.max(FACTOR_MIN, Math.min(FACTOR_MAX, factor));
        s.hunger = clamp(s.hunger - (float) (100.0D * dt / HUNGER_DRAIN_TICKS * f));
        s.thirst = clamp(s.thirst - (float) (100.0D * dt / THIRST_DRAIN_TICKS * f));
        return dt;
    }

    private static float clamp(float v) {
        return Math.max(0.0F, Math.min(100.0F, v));
    }
}
