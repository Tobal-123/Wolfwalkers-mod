package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.pack.WolfPackData.Pack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.Wolf;

/**
 * Individual needs of a wolf (0..100): hunger, thirst, energy and company. Health is the real health of the entity.
 * Saved in the wolf's own persistent data, so it works for vanilla wolves too and survives closing the world.
 * Updated once every 10 seconds per wolf (staggered), never every tick. 100 = fully satisfied.
 * Hunger and thirst each take about 60 real minutes to go from 100 to 0; the arithmetic and the time model live in
 * {@link NeedsDecay}. This is the ONLY place that lowers hunger and thirst.
 */
public final class WolfNeeds {
    public static final int LOW = 35;
    public static final int CRITICAL = 15;
    /** Health share below which a wolf is "gravely wounded". */
    public static final float WOUNDED = 0.30F;

    private static final String KEY = "WwNeeds";
    static final int PERIOD_TICKS = (int) NeedsDecay.PERIOD_TICKS;

    private WolfNeeds() { }

    private static CompoundTag tag(Wolf wolf) {
        CompoundTag root = wolf.getPersistentData();
        if (!root.contains(KEY)) {
            CompoundTag t = new CompoundTag();
            var r = wolf.getRandom();
            t.putFloat("h", 65 + r.nextInt(36));     // not everybody starts equally hungry
            t.putFloat("t", 65 + r.nextInt(36));
            t.putFloat("e", 70 + r.nextInt(31));
            t.putFloat("c", 60 + r.nextInt(41));
            t.putLong("last", wolf.level().getGameTime());
            root.put(KEY, t);
        }
        return root.getCompound(KEY);
    }

    public static int hunger(Wolf w) { return Math.round(tag(w).getFloat("h")); }
    public static int thirst(Wolf w) { return Math.round(tag(w).getFloat("t")); }
    public static int energy(Wolf w) { return Math.round(tag(w).getFloat("e")); }
    public static int company(Wolf w) { return Math.round(tag(w).getFloat("c")); }
    public static float healthShare(Wolf w) { return w.getHealth() / Math.max(1.0F, w.getMaxHealth()); }
    public static boolean isWounded(Wolf w) { return healthShare(w) <= WOUNDED; }

    private static void add(Wolf w, String key, float amount) {
        CompoundTag t = tag(w);
        t.putFloat(key, Math.max(0, Math.min(100, t.getFloat(key) + amount)));
    }

    public static void addHunger(Wolf w, float amount) { add(w, "h", amount); }
    public static void addThirst(Wolf w, float amount) { add(w, "t", amount); }
    public static void addEnergy(Wolf w, float amount) { add(w, "e", amount); }

    /** Called by the pack pass; only does work for one wolf in ten each second. */
    static void maybeUpdate(Wolf wolf, Pack pack, long now) {
        if (!NeedsDecay.due(now, wolf.getId())) return;
        CompoundTag t = tag(wolf);
        WolfTraits traits = WolfTraits.of(wolf);

        // hunger and thirst: drained by the real time elapsed since this wolf's own saved timestamp ("last")
        var v = wolf.getDeltaMovement();
        float factor = NeedsDecay.factor(wolf.getTarget() != null, v.x * v.x + v.z * v.z, traits.roam, traits.restful);
        NeedsDecay.State state = new NeedsDecay.State(t.getFloat("h"), t.getFloat("t"), t.getLong("last"));
        long dt = NeedsDecay.advance(state, now, factor);      // time while unloaded is not simulated (capped)
        t.putLong("last", state.last);
        if (dt == 0L) return;                                   // too soon (or the clock was resynchronised)
        t.putFloat("h", state.hunger);
        t.putFloat("t", state.thirst);
        float steps = dt / (float) PERIOD_TICKS;                // energy and company keep their own, unchanged rates

        add(wolf, "e", wolf.isInSittingPose() ? 4.0F * steps : -(wolf.level().isNight() ? 0.9F : 0.6F) * steps);

        boolean together = false;
        if (wolf.isTame() && wolf.getOwner() != null && wolf.distanceToSqr(wolf.getOwner()) < 100.0D) {
            together = true;
        } else if (pack != null) {
            for (Wolf other : pack.loadedWolves()) {
                if (other != wolf && other.distanceToSqr(wolf) < 64.0D) { together = true; break; }
            }
        }
        if (traits.social < WolfTraits.LONER) {
            t.putFloat("c", Math.max(50.0F, t.getFloat("c")));   // lone wolves do not need company
        } else {
            add(wolf, "c", together ? 4.0F * steps : -1.5F * steps);
        }

        // health: well kept wolves heal; starving or dehydrated ones weaken, but never die from need alone
        float h = t.getFloat("h"), th = t.getFloat("t");
        if (wolf.getHealth() < wolf.getMaxHealth() && h > 40 && th > 40) {
            wolf.heal(wolf.isInSittingPose() ? 2.0F : 1.0F);
        } else if ((h <= 0 || th <= 0) && wolf.getHealth() > 4.0F) {
            wolf.setHealth(wolf.getHealth() - 1.0F);
        }
        if (wolf.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            com.example.wolfwalkers.totem.WolfBinding.snapshot(sl, wolf);      // only does something for bound wolves
        }
    }
}
