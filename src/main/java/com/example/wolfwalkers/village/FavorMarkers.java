package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.FavorMarkersPacket;
import com.example.wolfwalkers.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tells each player which villagers nearby have something for them, so the client can float a small marker over their
 * heads (see client/FavorMarkerRenderer): a "!" over a villager that would give a new errand when asked, a "?" over
 * one you can hand an errand in to. The rules live in {@link VillagerFavors#marker}; this class only asks, every two
 * seconds, about the villagers within {@link #RADIUS} blocks of each player, and sends the answer.
 *
 * Cheap on purpose: one small box query per player every two seconds (staggered by each player's own tick count, like
 * the reputation bar), and a packet only when the answer changed since the last one. Nothing is stored in the world.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class FavorMarkers {
    private static final int SCAN_EVERY = 40;                // ticks: two seconds
    private static final double RADIUS = 40.0D;              // a little more than the client draws (32)
    private static final double HEIGHT = 16.0D;

    /** Last list sent to each player (villager entity id -> marker), to send only what changed. */
    private static final Map<UUID, Map<Integer, Integer>> SENT = new HashMap<>();

    private FavorMarkers() { }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % SCAN_EVERY != 11) return;
        ServerLevel level = player.serverLevel();

        Map<Integer, Integer> now = new HashMap<>();
        if (!player.isSpectator()) {
            List<Villager> near = level.getEntitiesOfClass(Villager.class,
                    player.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS), Villager::isAlive);
            for (Villager villager : near) {
                if (villager.distanceToSqr(player) > RADIUS * RADIUS) continue;
                int mark = VillagerFavors.marker(level, player, villager);
                if (mark != VillagerFavors.MARK_NONE) now.put(villager.getId(), mark);
            }
        }

        Map<Integer, Integer> before = SENT.get(player.getUUID());
        if (now.equals(before == null ? Map.of() : before)) return;      // nothing to tell
        SENT.put(player.getUUID(), now);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), FavorMarkersPacket.of(now));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
