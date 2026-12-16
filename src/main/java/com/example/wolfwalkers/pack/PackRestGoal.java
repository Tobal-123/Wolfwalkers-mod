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
 * Two modes. Light (deep = false): the wolf simply sits for a while where it is ("sentarse"); tamed wolves told
 * to WANDER do this too. Deep (deep = true, wild wolves): when the pack rests, or when the wolf itself is exhausted,
 * it walks to a sheltered spot, near its companion if it has one, and sits there ("descansar").
 * Each wolf decides, with its own temperament, whether it joins the pack's rest.
 */
final class PackRestGoal extends Goal {
    private static final int TIRED = 25;
    private final Wolf wolf;
    private final boolean deep;
    @Nullable private WolfPackData data;
    @Nullable private BlockPos spot;
    private long cooldownUntil;
    private long lastPeriod = -1;
    private boolean willRest, arrived, woken;
    private int sitLeft, waiting;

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

    /** Wild wolves always; tamed ones only in light mode and only when told to WANDER. */
    private boolean mayAct() {
        if (!wolf.isTame()) return true;
        return !deep && WolfOrder.of(wolf) == WolfOrder.WANDER && !wolf.isOrderedToSit();
    }

    private boolean calm() {
        return mayAct() && wolf.getTarget() == null && !wolf.isInWaterOrBubble() && wolf.hurtTime <= 0;
    }

    private boolean exhausted() {
        return WolfNeeds.energy(wolf) < TIRED;
    }

    @Override
    public boolean canUse() {
        if (!calm() || wolf.isInSittingPose() || !wolf.onGround()) return false;
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil) return false;
        WolfTraits traits = WolfTraits.of(wolf);

        if (deep) {
            Pack pack = pack();
            if (pack == null || pack.owner != null) return false;
            boolean packRest = pack.isResting(now);
            boolean tired = exhausted();
            if (!packRest && !tired) return false;
            if (tired) {
                willRest = true;
            } else if (pack.restUntil != lastPeriod) {            // decide once per rest period
                lastPeriod = pack.restUntil;
                willRest = wolf.getRandom().nextInt(100) < traits.restful + 30;
            }
            if (!willRest || wolf.getRandom().nextInt(reducedTickDelay(20)) != 0) return false;
            BlockPos anchor = pack.restSpot != null && packRest ? pack.restSpot : wolf.blockPosition();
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
        if (!wolf.isTame()) {
            Pack pack = pack();
            if (pack != null && pack.isResting(now)) return false;   // the pack's rest is handled by the deep mode
        }
        int base = 1200 - traits.restful * 8;
        if (WolfNeeds.energy(wolf) < 50) base /= 3;                  // tired wolves sit down much more often
        if (wolf.getRandom().nextInt(reducedTickDelay(Math.max(40, base))) != 0) return false;
        spot = null;
        sitLeft = 100 + wolf.getRandom().nextInt(160);
        return true;
    }

    @Override
    public void start() {
        arrived = spot == null;
        woken = false;
        waiting = 0;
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
        if (deep) WolfSleep.set(wolf, true);              // the light mode is only sitting down
    }

    @Override
    public boolean canContinueToUse() {
        if (woken || !calm()) return false;
        if (deep) {
            Pack pack = pack();
            if (pack == null || pack.owner != null) return false;
            if (pack.isResting(wolf.level().getGameTime())) return true;
            return WolfNeeds.energy(wolf) < 70;                      // rested enough?
        }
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
        if (!wolf.isTame() && wolf.tickCount % 20 == 0) {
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
    public void stop() {
        if (deep) WolfSleep.set(wolf, false);
        if (!wolf.isOrderedToSit()) wolf.setInSittingPose(false);
        spot = null;
        cooldownUntil = Math.max(cooldownUntil, wolf.level().getGameTime() + (deep ? 100 : 300));
    }
}
