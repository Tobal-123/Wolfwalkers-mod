package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** Follows the guidance of the Pack Staff: walks (in stretches of up to 12 blocks, so far places work too) to the place it was sent to. */
final class GuidedGoal extends Goal {
    private final Wolf wolf;
    @Nullable private BlockPos target;
    private int running;

    GuidedGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean free() {
        return wolf.isTame() && !wolf.isOrderedToSit() && !wolf.isInSittingPose() && wolf.getTarget() == null
                && WolfOrder.of(wolf) != WolfOrder.STAY && !WolfNeeds.isWounded(wolf);
    }

    @Override
    public boolean canUse() {
        if (!free()) return false;
        target = WolfGuide.target(wolf, wolf.level().getGameTime());
        return target != null;
    }

    @Override
    public void start() {
        running = 0;
    }

    private boolean arrived() {
        return target != null && wolf.distanceToSqr(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D) < 25.0D;
    }

    @Override
    public boolean canContinueToUse() {
        if (!free() || ++running > 900) return false;
        target = WolfGuide.target(wolf, wolf.level().getGameTime());
        return target != null;
    }

    @Override
    public void tick() {
        if (target == null) return;
        if (arrived()) {
            WolfGuide.arrived(wolf, wolf.level().getGameTime());
            target = null;
            return;
        }
        if (wolf.getNavigation().isDone() || running % 40 == 0) {
            BlockPos step = waypoint(target);
            if (step != null) wolf.getNavigation().moveTo(step.getX() + 0.5D, step.getY(), step.getZ() + 0.5D, 1.15D);
        }
    }

    @Nullable
    private BlockPos waypoint(BlockPos to) {
        double dx = to.getX() - wolf.getX(), dz = to.getZ() - wolf.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist <= 12.0D) return to;
        BlockPos flat = new BlockPos((int) (wolf.getX() + dx / dist * 12.0D), wolf.getBlockY(), (int) (wolf.getZ() + dz / dist * 12.0D));
        if (!wolf.level().hasChunkAt(flat)) return null;
        return wolf.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, flat);
    }

    @Override
    public void stop() {
        wolf.getNavigation().stop();
        target = null;
    }
}
