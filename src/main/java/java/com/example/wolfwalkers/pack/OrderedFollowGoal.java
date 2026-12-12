package com.example.wolfwalkers.pack;

import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;

/** Vanilla "follow the owner", but only while the wolf's order is FOLLOW or PROTECT. */
final class OrderedFollowGoal extends FollowOwnerGoal {
    private final net.minecraft.world.entity.animal.Wolf wolf;

    OrderedFollowGoal(net.minecraft.world.entity.animal.Wolf wolf) {
        super(wolf, 1.0D, 10.0F, 2.0F, false);
        this.wolf = wolf;
    }

    private boolean follows() {
        WolfOrder o = WolfOrder.of(wolf);
        return o == WolfOrder.FOLLOW || o == WolfOrder.PROTECT;
    }

    @Override
    public boolean canUse() {
        return follows() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return follows() && super.canContinueToUse();
    }
}
