package com.example.wolfwalkers.village;

import net.minecraft.world.entity.npc.AbstractVillager;
import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps a vanilla villager STILL while a player is talking to it (see {@link VillagerTalk}).
 *
 * Before, the conversation screen opened but the villager kept following its schedule: it walked off to its bed, its
 * workstation or the bell, and the player was left talking to someone who was no longer there (the screen even closed
 * when the villager got more than 8 blocks away). Now, from the moment the screen opens:
 *  - every tick the villager's path, walk target and horizontal movement are cancelled, and it turns to look at the player;
 *  - the hold is renewed each time the player picks a topic, and is released the moment the screen is closed
 *    (the client tells the server, see VillagerTalkClosePacket), so the villager takes up its routine again at once;
 *  - it is also released if the player leaves, dies, changes dimension or walks away, if the villager is hurt, dies or
 *    falls asleep, or after {@link #TIMEOUT} ticks without a sign of life from the screen (a lost packet can never
 *    leave a villager frozen for ever).
 *
 * The villager's own behaviour is not replaced: only its movement is cancelled, so when the hold ends the brain simply
 * carries on with whatever it wanted to do. Everything runs on one server tick listener that does nothing when empty.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillagerHold {
    /** Ticks without a refresh after which the hold ends by itself (45 s: long enough to read, short enough to be safe). */
    private static final int TIMEOUT = 900;
    private static final double MAX_DISTANCE = 10.0D;

    private static final class Hold {
        final UUID player;
        final ResourceKey<Level> dimension;
        int until;
        float health;

        Hold(UUID player, ResourceKey<Level> dimension, int until, float health) {
            this.player = player;
            this.dimension = dimension;
            this.until = until;
            this.health = health;
        }
    }

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private VillagerHold() { }

    // ---------------------------------------------------------------- api
    /** Starts (or renews) the hold: this villager stays where it is and faces the player. */
    public static void hold(ServerPlayer player, AbstractVillager villager) {
        MinecraftServer server = player.getServer();
        if (server == null) return;
        Hold hold = HOLDS.get(villager.getUUID());
        int until = server.getTickCount() + TIMEOUT;
        if (hold != null && hold.player.equals(player.getUUID())) {
            hold.until = until;
            return;
        }
        HOLDS.put(villager.getUUID(), new Hold(player.getUUID(), player.level().dimension(), until, villager.getHealth()));
        freeze(villager, player);
    }

    /** Ends the hold on this villager (it goes back to its routine). */
    public static void release(AbstractVillager villager) {
        HOLDS.remove(villager.getUUID());
    }

    /** Ends every hold this player has (the screen was closed, or the player logged out). */
    public static void releaseAll(ServerPlayer player) {
        HOLDS.values().removeIf(h -> h.player.equals(player.getUUID()));
    }

    public static boolean isHeld(AbstractVillager villager) {
        return HOLDS.containsKey(villager.getUUID());
    }

    // ---------------------------------------------------------------- the tick
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || HOLDS.isEmpty()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        int now = server.getTickCount();
        Iterator<Map.Entry<UUID, Hold>> it = HOLDS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Hold> entry = it.next();
            Hold hold = entry.getValue();
            ServerLevel level = server.getLevel(hold.dimension);
            ServerPlayer player = server.getPlayerList().getPlayer(hold.player);
            if (level == null || player == null || hold.until < now || !player.isAlive()
                    || player.level() != level || !(level.getEntity(entry.getKey()) instanceof AbstractVillager villager)
                    || !villager.isAlive() || villager.isSleeping() || villager.getTarget() != null || villager.getHealth() < hold.health
                    || player.distanceToSqr(villager) > MAX_DISTANCE * MAX_DISTANCE) {
                it.remove();
                continue;
            }
            hold.health = villager.getHealth();
            freeze(villager, player);
        }
    }

    /** A hurt villager panics and runs: it is let go (the hold also ends on any damage, see above). */
    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        if (event.getEntity() instanceof AbstractVillager villager && !villager.level().isClientSide) release(villager);
    }

    private static void freeze(AbstractVillager villager, ServerPlayer player) {
        villager.getNavigation().stop();
        var brain = villager.getBrain();
        brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        brain.eraseMemory(MemoryModuleType.PATH);
        brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
        // hold the position (a wanted position with speed 0 cancels what the move control was still carrying out)
        villager.getMoveControl().setWantedPosition(villager.getX(), villager.getY(), villager.getZ(), 0.0D);
        villager.setZza(0.0F);
        villager.setXxa(0.0F);
        Vec3 motion = villager.getDeltaMovement();
        villager.setDeltaMovement(0.0D, motion.y > 0.0D ? 0.0D : motion.y, 0.0D);   // keep falling, never climb
        villager.getLookControl().setLookAt(player, 30.0F, 30.0F);
    }

    /** Housekeeping: nothing is held across a server stop or after the player leaves. */
    public static void clearAll() { HOLDS.clear(); }
}
