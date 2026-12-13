package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.village.VillagerOpinions.Preacher;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What a village as a whole thinks of wolfwalkers, as a percentage: how far its neighbours have been led towards
 * "they are not evil" (compassion) or towards following whoever preaches hatred.
 *
 * Every ordinary villager counts with its opinion (-2 hostile ... +2 devoted, see {@link VillagerOpinions}): hostile
 * counts 0, wary 25, doubtful 50, friendly 75 and devoted 100 per cent of a vote for compassion, and the rest of the
 * vote goes to hatred. Preachers do not count (their opinion never changes: they are the ones doing the leading).
 *
 * Near any preacher the player sees this as a boss bar at the top of the screen (one per player, refreshed every
 * three seconds, removed when the player walks away). The conversation screen shows the same bar.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillageMood {
    /** How many villagers a verdict needs: one opinion is not "a village". */
    public static final int MIN_VOTERS = 2;
    private static final double RADIUS = 32.0D;
    private static final double PREACHER_RANGE = 20.0D;

    /** voters = villagers counted; lovePct = share (0..100) that is not against the wolfwalkers. */
    public record Mood(int voters, int lovePct) {
        public int hatePct() { return 100 - lovePct; }
        public boolean known() { return voters >= MIN_VOTERS; }
    }

    private static final Map<UUID, ServerBossEvent> BARS = new HashMap<>();

    private VillageMood() { }

    private static boolean voter(Villager v) {
        return v.isAlive() && !v.isBaby() && !VillagerOpinions.isDecoration(v);
    }

    /** The mood of the villagers around a point. */
    public static Mood around(ServerLevel level, Vec3 center) {
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class,
                new AABB(center, center).inflate(RADIUS, 16.0D, RADIUS), VillageMood::voter);
        return of(villagers);
    }

    public static Mood of(List<Villager> villagers) {
        int voters = 0, points = 0;
        for (Villager v : villagers) {
            if (!voter(v) || VillagerOpinions.preacherOf(v) != Preacher.NONE) continue;
            voters++;
            points += (VillagerOpinions.opinionOf(v) - VillagerOpinions.MIN) * 25;   // 0, 25, 50, 75, 100
        }
        return new Mood(voters, voters == 0 ? 50 : Math.round(points / (float) voters));
    }

    // ---------------------------------------------------------------- the bar
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 60 != 29) return;
        ServerBossEvent bar = BARS.get(player.getUUID());
        if (player.isSpectator()) {
            hide(player, bar);
            return;
        }
        ServerLevel level = player.serverLevel();
        List<Villager> near = level.getEntitiesOfClass(Villager.class,
                player.getBoundingBox().inflate(RADIUS, 16.0D, RADIUS), VillageMood::voter);
        boolean preacherNear = false;
        for (Villager v : near) {
            if (VillagerOpinions.preacherOf(v) != Preacher.NONE && v.distanceToSqr(player) <= PREACHER_RANGE * PREACHER_RANGE) {
                preacherNear = true;
                break;
            }
        }
        Mood mood = of(near);
        if (!preacherNear || !mood.known()) {
            hide(player, bar);
            return;
        }
        if (bar == null) {
            bar = new ServerBossEvent(Lang.tr("bossbar.wolfwalkers.mood", mood.lovePct(), mood.hatePct()),
                    BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10);
            BARS.put(player.getUUID(), bar);
        }
        bar.setName(Lang.tr("bossbar.wolfwalkers.mood", mood.lovePct(), mood.hatePct()));
        bar.setProgress(mood.lovePct() / 100.0F);
        bar.setColor(mood.lovePct() >= 50 ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.RED);
        bar.addPlayer(player);
    }

    private static void hide(ServerPlayer player, ServerBossEvent bar) {
        if (bar == null) return;
        bar.removePlayer(player);
        BARS.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ServerBossEvent bar = BARS.remove(event.getEntity().getUUID());
        if (bar != null) bar.removeAllPlayers();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        BARS.clear();   // a single-player session that loads another world must not inherit these
    }
}
