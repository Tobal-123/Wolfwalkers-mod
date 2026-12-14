package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.pack.WaterFinder.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * A thirsty wolf walks to water and drinks. A wolf that merely passes close to water and is a bit thirsty also takes
 * the chance, and so does one the Pack Staff has guided to water. While drinking it faces the water, lowers its head
 * and laps (head bobbing, little splashes and sounds). Tamed wolves only do it on their own when their order allows it.
 */
final class SeekWaterGoal extends Goal {
    private static final int DRINK_TICKS = 120;
    private final Wolf wolf;
    @Nullable private Spot spot;
    private long cooldownUntil;
    private int running, drinkTicks, retries;

    SeekWaterGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Search radius if the wolf should look for water now, or 0 if not. */
    private int searchRadius() {
        int thirst = WolfNeeds.thirst(wolf);
        if (WolfGuide.wants(wolf, WolfGuide.WATER, wolf.level().getGameTime())) return thirst < 95 ? 10 : 0;   // the staff showed the way
        if (!wolf.isTame()) {
            return thirst < WolfNeeds.LOW ? 16 : thirst < 65 ? 6 : 0;          // urgent: far; passing by: close
        }
        switch (WolfOrder.of(wolf)) {
            case WANDER, RETURN:
                return thirst < WolfNeeds.LOW ? 16 : thirst < 65 ? 6 : 0;
            case STAY:
                return 0;
            default: {                                                           // following its owner
                if (thirst < WolfNeeds.CRITICAL) return 16;
                var owner = wolf.getOwner();
                if (owner == null) return 0;
                double od = wolf.distanceToSqr(owner);
                if (thirst < 45 && od < 400.0D) return 10;       // thirsty: takes a detour if the owner is not far
                return thirst < 65 && od < 100.0D ? 6 : 0;       // a bit thirsty: drinks if water is right there
            }
        }
    }

    @Override
    public boolean canUse() {
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil || wolf.isInWaterOrBubble() || wolf.getTarget() != null || wolf.isInSittingPose()) return false;
        int radius = searchRadius();
        if (radius == 0) return false;
        cooldownUntil = now + (radius > 6 ? 100 : 200);          // a search costs a little: not more than every 5-10 s
        spot = WaterFinder.find(wolf, radius);
        // only go if there is a way there
        return spot != null && wolf.getNavigation().createPath(spot.stand(), 1) != null;
    }

    @Override
    public void start() {
        running = 0;
        drinkTicks = 0;
        retries = 0;
        if (spot != null) {
            BlockPos s = spot.stand();
            if (!wolf.getNavigation().moveTo(s.getX() + 0.5D, s.getY(), s.getZ() + 0.5D, 1.0D)) spot = null;
        }
    }

    private boolean atWater() {
        return spot != null && wolf.distanceToSqr(spot.stand().getX() + 0.5D, spot.stand().getY(), spot.stand().getZ() + 0.5D) < 6.25D;      // within 2.5 blocks of the shore spot
    }

    @Override
    public boolean canContinueToUse() {
        if (spot == null || wolf.getTarget() != null || ++running > 600) return false;
        if (searchRadius() == 0 && drinkTicks == 0) return false;
        if (drinkTicks > 0) return WolfNeeds.thirst(wolf) < 98 && drinkTicks < DRINK_TICKS;
        if (atWater() || !wolf.getNavigation().isDone()) return true;
        if (retries++ < 3 && spot != null) {                       // the path ended short of the shore: try again
            BlockPos s = spot.stand();
            return wolf.getNavigation().moveTo(s.getX() + 0.5D, s.getY(), s.getZ() + 0.5D, 1.0D);
        }
        return false;
    }

    @Override
    public void tick() {
        if (spot == null || !(wolf.level() instanceof ServerLevel level)) return;
        BlockPos water = spot.water();
        if (!atWater()) return;
        wolf.getNavigation().stop();
        drinkTicks++;
        // head animation: the look target moves down to the water and up again, so the head dips and laps
        boolean dip = (drinkTicks / 6) % 2 == 0;
        wolf.getLookControl().setLookAt(water.getX() + 0.5D, water.getY() + (dip ? 0.35D : 1.1D), water.getZ() + 0.5D, 40.0F, 90.0F);
        if (drinkTicks % 12 == 3) {                                  // one lap
            WolfNeeds.addThirst(wolf, 11.0F);
            level.playSound(null, wolf.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.35F,
                    1.3F + wolf.getRandom().nextFloat() * 0.3F);
            level.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5D, water.getY() + 0.95D, water.getZ() + 0.5D,
                    5, 0.15D, 0.0D, 0.15D, 0.02D);
        }
    }

    @Override
    public void stop() {
        if (spot != null && drinkTicks > 0) {
            WaterFinder.remember(wolf, spot.water());
            if (wolf.level() instanceof ServerLevel sl) com.example.wolfwalkers.totem.WolfBinding.snapshot(sl, wolf);   // totem sees the new thirst
        }
        wolf.getNavigation().stop();
        spot = null;
        cooldownUntil = wolf.level().getGameTime() + (WolfNeeds.thirst(wolf) >= 95 ? 300 : 100);
    }
}
