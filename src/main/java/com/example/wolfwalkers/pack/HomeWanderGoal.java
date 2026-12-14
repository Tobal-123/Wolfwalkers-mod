package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.totem.PackTotemBlock;
import com.example.wolfwalkers.totem.WolfBinding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Tamed wolves told to WANDER roam around their home; wolves told to RETURN walk back to it first.
 *
 * For a wolf bound to a Totem of Wisdom the home IS the totem, in all three dimensions: it does not matter whether it
 * stands in a cave, under the ground or up a hill. The way back works in stages:
 *  - close by (16 blocks) it walks to a free spot right next to the totem;
 *  - far away it walks in legs of about 14 blocks aimed at the totem (a path finder only sees ~16 blocks, so a single
 *    "go there" would fail), choosing legs that are really walkable, up or down;
 *  - if it makes no progress for a few legs (walled in, a cliff, a shaft...) and the totem's chunk is loaded, it
 *    appears next to the totem, like a vanilla wolf that teleports to its owner.
 * A wolf whose totem was broken is freed from it.
 */
final class HomeWanderGoal extends Goal {
    private static final int RADIUS = 12;              // roaming radius around home, in 3D
    private static final double ARRIVED_HORIZONTAL = 3.5D;
    private static final double ARRIVED_VERTICAL = 3.0D;
    private static final int STUCK_LEGS = 4;

    private final Wolf wolf;
    @Nullable private Vec3 goal;
    private long cooldownUntil;
    private int running;
    private boolean returning;
    private int stuckLegs;
    private double bestDistance = Double.MAX_VALUE;
    private long lastLegAt;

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
        if (!stillBound(home)) return false;

        double dx = wolf.getX() - (home.getX() + 0.5D), dz = wolf.getZ() - (home.getZ() + 0.5D);
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        double vertical = Math.abs(wolf.getY() - home.getY());
        boolean arrived = horizontal < ARRIVED_HORIZONTAL && vertical <= ARRIVED_VERTICAL;

        if (WolfOrder.of(wolf) == WolfOrder.RETURN) {
            if (arrived) {                                    // arrived: from now on it lives there
                WolfOrder.set(wolf, WolfOrder.WANDER);
                resetProgress();
                return false;
            }
            returning = true;
            return planLeg(home, now);
        }
        if (horizontal > RADIUS + 4 || vertical > 8.0D) {      // strayed too far, or onto another level: back to the totem
            returning = true;
            return planLeg(home, now);
        }
        returning = false;
        resetProgress();
        if (wolf.getRandom().nextInt(reducedTickDelay(60)) != 0) return false;
        Vec3 pos = DefaultRandomPos.getPos(wolf, 8, 4);
        if (pos == null || pos.distanceToSqr(Vec3.atCenterOf(home)) > RADIUS * RADIUS) return false;
        goal = pos;
        return true;
    }

    /** A wolf whose totem is gone (broken) is no longer bound to anything. */
    private boolean stillBound(BlockPos home) {
        if (WolfBinding.totemOf(wolf) == null || !(wolf.level() instanceof ServerLevel level) || !level.isLoaded(home)) return true;
        if (level.getBlockState(home).getBlock() instanceof PackTotemBlock) return true;
        WolfBinding.unbind(level, wolf);
        return false;
    }

    private void resetProgress() {
        stuckLegs = 0;
        bestDistance = Double.MAX_VALUE;
    }

    /** Chooses the next leg of the way home (or gives up and appears next to the totem). */
    private boolean planLeg(BlockPos home, long now) {
        if (now - lastLegAt > 400L) resetProgress();       // a new trip: forget the old one
        lastLegAt = now;
        Vec3 homeCenter = Vec3.atBottomCenterOf(home);
        double distance = wolf.position().distanceTo(Vec3.atCenterOf(home));
        if (distance < bestDistance - 1.0D) {
            bestDistance = distance;
            stuckLegs = 0;
        } else {
            stuckLegs++;
        }
        if (stuckLegs >= STUCK_LEGS && appearAtHome(home)) return false;

        boolean loaded = wolf.level().isLoaded(home);
        if (distance <= 16.0D && loaded) {
            goal = Vec3.atBottomCenterOf(WolfBinding.standSpot(wolf.level(), home));
        } else {
            Vec3 leg = DefaultRandomPos.getPosTowards(wolf, 14, 7, homeCenter, Math.PI / 2.0D);
            goal = leg != null ? leg : homeCenter;
        }
        return true;
    }

    private boolean appearAtHome(BlockPos home) {
        if (!(wolf.level() instanceof ServerLevel level) || !level.isLoaded(home)) return false;
        BlockPos spot = WolfBinding.standSpot(level, home);
        wolf.getNavigation().stop();
        wolf.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, wolf.getYRot(), wolf.getXRot());
        level.sendParticles(ParticleTypes.END_ROD, wolf.getX(), wolf.getY() + 0.5D, wolf.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.02D);
        resetProgress();
        return true;
    }

    @Override
    public void start() {
        running = 0;
        if (goal == null || !wolf.getNavigation().moveTo(goal.x, goal.y, goal.z, returning ? 1.15D : 0.9D)) {
            if (returning) stuckLegs++;
            cooldownUntil = wolf.level().getGameTime() + (returning ? 20 : 100);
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
        // on the way home the next leg starts almost at once; roaming wolves rest between walks
        cooldownUntil = wolf.level().getGameTime() + (returning ? 10 : 60 + wolf.getRandom().nextInt(140));
    }
}
