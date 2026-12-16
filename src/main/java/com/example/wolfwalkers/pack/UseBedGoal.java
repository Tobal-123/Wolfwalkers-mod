package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * A tired wolf looks for a free straw bed nearby, walks to it, lies down (sits) and recovers energy and a bit of health
 * much faster than anywhere else. One scan of the surroundings per attempt, and only for tired wolves.
 * Wild wolves use beds on their own; tamed ones only when they are told to WANDER or RETURN.
 */
final class UseBedGoal extends Goal {
    private static final int RADIUS = 12;
    private final Wolf wolf;
    @Nullable private WolfPackData data;
    @Nullable private BlockPos bed;
    private long cooldownUntil;
    private int running;
    private boolean lying, woken;

    UseBedGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    private boolean mayAct() {
        if (!wolf.isTame()) return true;
        return WolfOrder.autonomous(wolf) && !wolf.isOrderedToSit();
    }

    private boolean tired() {
        int e = WolfNeeds.energy(wolf);
        return e < 40 || (wolf.level().isNight() && e < 65);
    }

    private WolfPackData data() {
        if (data == null) data = WolfPackData.get((ServerLevel) wolf.level());
        return data;
    }

    @Override
    public boolean canUse() {
        if (!(wolf.level() instanceof ServerLevel level)) return false;
        long now = level.getGameTime();
        if (now < cooldownUntil || !mayAct() || wolf.getTarget() != null || wolf.isInSittingPose() || wolf.isInWaterOrBubble()
                || wolf.hurtTime > 0 || !tired()) return false;
        cooldownUntil = now + 200;                                   // a scan at most every 10 seconds
        bed = findBed(level, now);
        if (bed == null || wolf.getNavigation().createPath(bed, 1) == null) { bed = null; return false; }
        data().claimBed(bed, wolf.getUUID(), now + 400);
        return true;
    }

    /** The nearest bed that no other wolf has taken. */
    @Nullable
    private BlockPos findBed(ServerLevel level, long now) {
        BlockPos origin = wolf.blockPosition();
        BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(-RADIUS, -3, -RADIUS), origin.offset(RADIUS, 3, RADIUS))) {
            if (!level.hasChunkAt(p) || !level.getBlockState(p).is(ModBlocks.STRAW_BED.get())) continue;
            UUID claimed = data().bedClaimant(p, now);
            if (claimed != null && !claimed.equals(wolf.getUUID())) continue;
            double d = p.distSqr(origin);
            if (d < bestD) { bestD = d; best = p.immutable(); }
        }
        return best;
    }

    @Override
    public void start() {
        running = 0;
        lying = false;
        woken = false;
        if (bed != null && !wolf.getNavigation().moveTo(bed.getX() + 0.5D, bed.getY() + 0.3D, bed.getZ() + 0.5D, 1.0D)) bed = null;
    }

    @Override
    public boolean canContinueToUse() {
        if (bed == null || woken || !mayAct() || wolf.getTarget() != null || wolf.hurtTime > 0 || ++running > 1800) return false;
        if (!wolf.level().getBlockState(bed).is(ModBlocks.STRAW_BED.get())) return false;      // the bed was removed
        return !lying || WolfNeeds.energy(wolf) < 96;
    }

    @Override
    public void tick() {
        if (bed == null || !(wolf.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        double d = wolf.distanceToSqr(bed.getX() + 0.5D, bed.getY(), bed.getZ() + 0.5D);
        if (!lying) {
            if (d < 1.6D || (wolf.getNavigation().isDone() && d < 6.0D) || running > 400) {
                lying = true;
                wolf.getNavigation().stop();
                wolf.setInSittingPose(true);
                WolfSleep.set(wolf, true);
            }
            return;
        }
        if (now % 20 == 0) {
            data().claimBed(bed, wolf.getUUID(), now + 400);          // keeps its bed while it sleeps
            WolfNeeds.addEnergy(wolf, 1.8F);                          // about 40 s from empty to rested
            if (wolf.getHealth() < wolf.getMaxHealth()) wolf.heal(0.5F);
            Player near = level.getNearestPlayer(wolf, 3.0D);          // a wild wolf wakes up when a stranger comes close
            if (!wolf.isTame() && near != null && !near.isCrouching() && !com.example.wolfwalkers.registry.ModEffects.isWolf(near)) woken = true;
        }
    }

    @Override
    public void stop() {
        WolfSleep.set(wolf, false);
        if (!wolf.isOrderedToSit()) wolf.setInSittingPose(false);
        if (bed != null) data().releaseBed(bed, wolf.getUUID());
        bed = null;
        cooldownUntil = Math.max(cooldownUntil, wolf.level().getGameTime() + 300);
    }
}
