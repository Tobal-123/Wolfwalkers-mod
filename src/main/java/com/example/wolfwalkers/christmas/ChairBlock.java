package com.example.wolfwalkers.christmas;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** Silla o banco: clic derecho con la mano vacía para sentarse; agacharse para levantarse. */
public class ChairBlock extends FestiveBlock {
    public ChairBlock(Properties properties, double[] box) {
        super(properties, Kind.FLOOR, box, 0);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
                                 BlockHitResult hit) {
        if (!player.getItemInHand(hand).isEmpty() || player.isPassenger() || player.isShiftKeyDown()
                || player.distanceToSqr(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D) > 9.0D) {
            return InteractionResult.PASS;
        }
        if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) return InteractionResult.PASS;   // ocupada
        if (!level.isClientSide) {
            SeatEntity seat = ChristmasContent.SEAT.get().create(level);
            if (seat == null) return InteractionResult.PASS;
            seat.setPos(pos.getX() + 0.5D, pos.getY() + 0.25D, pos.getZ() + 0.5D);
            level.addFreshEntity(seat);
            player.startRiding(seat);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
