package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

/**
 * What the Pack Staff tells a wolf: "go there, there is water / food". A guide makes the wolf walk to the place
 * (GuidedGoal); once it is there it WANTS to drink or eat even if it was not very thirsty or hungry yet, and the
 * usual water and food goals do the rest. Saved in the wolf, short-lived.
 */
public final class WolfGuide {
    public static final int WATER = 0, FOOD = 1;
    private static final String GUIDE = "WwGuide", WANT = "WwWant";

    private WolfGuide() { }

    public static void guide(Wolf wolf, int kind, BlockPos pos, long until) {
        CompoundTag t = new CompoundTag();
        t.putInt("k", kind);
        t.putLong("p", pos.asLong());
        t.putLong("u", until);
        wolf.getPersistentData().put(GUIDE, t);
    }

    /** The place the staff sent the wolf to, if the guide is still valid. */
    @Nullable
    public static BlockPos target(Wolf wolf, long now) {
        CompoundTag t = wolf.getPersistentData().getCompound(GUIDE);
        if (!t.contains("p") || now > t.getLong("u")) return null;
        return BlockPos.of(t.getLong("p"));
    }

    public static int kind(Wolf wolf) {
        return wolf.getPersistentData().getCompound(GUIDE).getInt("k");
    }

    /** The wolf got where it was sent: the guide ends and it now wants to drink / eat for a while. */
    public static void arrived(Wolf wolf, long now) {
        int kind = kind(wolf);
        wolf.getPersistentData().remove(GUIDE);
        CompoundTag w = new CompoundTag();
        w.putInt("k", kind);
        w.putLong("u", now + 900L);
        wolf.getPersistentData().put(WANT, w);
    }

    public static void clear(Wolf wolf) {
        wolf.getPersistentData().remove(GUIDE);
        wolf.getPersistentData().remove(WANT);
    }

    public static boolean wants(Wolf wolf, int kind, long now) {
        CompoundTag w = wolf.getPersistentData().getCompound(WANT);
        return w.contains("u") && now <= w.getLong("u") && w.getInt("k") == kind;
    }
}
