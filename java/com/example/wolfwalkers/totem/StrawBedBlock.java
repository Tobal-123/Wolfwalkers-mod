package com.example.wolfwalkers.totem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A bed of straw for wolves: a tired wolf finds one nearby, lies down in it and recovers its energy much faster. */
public class StrawBedBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 5, 16);

    public StrawBedBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }
}
