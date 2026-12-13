package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Finds a place where a wolf can drink: water to look at and a free shore block to stand on.
 * It checks the remembered drinking place first, then looks outwards in rings over the surface (nearest first),
 * and finally samples a few random points for water inside caves. Called rarely (every few seconds at most).
 */
public final class WaterFinder {
    private static final String MEMORY = "WwWater";

    public record Spot(BlockPos water, BlockPos stand) { }

    private WaterFinder() { }

    @Nullable
    static Spot find(Wolf wolf, int radius) {
        Level level = wolf.level();
        BlockPos origin = wolf.blockPosition();

        // 1. the place where this wolf drank last time
        if (wolf.getPersistentData().contains(MEMORY)) {
            BlockPos mem = BlockPos.of(wolf.getPersistentData().getLong(MEMORY));
            if (mem.distSqr(origin) <= (double) (radius + 6) * (radius + 6)) {
                Spot s = validate(level, mem);
                if (s != null) return s;
            }
        }
        return findNear(level, origin, wolf.getRandom(), radius);
    }

    /** Rings over the surface (nearest first), then random samples for caves. Used by wolves and by the totem. */
    @Nullable
    public static Spot findNear(Level level, BlockPos origin, net.minecraft.util.RandomSource random, int radius) {
        return findNear(level, origin, random, radius, 20);
    }

    /** Same, with a chosen number of random samples for caves (the staff does one search and can afford more). */
    @Nullable
    public static Spot findNear(Level level, BlockPos origin, net.minecraft.util.RandomSource random, int radius, int caveSamples) {
        // 2. rings over the surface, nearest first (the water right next to the player counts too)
        for (int r = 1; r <= radius; r += (r < 4 ? 1 : 2)) {
            int steps = Math.max(8, r * 3);
            for (int i = 0; i < steps; i++) {
                double a = Math.PI * 2.0D * i / steps;
                BlockPos flat = new BlockPos(origin.getX() + (int) Math.round(Math.cos(a) * r), origin.getY(),
                        origin.getZ() + (int) Math.round(Math.sin(a) * r));
                if (!level.hasChunkAt(flat)) continue;
                BlockPos water = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE, flat).below();
                if (Math.abs(water.getY() - origin.getY()) > 6) continue;
                Spot s = validate(level, water);
                if (s != null) return s;
            }
        }
        // 3. caves and other covered places: the surface rings above cannot see water under a roof, so look through
        //    the whole volume around the wolf (nearest water first). Rare (cooldown in the goal), so the cost is fine.
        Spot found = scanVolume(level, origin, Math.min(radius, 20));
        if (found != null) return found;
        // 4. a few random samples further up and down (deep pools, water on another floor)
        for (int i = 0; i < caveSamples; i++) {
            BlockPos p = origin.offset(random.nextInt(radius * 2 + 1) - radius,
                    random.nextInt(17) - 8, random.nextInt(radius * 2 + 1) - radius);
            if (!level.hasChunkAt(p)) continue;
            Spot s = validate(level, p);
            if (s != null) return s;
        }
        return null;
    }

    /** Exhaustive search of the box around the origin (+-5 blocks in height). Returns the nearest valid drinking spot. */
    @Nullable
    private static Spot scanVolume(Level level, BlockPos origin, int radius) {
        Spot best = null;
        double bestD = Double.MAX_VALUE;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                m.set(origin.getX() + dx, origin.getY(), origin.getZ() + dz);
                if (!level.hasChunkAt(m)) continue;
                for (int dy = -5; dy <= 5; dy++) {
                    double d = dx * dx + dz * dz + dy * dy;
                    if (d >= bestD) continue;
                    m.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!level.getFluidState(m).is(FluidTags.WATER)) continue;
                    Spot s = validate(level, m.immutable());
                    if (s != null) { best = s; bestD = d; }
                }
            }
        }
        return best;
    }

    static void remember(Wolf wolf, BlockPos water) {
        wolf.getPersistentData().putLong(MEMORY, water.asLong());
    }

    /**
     * Water with open air above it and a free shore block to stand on. The shore can be lower than the water
     * (a beach), at the same height as the water block (a lake or pond dug into flat ground: the wolf stands on the
     * ground, one block above the water block) or the standing block itself can be the one beside the water.
     */
    @Nullable
    public static Spot validate(Level level, BlockPos water) {
        if (!level.getFluidState(water).is(FluidTags.WATER)) return null;
        BlockPos above = water.above();
        if (!level.getFluidState(above).isEmpty()) return null;                       // not the surface
        if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()
                && !(level.getBlockState(above).getBlock() instanceof net.minecraft.world.level.block.WaterlilyBlock)) return null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int dy = 0; dy <= 1; dy++) {
                BlockPos s = water.relative(d).above(dy);
                if (isStandable(level, s)) return new Spot(water, s);
            }
        }
        return null;
    }

    /** A block a wolf can stand in: solid floor, free body and head space, no fluid. */
    private static boolean isStandable(Level level, BlockPos s) {
        return level.getBlockState(s.below()).isFaceSturdy(level, s.below(), Direction.UP)
                && level.getBlockState(s).getCollisionShape(level, s).isEmpty()
                && level.getBlockState(s.above()).getCollisionShape(level, s.above()).isEmpty()
                && level.getFluidState(s).isEmpty();
    }

    /**
     * Water that the player points at (a source or flowing block, even a single block of water in the ground):
     * goes up to its surface and finds a shore to stand on; if there is no good shore, the nearest standable block
     * within 3 blocks is used so the wolves still come close.
     */
    @Nullable
    public static Spot spotAt(Level level, BlockPos water, BlockPos fallbackStand) {
        if (!level.getFluidState(water).is(FluidTags.WATER)) return null;
        BlockPos top = water;
        for (int i = 0; i < 12 && level.getFluidState(top.above()).is(FluidTags.WATER); i++) top = top.above();
        Spot s = validate(level, top);
        if (s != null) return s;
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(top.offset(-3, -2, -3), top.offset(3, 2, 3))) {
            if (!isStandable(level, p)) continue;
            double dd = p.distSqr(top);
            if (dd < bestD) { bestD = dd; best = p.immutable(); }
        }
        return new Spot(top, best != null ? best : fallbackStand);
    }
}
