package com.example.wolfwalkers.pack;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/** A thirsty wolf walks to nearby water and drinks. Tamed wolves only do it on their own when allowed (see WolfOrder). */
final class SeekWaterGoal extends Goal {
    private final Wolf wolf;
    @Nullable private BlockPos water, stand;
    private long cooldownUntil;
    private int running, drinkTicks;

    SeekWaterGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private int threshold() {
        if (!wolf.isTame()) return WolfNeeds.LOW;
        return switch (WolfOrder.of(wolf)) {
            case WANDER, RETURN -> WolfNeeds.LOW;
            case STAY -> -1;
            default -> WolfNeeds.CRITICAL;     // following wolves only break away when desperate
        };
    }

    @Override
    public boolean canUse() {
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil || wolf.isInWaterOrBubble() || wolf.getTarget() != null || wolf.isInSittingPose()) return false;
        if (WolfNeeds.thirst(wolf) >= threshold()) return false;
        cooldownUntil = now + 100;                       // searching costs a little: at most every 5 seconds
        Level level = wolf.level();
        for (int i = 0; i < 24; i++) {
            BlockPos p = wolf.blockPosition().offset(wolf.getRandom().nextInt(25) - 12,
                    wolf.getRandom().nextInt(9) - 4, wolf.getRandom().nextInt(25) - 12);
            if (!level.hasChunkAt(p) || !level.getFluidState(p).is(FluidTags.WATER)) continue;
            if (!level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos s = p.relative(d);
                if (level.getBlockState(s.below()).isFaceSturdy(level, s.below(), Direction.UP)
                        && level.getBlockState(s).getCollisionShape(level, s).isEmpty()
                        && level.getFluidState(s).isEmpty()) {
                    water = p;
                    stand = s;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void start() {
        running = 0;
        drinkTicks = 0;
        if (stand == null || !wolf.getNavigation().moveTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, 1.0D)) {
            stand = null;
        }
    }

    @Override
    public boolean canContinueToUse() {
        if (stand == null || water == null || wolf.getTarget() != null || ++running > 600) return false;
        if (threshold() < 0) return false;
        return WolfNeeds.thirst(wolf) < 95 && (drinkTicks > 0 || !wolf.getNavigation().isDone()
                || wolf.distanceToSqr(water.getX() + 0.5D, water.getY(), water.getZ() + 0.5D) < 6.0D);
    }

    @Override
    public void tick() {
        if (water == null || !(wolf.level() instanceof ServerLevel level)) return;
        if (wolf.distanceToSqr(water.getX() + 0.5D, water.getY(), water.getZ() + 0.5D) < 6.0D) {
            wolf.getNavigation().stop();
            wolf.getLookControl().setLookAt(water.getX() + 0.5D, water.getY(), water.getZ() + 0.5D);
            drinkTicks++;
            if (drinkTicks % 10 == 0) {
                WolfNeeds.addThirst(wolf, 12.0F);
                level.playSound(null, wolf.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.5F, 1.2F);
                level.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5D, water.getY() + 0.9D, water.getZ() + 0.5D,
                        4, 0.2D, 0.0D, 0.2D, 0.02D);
            }
        }
    }

    @Override
    public void stop() {
        wolf.getNavigation().stop();
        water = null;
        stand = null;
        cooldownUntil = wolf.level().getGameTime() + (WolfNeeds.thirst(wolf) >= 95 ? 200 : 100);
    }
}
