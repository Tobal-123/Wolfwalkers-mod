package com.example.wolfwalkers.pack;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * A gravely wounded wolf puts survival first: it drops its fight, runs away from whoever hurt it, then sits
 * and recovers (the needs pass heals a sitting wolf faster) until it is back above 60% health.
 */
final class RecoverGoal extends Goal {
    private final Wolf wolf;
    private long cooldownUntil;
    private int running, fleeTicks;

    RecoverGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    private boolean ordersAllow() {
        return !wolf.isTame() || (!wolf.isOrderedToSit() && WolfOrder.of(wolf) != WolfOrder.STAY);
    }

    @Override
    public boolean canUse() {
        if (!ordersAllow() || wolf.level().getGameTime() < cooldownUntil) return false;
        return WolfNeeds.healthShare(wolf) <= WolfNeeds.WOUNDED;
    }

    @Override
    public void start() {
        running = 0;
        fleeTicks = 0;
        wolf.setTarget(null);
        LivingEntity attacker = wolf.getLastHurtByMob();
        if (attacker != null && attacker.isAlive()) {
            Vec3 away = DefaultRandomPos.getPosAway(wolf, 14, 6, attacker.position());
            if (away != null && wolf.getNavigation().moveTo(away.x, away.y, away.z, 1.4D)) {
                fleeTicks = 120;
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return ordersAllow() && ++running < 1200 && WolfNeeds.healthShare(wolf) < 0.6F;
    }

    @Override
    public void tick() {
        if (wolf.getTarget() != null) wolf.setTarget(null);
        if (fleeTicks > 0) {
            fleeTicks--;
            if (wolf.getNavigation().isDone()) fleeTicks = 0;
            if (fleeTicks == 0) {
                wolf.getNavigation().stop();
                wolf.setInSittingPose(true);
            }
        } else if (!wolf.isInSittingPose()) {
            wolf.setInSittingPose(true);
        }
    }

    @Override
    public void stop() {
        if (!wolf.isOrderedToSit()) wolf.setInSittingPose(false);
        cooldownUntil = wolf.level().getGameTime() + 600;
    }
}
