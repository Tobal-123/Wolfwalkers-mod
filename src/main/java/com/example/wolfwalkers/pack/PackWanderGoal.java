package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.pack.WolfPackData.Pack;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** Wild wolves roam their territory with the pack, answer calls and follow their companion. */
final class PackWanderGoal extends Goal {
    private final Wolf wolf;
    @Nullable private WolfPackData data;
    @Nullable private BlockPos goal;
    private long cooldownUntil;
    private int running;

    PackWanderGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Nullable
    private Pack pack() {
        if (data == null) {
            if (!(wolf.level() instanceof ServerLevel level)) return null;
            data = WolfPackData.get(level);
        }
        return data.packOf(wolf.getUUID());
    }

    private boolean calm() {
        return !wolf.isTame() && wolf.getTarget() == null && !wolf.isInSittingPose() && !wolf.isInWaterOrBubble()
                && wolf.hurtTime <= 0;
    }

    @Override
    public boolean canUse() {
        if (!calm()) return false;
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil) return false;
        Pack pack = pack();
        if (pack == null || pack.owner != null || pack.isResting(now)) return false;
        BlockPos target = PackBrain.wanderTarget(wolf, pack, now);
        if (target == null) return false;
        if (wolf.distanceToSqr(target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D) < 16.0D) return false;
        this.goal = target;
        return true;
    }

    @Override
    public void start() {
        running = 0;
        if (goal != null && !wolf.getNavigation().moveTo(goal.getX() + 0.5D, goal.getY(), goal.getZ() + 0.5D, 1.0D)) {
            cooldownUntil = wolf.level().getGameTime() + 100;
            goal = null;
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (goal == null || !calm() || wolf.getNavigation().isDone() || ++running > 400) return false;
        Pack pack = pack();
        return pack != null && !pack.isResting(wolf.level().getGameTime());
    }

    @Override
    public void stop() {
        wolf.getNavigation().stop();
        goal = null;
        cooldownUntil = wolf.level().getGameTime() + 40 + wolf.getRandom().nextInt(60);
    }
}
