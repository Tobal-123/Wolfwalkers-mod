package com.example.wolfwalkers.hunter;

import com.example.wolfwalkers.village.VillagerOpinions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * What the ordinary villagers around a spot think of wolves, which is also what they think of the hunters: the same
 * opinion (-2 hostile ... +2 devoted, see {@link VillagerOpinions}) decides who cheers a hunting party and who
 * warns the wolves it is coming. Scenery and raiders never count.
 */
public final class HunterSentiment {
    public static final double RADIUS = 24.0D;
    private static final int MIN_VOTERS = 2;

    private HunterSentiment() { }

    public static List<Villager> villagersAround(ServerLevel level, BlockPos pos, double radius) {
        AABB box = new AABB(pos).inflate(radius, radius / 2.0D, radius);
        return level.getEntitiesOfClass(Villager.class, box,
                v -> v.isAlive() && !v.isBaby() && !VillagerOpinions.isDecoration(v));
    }

    /**
     * -1 (they all side with the hunters) .. +1 (they all side with the wolves); 0 when there are too few neighbours to
     * tell. Plain average of the opinions, scaled to the opinion range.
     */
    public static float around(ServerLevel level, BlockPos pos) {
        return of(villagersAround(level, pos, RADIUS));
    }

    public static float of(List<Villager> villagers) {
        if (villagers.size() < MIN_VOTERS) return 0.0F;
        int sum = 0;
        for (Villager v : villagers) sum += VillagerOpinions.opinionOf(v);
        return sum / (float) (villagers.size() * VillagerOpinions.MAX);
    }

    /** Hunters find wolves easier where the neighbours point them out, and harder where the neighbours hide them. */
    public static double detectMultiplier(float sentiment) {
        return sentiment < 0.0F ? 1.0D + (-sentiment) * 0.5D : Math.max(0.4D, 1.0D - sentiment * 0.6D);
    }

    /** Standing a player gains (+) or loses (-) for killing a hunter, going by what the neighbours think of them. */
    public static int killStanding(float sentiment) {
        return Math.max(-3, Math.min(3, Math.round(sentiment * 3.0F)));
    }
}
