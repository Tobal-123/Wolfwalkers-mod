package com.example.wolfwalkers.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Two willing Wolfwalkers walk to each other and, if the village has a free bed, have a child (see
 * {@link WolfwalkerNpc#canBreedNow()}). The chance to look for a partner is small each tick, so the check is cheap.
 */
public class NpcBreedGoal extends Goal {
    private final WolfwalkerNpc npc;
    private WolfwalkerNpc partner;
    private int together;
    private int giveUp;

    public NpcBreedGoal(WolfwalkerNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!(npc.level() instanceof ServerLevel level)
                || npc.getRandom().nextInt(40) != 0
                || !npc.canBreedNow()) {
            return false;
        }

        List<WolfwalkerNpc> others = level.getEntitiesOfClass(
                WolfwalkerNpc.class,
                npc.getBoundingBox().inflate(10.0D),
                o -> o != npc && o.canBreedNow()
        );

        if (others.isEmpty() || !npc.hasRoomForChild(level)) {
            return false;
        }

        partner = others.stream()
                .min(Comparator.comparingDouble(npc::distanceToSqr))
                .orElse(null);

        return partner != null;
    }

    @Override
    public boolean canContinue() {
        return partner != null
                && partner.isAlive()
                && partner.canBreedNow()
                && npc.canBreedNow()
                && giveUp < 400;
    }

    @Override
    public void start() {
        together = 0;
        giveUp = 0;
    }

    @Override
    public void stop() {
        partner = null;
        npc.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (partner == null) {
            return;
        }

        giveUp++;

        npc.getLookControl().setLookAt(
                partner,
                10.0F,
                npc.getMaxHeadXRot()
        );

        if (npc.distanceToSqr(partner) > 4.0D) {
            if (giveUp % 10 == 0) {
                npc.getNavigation().moveTo(partner, 0.5D);
            }

            together = 0;
            return;
        }

        npc.getNavigation().stop();

        if (++together >= 60 && npc.level() instanceof ServerLevel level) {
            npc.haveChildWith(level, partner);
            partner = null;
        }
    }
}
