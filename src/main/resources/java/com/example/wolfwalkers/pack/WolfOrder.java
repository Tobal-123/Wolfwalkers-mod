package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

/** What a tamed wolf has been told to do. Saved in the wolf's persistent data (works for vanilla wolves too). */
public enum WolfOrder {
    FOLLOW,    // follows its owner (vanilla behaviour)
    STAY,      // sits and waits
    PROTECT,   // follows its owner and attacks whatever threatens the owner or the pack
    WANDER,    // lives its own life around its home: roams, sits, drinks, looks for food
    RETURN;    // goes back to its home, then wanders there

    private static final String KEY = "WwOrder";
    private static final String HOME = "WwHome";

    public static WolfOrder of(Wolf wolf) {
        if (wolf.isOrderedToSit()) return STAY;
        int v = wolf.getPersistentData().getInt(KEY);
        WolfOrder o = values()[Math.floorMod(v, values().length)];
        return o == STAY ? FOLLOW : o;      // the stored STAY was undone by a vanilla right-click
    }

    public static void set(Wolf wolf, WolfOrder order) {
        wolf.getPersistentData().putInt(KEY, order.ordinal());
        boolean stay = order == STAY;
        wolf.setOrderedToSit(stay);
        wolf.setInSittingPose(stay);
        if (stay) {
            wolf.getNavigation().stop();
            wolf.setTarget(null);
        }
        if (order == WANDER && !hasHome(wolf)) setHome(wolf, wolf.blockPosition());
    }

    /** Gives an order from the player. WANDER makes the current spot the wolf's home. */
    public static void apply(Wolf wolf, WolfOrder order) {
        if (order == WANDER) setHome(wolf, wolf.blockPosition());
        set(wolf, order);
    }

    public static boolean hasHome(Wolf wolf) { return wolf.getPersistentData().contains(HOME); }

    @Nullable
    public static BlockPos home(Wolf wolf) {
        CompoundTag t = wolf.getPersistentData();
        return t.contains(HOME) ? BlockPos.of(t.getLong(HOME)) : null;
    }

    public static void setHome(Wolf wolf, BlockPos pos) {
        wolf.getPersistentData().putLong(HOME, pos.asLong());
    }

    /** True when the wolf may act on its own needs and instincts. */
    public static boolean autonomous(Wolf wolf) {
        if (!wolf.isTame()) return true;
        WolfOrder o = of(wolf);
        return o == WANDER || o == RETURN;
    }
}
