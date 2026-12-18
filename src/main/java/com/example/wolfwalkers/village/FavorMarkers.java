package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.FavorMarkersPacket;
import com.example.wolfwalkers.network.ModNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    private static final int SCAN_EVERY = 20;                // ticks: one second (was two: a finished errand showed late)
    private static final int RESEND_EVERY = 200;             // ticks: the whole list is sent again every ten seconds even if unchanged
    private static final double RADIUS = 40.0D;              // a little more than the client draws (32)
    private static final double HEIGHT = 16.0D;

    /** Last list sent to each player (villager entity id -> marker), to send only what changed. */
    private static final Map<UUID, Map<Integer, Integer>> SENT = new HashMap<>();
    /** Players whose markers must be recomputed right now (something about their errands just changed). */
    private static final Set<UUID> DIRTY = new HashSet<>();

    private FavorMarkers() { }

    /** Something changed for this player (an errand finished, an item was picked up...): look again on their next tick. */
    public static void refresh(ServerPlayer player) {
        DIRTY.add(player.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        boolean dirty = DIRTY.remove(player.getUUID());
        if (!dirty && player.tickCount % SCAN_EVERY != 11) return;
        ServerLevel level = player.serverLevel();

        Map<Integer, Integer> now = new HashMap<>();
        if (!player.isSpectator()) {
            List<AbstractVillager> near = level.getEntitiesOfClass(AbstractVillager.class,
                    player.getBoundingBox().inflate(RADIUS, HEIGHT, RADIUS), VillagerTalk::isCommunity);
            for (AbstractVillager villager : near) {
                if (villager.distanceToSqr(player) > RADIUS * RADIUS) continue;
                int mark = VillagerFavors.marker(level, player, villager);
                if (mark != VillagerFavors.MARK_NONE) now.put(villager.getId(), mark);
            }
        }

        Map<Integer, Integer> before = SENT.get(player.getUUID());
        // the first list after joining / changing dimension is always sent, and so is the whole list every ten seconds:
        // if the client ever lost it (a respawn, a reload), a marker can be late but never stays missing
        boolean resend = before == null || player.tickCount % RESEND_EVERY == 11;
        if (!resend && now.equals(before)) return;               // nothing to tell
        SENT.put(player.getUUID(), now);
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), FavorMarkersPacket.of(now));
    }

    @SubscribeEvent
    public static void onPickup(PlayerEvent.ItemPickupEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) refresh(player);     // "bring items" errands may be complete now
    }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
        DIRTY.remove(event.getEntity().getUUID());
    }

    public static void clearAll() { SENT.clear(); DIRTY.clear(); }
}
