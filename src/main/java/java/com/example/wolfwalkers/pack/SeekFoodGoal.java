package com.example.wolfwalkers.pack;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * A hungry wolf looks for meat lying on the ground; if there is none, a wild wolf hunts small prey
 * (the kill itself is rewarded in PackEvents). Tamed wolves only act on their own when allowed (see WolfOrder).
 */
final class SeekFoodGoal extends Goal {
    private final Wolf wolf;
    @Nullable private ItemEntity food;
    private long cooldownUntil;
    private int running;

    SeekFoodGoal(Wolf wolf) {
        this.wolf = wolf;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean guided() {
        return WolfGuide.wants(wolf, WolfGuide.FOOD, wolf.level().getGameTime());
    }

    private int threshold() {
        if (guided()) return 95;                          // the staff showed where the food is
        if (!wolf.isTame()) return WolfNeeds.LOW;
        return switch (WolfOrder.of(wolf)) {
            case WANDER, RETURN -> 25;
            case STAY -> -1;
            default -> WolfNeeds.CRITICAL;
        };
    }

    @Override
    public boolean canUse() {
        long now = wolf.level().getGameTime();
        if (now < cooldownUntil || wolf.getTarget() != null || wolf.isInSittingPose()) return false;
        if (WolfNeeds.hunger(wolf) >= threshold()) return false;
        cooldownUntil = now + 200;                         // one search every 10 seconds at most
        List<ItemEntity> items = wolf.level().getEntitiesOfClass(ItemEntity.class,
                wolf.getBoundingBox().inflate(12.0D, 4.0D, 12.0D), e -> e.isAlive() && wolf.isFood(e.getItem()));
        if (!items.isEmpty()) {
            food = items.stream().min(Comparator.comparingDouble(wolf::distanceToSqr)).orElse(null);
            return food != null;
        }
        if (!wolf.isTame() || guided()) {                  // no leftovers: hunt
            List<Animal> prey = wolf.level().getEntitiesOfClass(Animal.class, wolf.getBoundingBox().inflate(16.0D, 4.0D, 16.0D),
                    a -> a.isAlive() && (a instanceof Sheep || a instanceof Rabbit || a instanceof Chicken
                            || (guided() && (a instanceof net.minecraft.world.entity.animal.Pig || a instanceof net.minecraft.world.entity.animal.Cow))));
            prey.stream().min(Comparator.comparingDouble(wolf::distanceToSqr)).ifPresent(wolf::setTarget);
        }
        return false;
    }

    @Override
    public void start() {
        running = 0;
        if (food != null) wolf.getNavigation().moveTo(food, 1.1D);
    }

    @Override
    public boolean canContinueToUse() {
        return food != null && food.isAlive() && wolf.getTarget() == null && ++running < 300;
    }

    @Override
    public void tick() {
        if (food == null) return;
        if (running % 10 == 0) wolf.getNavigation().moveTo(food, 1.1D);
        wolf.getLookControl().setLookAt(food, 30.0F, 30.0F);
        if (wolf.distanceToSqr(food) < 2.25D) eat();
    }

    private void eat() {
        ItemStack stack = food.getItem();
        FoodProperties props = stack.getFoodProperties(wolf);
        int nutrition = props == null ? 2 : props.getNutrition();
        WolfNeeds.addHunger(wolf, nutrition * 5.0F);
        wolf.heal(nutrition);
        stack.shrink(1);
        if (stack.isEmpty()) food.discard(); else food.setItem(stack);
        if (wolf.level() instanceof ServerLevel level) {
            level.playSound(null, wolf.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        food = null;
    }

    @Override
    public void stop() {
        wolf.getNavigation().stop();
        food = null;
    }
}
