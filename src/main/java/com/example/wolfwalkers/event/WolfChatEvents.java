package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.Personalities;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Talking normally: when a player in wolf form writes in the chat, the wolves (vanilla, wild, spirit) and the
 * wolfwalker villagers (in either form) within 16 blocks understand and answer in their own personality.
 * A player in human form is just a person talking, so nobody answers.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class WolfChatEvents {
    private static final double RANGE = 16.0D;
    private static final int REPLY_DELAY_TICKS = 16;   // a short pause, like somebody thinking
    private static final int COOLDOWN_TICKS = 60;      // do not answer a flood of messages
    private static final int MAX_LISTENERS = 2;        // the two closest ones answer

    private record Pending(UUID player, int due) { }

    /** The chat event may come from another thread, so it only queues; the answers are made on the server tick. */
    private static final ConcurrentLinkedQueue<Pending> QUEUE = new ConcurrentLinkedQueue<>();
    private static final Map<UUID, Integer> LAST_REPLY = new HashMap<>();

    @SubscribeEvent
    public static void onChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (player == null || server == null) return;
        QUEUE.add(new Pending(player.getUUID(), server.getTickCount() + REPLY_DELAY_TICKS));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || QUEUE.isEmpty()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        int now = server.getTickCount();
        Iterator<Pending> it = QUEUE.iterator();
        while (it.hasNext()) {
            Pending pending = it.next();
            if (pending.due() > now) continue;
            it.remove();
            ServerPlayer player = server.getPlayerList().getPlayer(pending.player());
            if (player != null && player.isAlive() && ModEffects.isWolf(player)) {
                reply(player, now);
            }
        }
    }

    private static void reply(ServerPlayer player, int now) {
        Integer last = LAST_REPLY.get(player.getUUID());
        if (last != null && now - last < COOLDOWN_TICKS) return;
        if (LAST_REPLY.size() > 64) LAST_REPLY.clear();

        ServerLevel level = player.serverLevel();
        AABB area = player.getBoundingBox().inflate(RANGE);
        List<LivingEntity> listeners = new ArrayList<>();
        listeners.addAll(level.getEntitiesOfClass(Wolf.class, area, Wolf::isAlive));
        listeners.addAll(level.getEntitiesOfClass(WolfwalkerNpc.class, area, npc -> npc.isAlive() && !npc.isTrading()));
        if (listeners.isEmpty()) return;

        listeners.sort(Comparator.comparingDouble(e -> e.distanceToSqr(player)));
        LAST_REPLY.put(player.getUUID(), now);
        for (int i = 0; i < Math.min(MAX_LISTENERS, listeners.size()); i++) {
            LivingEntity listener = listeners.get(i);
            if (listener instanceof Wolf wolf) {
                Personalities.wolfSays(player, wolf);
            } else if (listener instanceof WolfwalkerNpc npc) {
                npc.talk(player);
            }
        }
    }

    /** Housekeeping: called when a player leaves or the server stops (see {@link com.example.wolfwalkers.event.SessionCleanup}). */
    public static void forget(java.util.UUID player) { LAST_REPLY.remove(player); }
    public static void clearAll() { LAST_REPLY.clear(); }
}
