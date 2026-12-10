package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.pack.WolfPackData.Member;
import com.example.wolfwalkers.pack.WolfPackData.Pack;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Two modes. Light (deep = false): the wolf simply sits for a while where it is ("sentarse").
 * Deep (deep = true): when the pack rests, the wolf walks to a sheltered spot, near its companion if it has one,
 * and sits there until the rest is over ("descansar"). Each wolf decides by itself, with its own temperament,
 * whether it joins the pack's rest.
 */
final class PackRestGoal extends Goal {
    private final Wolf wolf;
    private final boolean deep;
    @Nullable private WolfPackData data;
    @Nullable private BlockPos spot;
    private long cooldownUntil;
    private long lastPeriod = -1;
    private boolean willRest;
    private boolean arrived;
    private int sitLeft;
    private int waiting;
    private boolean woken;

    PackRestGoal(Wolf wolf, boolean deep) {
        this.wolf = wolf;
        this.deep = deep;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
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
        return !wolf.isTame() && wolf.getTarget() == null && !wolf.isInWaterOrBubble() && wolf.hurtTime <= 0;
    }

    @Override
    public boolean canUse() {
        if (!calm() || wolf.isInSittingPose() || !wolf.onGround()) return false;
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil) return false;
        Pack pack = pack();
        if (pack == null || pack.owner != null) return false;
        WolfTraits traits = WolfTraits.of(wolf);
        boolean resting = pack.isResting(now);

        if (deep) {
            if (!resting) return false;
            if (pack.restUntil != lastPeriod) {               // decide once per rest period
                lastPeriod = pack.restUntil;
                willRest = wolf.getRandom().nextInt(100) < traits.restful + 30;
            }
            if (!willRest || wolf.getRandom().nextInt(reducedTickDelay(20)) != 0) return false;
            BlockPos anchor = pack.restSpot != null ? pack.restSpot : wolf.blockPosition();
            Member m = pack.members.get(wolf.getUUID());
            if (m != null && m.bond != null && m.bondValue >= 30) {   // rest beside the companion
                Wolf partner = pack.loaded.get(m.bond);
                if (partner != null && partner.isAlive()) anchor = partner.blockPosition();
            }
            spot = PackBrain.findRestSpot((ServerLevel) wolf.level(), anchor, wolf.getRandom());
            if (spot == null) {
                cooldownUntil = now + 200;
                return false;
            }
            sitLeft = Integer.MAX_VALUE;
            return true;
        }
        if (resting) return false;
        if (wolf.getRandom().nextInt(reducedTickDelay(1200 - traits.restful * 8)) != 0) return false;
        spot = null;
        sitLeft = 100 + wolf.getRandom().nextInt(160);
        return true;
    }

    @Override
    public void start() {
        arrived = spot == null;
        waiting = 0;
        woken = false;
        if (spot != null && !wolf.getNavigation().moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, 0.9D)) {
            spot = null;
            arrived = true;
        }
        if (arrived) sit();
    }

    private void sit() {
        arrived = true;
        wolf.getNavigation().stop();
        wolf.setInSittingPose(true);
    }

    @Override
    public boolean canContinueToUse() {
        if (woken || !calm()) return false;
        Pack pack = pack();
        if (pack == null || pack.owner != null) return false;
        if (deep) return pack.isResting(wolf.level().getGameTime());
        return sitLeft > 0;
    }

    @Override
    public void tick() {
        if (!arrived) {
            if (wolf.getNavigation().isDone() || spot == null
                    || wolf.distanceToSqr(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D) < 2.5D || ++waiting > 240) {
                sit();
            }
            return;
        }
        if (!deep) sitLeft--;
        // a sleeper wakes when somebody who is not one of its kind comes close (checked once per second)
        if (wolf.tickCount % 20 == 0) {
            Player near = wolf.level().getNearestPlayer(wolf, 3.5D);
            if (near != null && !near.isCrouching() && !ModEffects.isWolf(near)) {
                cooldownUntil = wolf.level().getGameTime() + 300;
                woken = true;
                lastPeriod = -1;
                willRest = false;
            }
        }
    }

    @Override
    public boolean isInterruptable() {
        return true;
    }

    @Override
    public void stop() {
        wolf.setInSittingPose(false);
        spot = null;
        cooldownUntil = Math.max(cooldownUntil, wolf.level().getGameTime() + (deep ? 100 : 300));
    }
}
