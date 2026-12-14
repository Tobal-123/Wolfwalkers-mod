package com.example.wolfwalkers.totem;

import com.example.wolfwalkers.pack.WolfNeeds;
import com.example.wolfwalkers.pack.WolfOrder;
import com.example.wolfwalkers.pack.WolfPackData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** A tamed wolf bound to a totem: the totem is its home. Saved in the wolf (works for vanilla wolves too). */
public final class WolfBinding {
    private static final String POS = "WwTotem", DIM = "WwTotemDim";

    private WolfBinding() { }

    @Nullable
    public static BlockPos totemOf(Wolf wolf) {
        CompoundTag t = wolf.getPersistentData();
        if (!t.contains(POS) || !wolf.level().dimension().location().toString().equals(t.getString(DIM))) return null;
        return BlockPos.of(t.getLong(POS));
    }

    public static boolean isBoundTo(Wolf wolf, BlockPos totem) {
        BlockPos p = totemOf(wolf);
        return p != null && p.equals(totem);
    }

    public static void bind(ServerLevel level, Wolf wolf, BlockPos totem) {
        CompoundTag t = wolf.getPersistentData();
        t.putLong(POS, totem.asLong());
        t.putString(DIM, level.dimension().location().toString());
        WolfOrder.clearHome(wolf);          // no loose spot (the owner's house...): from now on the totem itself is its home
        snapshot(level, wolf);
    }

    public static void unbind(ServerLevel level, Wolf wolf) {
        wolf.getPersistentData().remove(POS);
        wolf.getPersistentData().remove(DIM);
        WolfOrder.clearHome(wolf);
        if (wolf.getOwnerUUID() != null) WolfPackData.get(level).progressOf(wolf.getOwnerUUID()).bound.remove(wolf.getUUID());
        WolfPackData.get(level).setDirty();
    }

    /**
     * A free place next to the totem where a wolf can stand. It looks in three dimensions (up to 3 blocks around and
     * 2 above or below the totem's own level), so it works for a totem in a cave, on a ledge or up a tree.
     * Only call it when the totem's chunk is loaded.
     */
    public static BlockPos standSpot(Level level, BlockPos totem) {
        for (int r = 1; r <= 3; r++) {
            for (int dy : new int[]{0, 1, -1, 2, -2}) {
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos p = totem.relative(d, r).above(dy);
                    BlockPos below = p.below();
                    if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                            && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                            && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                            && level.getFluidState(p).isEmpty()) return p;
                }
            }
        }
        return totem.above();
    }

    /** Keeps the totem's list of "its" wolves up to date (called with each needs update of a bound wolf). */
    public static void snapshot(ServerLevel level, Wolf wolf) {
        BlockPos totem = totemOf(wolf);
        if (totem == null || wolf.getOwnerUUID() == null) return;
        WolfPackData data = WolfPackData.get(level);
        WolfPackData.Bound b = data.progressOf(wolf.getOwnerUUID()).bound.computeIfAbsent(wolf.getUUID(), k -> new WolfPackData.Bound());
        b.name = wolf.getDisplayName().getString();
        b.health = wolf.getHealth();
        b.maxHealth = wolf.getMaxHealth();
        b.hunger = WolfNeeds.hunger(wolf);
        b.thirst = WolfNeeds.thirst(wolf);
        b.energy = WolfNeeds.energy(wolf);
        b.company = WolfNeeds.company(wolf);
        b.totem = totem.asLong();
        b.seen = level.getGameTime();
        b.x = wolf.getBlockX();
        b.y = wolf.getBlockY();
        b.z = wolf.getBlockZ();
        data.setDirty();
    }
}
