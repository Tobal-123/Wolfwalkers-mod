package com.example.wolfwalkers.entity;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The wolfwalkers' idle stroll, with a sense of when to go in or out of a house. Plain strolling picks a spot at
 * random, and since opening a door costs nothing, every few seconds the random spot was on the other side of a wall:
 * in and out, in and out. Now a walk that would go through a door is a decision the villager takes now and then, not a
 * dice roll every time:
 *  - after one such trip it will not choose another for a minute to four minutes (at random, different for each);
 *  - in between it keeps to its own side: it tries a few spots and takes the first one that does not need a door
 *    (or says nothing this time and tries again later, like the plain stroll does when it finds no spot).
 * Walks that something else asks for (going back to its home area, running away, a fight, a trade) do not go through
 * this goal: those are never held back, and the door goal opens whatever door they need.
 */
public class NpcStrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int MIN_GAP = 1200;      // ticks between trips through a door: one minute...
    private static final int MAX_GAP = 4800;      // ...to four
    private static final int TRIES = 3;

    private long nextDoorTrip = 0L;

    public NpcStrollGoal(PathfinderMob mob, double speed) {
        super(mob, speed);
    }

    @Nullable
    @Override
    protected Vec3 getPosition() {
        Level level = this.mob.level();
        long now = level.getGameTime();
        if (this.nextDoorTrip == 0L) {            // the first trip is also at a random moment, not for everybody at once
            this.nextDoorTrip = now + this.mob.getRandom().nextInt(MAX_GAP);
        }
        for (int i = 0; i < TRIES; i++) {
            Vec3 target = super.getPosition();
            if (target == null) continue;
            if (!NpcDoorGoal.doorBetween(level, this.mob.position(), target)) return target;
            if (now >= this.nextDoorTrip) {
                this.nextDoorTrip = now + MIN_GAP + this.mob.getRandom().nextInt(MAX_GAP - MIN_GAP);
                return target;
            }
        }
        return null;
    }
}
