package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** Tamed wolves told to WANDER roam around their home; wolves told to RETURN walk back to it first. */
final class HomeWanderGoal extends Goal {
    private static final int RADIUS = 12;
    private final Wolf wolf;
    @Nullable private Vec3 goal;
    private long cooldownUntil;
    private int running;
    private boolean returning;

    HomeWanderGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean mine() {
        if (!wolf.isTame() || wolf.isOrderedToSit() || wolf.isInSittingPose() || wolf.getTarget() != null) return false;
        WolfOrder o = WolfOrder.of(wolf);
        return o == WolfOrder.WANDER || o == WolfOrder.RETURN;
    }

    @Override
    public boolean canUse() {
        if (!mine()) return false;
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil) return false;
        BlockPos home = WolfOrder.home(wolf);
        if (home == null) {
            WolfOrder.setHome(wolf, wolf.blockPosition());
            home = wolf.blockPosition();
        }
        double dist = Math.sqrt(wolf.blockPosition().distSqr(home));
        if (WolfOrder.of(wolf) == WolfOrder.RETURN) {
            if (dist < 4) {                                   // arrived: from now on it lives there
                WolfOrder.set(wolf, WolfOrder.WANDER);
                return false;
            }
            returning = true;
            goal = Vec3.atBottomCenterOf(home);
            return true;
        }
        returning = dist > RADIUS + 4;
        if (returning) {
            goal = Vec3.atBottomCenterOf(home);
            return true;
        }
        if (wolf.getRandom().nextInt(reducedTickDelay(60)) != 0) return false;
        Vec3 pos = DefaultRandomPos.getPos(wolf, 8, 4);
        if (pos == null || pos.distanceToSqr(Vec3.atCenterOf(home)) > RADIUS * RADIUS) return false;
        goal = pos;
        return true;
    }

    @Override
    public void start() {
        running = 0;
        if (goal == null || !wolf.getNavigation().moveTo(goal.x, goal.y, goal.z, returning ? 1.15D : 0.9D)) {
            cooldownUntil = wolf.level().getGameTime() + 100;
            goal = null;
        }
    }

    @Override
    public boolean canContinueToUse() {
        return goal != null && mine() && !wolf.getNavigation().isDone() && ++running < 400;
    }

    @Override
    public void stop() {
        wolf.getNavigation().stop();
        goal = null;
        cooldownUntil = wolf.level().getGameTime() + 60 + wolf.getRandom().nextInt(140);
    }
}
