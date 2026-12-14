package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.pack.WolfTalk;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * A player in human form who walks into a wolfwalker village is welcomed: the closest villagers greet them one
 * after the other, each in its own personality (human by day, wolf at night). It checks once every 2 seconds per
 * player, and only greets again after the player has been away from every villager for 3 minutes.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class VillageGreetEvents {
    private static final String SEEN = "WwVillageSeen";
    private static final long AWAY = 3600L;

    private record Pending(UUID player, UUID npc, int due) { }
    private static final List<Pending> PENDING = new ArrayList<>();

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 40 != 7 || ModEffects.isWolf(player) || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        List<WolfwalkerNpc> npcs = level.getEntitiesOfClass(WolfwalkerNpc.class, player.getBoundingBox().inflate(14.0D),
                n -> n.isAlive() && !n.isTrading());
        if (npcs.isEmpty()) return;
        CompoundTag data = player.getPersistentData();
        long now = level.getGameTime();
        long last = data.contains(SEEN) ? data.getLong(SEEN) : -AWAY * 2;
        data.putLong(SEEN, now);
        if (now - last < AWAY) return;
        npcs.sort(Comparator.comparingDouble(n -> n.distanceToSqr(player)));
        MinecraftServer server = level.getServer();
        for (int i = 0; i < Math.min(3, npcs.size()); i++) {
            PENDING.add(new Pending(player.getUUID(), npcs.get(i).getUUID(), server.getTickCount() + 10 + i * 24));
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) return;
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        int now = server.getTickCount();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (p.due() > now) continue;
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(p.player());
            if (player != null && player.serverLevel().getEntity(p.npc()) instanceof WolfwalkerNpc npc && npc.isAlive()) {
                WolfTalk.welcomeVisitor(player, npc);
            }
        }
    }
}
