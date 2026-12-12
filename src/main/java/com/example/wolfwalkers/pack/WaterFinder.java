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
        // 2. rings over the surface, nearest first
        for (int r = 2; r <= radius; r += 2) {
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
        // 3. caves and other covered places: random samples around the wolf
        for (int i = 0; i < 20; i++) {
            BlockPos p = origin.offset(random.nextInt(radius * 2 + 1) - radius,
                    random.nextInt(9) - 4, random.nextInt(radius * 2 + 1) - radius);
            if (!level.hasChunkAt(p)) continue;
            Spot s = validate(level, p);
            if (s != null) return s;
        }
        return null;
    }

    static void remember(Wolf wolf, BlockPos water) {
        wolf.getPersistentData().putLong(MEMORY, water.asLong());
    }

    /** Water with open air above it and a free, solid-floored shore block next to it. */
    @Nullable
    public static Spot validate(Level level, BlockPos water) {
        if (!level.getFluidState(water).is(FluidTags.WATER)) return null;
        BlockPos above = water.above();
        if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) return null;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            BlockPos s = water.relative(d);
            if (level.getBlockState(s.below()).isFaceSturdy(level, s.below(), Direction.UP)
                    && level.getBlockState(s).getCollisionShape(level, s).isEmpty()
                    && level.getFluidState(s).isEmpty()) {
                return new Spot(water, s);
            }
        }
        return null;
    }
}
