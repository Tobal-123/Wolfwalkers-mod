package com.example.wolfwalkers.advancement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * The totem ritual: a 3x3 hole completely filled with water (source blocks), a stone brick in the middle and the totem on
 * top of that brick. Only checks the world; it changes nothing.
 *
 * The brick may take the place of the middle water block (brick and water surface at the same level) or sit on top of a
 * middle water block (the pool is one block lower). Both are accepted. The pool must be exactly 3x3: the 12 blocks that
 * touch its sides must be solid (no water, no air), and its floor must be solid.
 */
public final class TotemRitual {
    private TotemRitual() { }

    public static boolean isBuilt(Level level, BlockPos totem) {
        BlockPos brick = totem.below();
        BlockState state = level.getBlockState(brick);
        if (!state.is(Blocks.STONE_BRICKS) && !state.is(Blocks.MOSSY_STONE_BRICKS)) return false;
        return pool(level, brick, false) || pool(level, brick.below(), true);
    }

    /** @param centre the middle of the pool's top layer; {@code centreIsWater} false when that block is the brick itself. */
    private static boolean pool(Level level, BlockPos centre, boolean centreIsWater) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos cell = centre.offset(dx, 0, dz);
                boolean middle = dx == 0 && dz == 0;
                if (!middle || centreIsWater) {
                    if (!waterSource(level, cell)) return false;
                }
                BlockPos floor = cell.below();
                if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) return false;
            }
        }
        for (int i = -1; i <= 1; i++) {
            if (!wall(level, centre.offset(i, 0, 2)) || !wall(level, centre.offset(i, 0, -2))
                    || !wall(level, centre.offset(2, 0, i)) || !wall(level, centre.offset(-2, 0, i))) return false;
        }
        return true;
    }

    private static boolean waterSource(Level level, BlockPos pos) {
        FluidState fluid = level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) && fluid.isSource();
    }

    private static boolean wall(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && level.getFluidState(pos).isEmpty();
    }
}
