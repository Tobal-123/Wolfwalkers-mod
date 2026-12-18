package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.village.FavorMarkers;
import com.example.wolfwalkers.village.ReputationEvents;
import com.example.wolfwalkers.village.VillagerHold;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Several systems keep per-player or per-session state in static maps. In single player the JVM outlives the world, so without this
 * a second world opened in the same session would inherit the first one's leftovers (stale holds, markers already "sent",
 * chat cooldowns of players who are not there any more). One place clears them all when the server stops, and the per-player one
 * also when a player leaves.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class SessionCleanup {
    private SessionCleanup() { }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        WolfChatEvents.forget(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        WolfChatEvents.clearAll();
        VillagerHold.clearAll();
        FavorMarkers.clearAll();
        ReputationEvents.clearAll();
        com.example.wolfwalkers.village.WolfFury.clearAll();
    }
}
