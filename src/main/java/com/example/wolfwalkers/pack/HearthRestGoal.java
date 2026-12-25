package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.christmas.ChristmasContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.EnumSet;

/**
 * Al caer la tarde, un lobo tranquilo se acerca al leño o a la hoguera y se tumba a su lado; a veces prefiere
 * olfatear el pesebre o el reyezuelo. Solo lobos salvajes, o propios a los que se les mandó deambular.
 */
public final class HearthRestGoal extends Goal {
    private final Wolf wolf;
    private BlockPos spot;
    private boolean lie, arrived;
    private int left;
    private long nextSearch;

    public HearthRestGoal(Wolf wolf) {
        this.wolf = wolf;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    private boolean calm() {
        boolean free = !wolf.isTame() || (WolfOrder.of(wolf) == WolfOrder.WANDER && !wolf.isOrderedToSit());
        return free && wolf.getTarget() == null && wolf.hurtTime <= 0 && !wolf.isInWaterOrBubble();
    }

    @Override
    public boolean canUse() {
        if (!(wolf.level() instanceof ServerLevel level)) return false;
        long now = level.getGameTime();
        if (now < nextSearch) return false;
        nextSearch = now + 200 + wolf.getRandom().nextInt(200);    // la búsqueda de bloques es esporádica
        long time = level.getDayTime() % 24000L;
        if (time < 11500L || !calm() || wolf.isInSittingPose()) return false;
        lie = wolf.getRandom().nextInt(4) != 0;
        BlockPos found = BlockPos.findClosestMatch(wolf.blockPosition(), 10, 3, p -> wanted(level.getBlockState(p))).orElse(null);
        if (found == null) return false;
        spot = found;
        return true;
    }

    private boolean wanted(BlockState state) {
        if (lie) return state.is(ChristmasContent.YULE_LOG.get()) || state.is(Blocks.CAMPFIRE);
        return state.is(ChristmasContent.CRIB.get()) || state.is(ChristmasContent.WOODEN_WREN.get());
    }

    @Override
    public void start() {
        arrived = false;
        left = lie ? 600 : 80;
        // un bloque al lado, nunca encima del fuego
        int dx = wolf.getRandom().nextBoolean() ? 2 : -2;
        wolf.getNavigation().moveTo(spot.getX() + 0.5D + dx, spot.getY(), spot.getZ() + 0.5D, 0.8D);
    }

    @Override
    public boolean canContinueToUse() {
        return left > 0 && calm();
    }

    @Override
    public void tick() {
        left--;
        if (!arrived && (wolf.getNavigation().isDone() || wolf.distanceToSqr(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D) < 6.0D)) {
            arrived = true;
            wolf.getNavigation().stop();
            if (lie) {
                wolf.setInSittingPose(true);
                WolfSleep.set(wolf, true);
            }
        }
        if (arrived) wolf.getLookControl().setLookAt(spot.getX() + 0.5D, spot.getY() + 0.3D, spot.getZ() + 0.5D);
    }

    @Override
    public void stop() {
        WolfSleep.set(wolf, false);
        if (!wolf.isOrderedToSit()) wolf.setInSittingPose(false);
        nextSearch = wolf.level().getGameTime() + 1200;
    }
}
