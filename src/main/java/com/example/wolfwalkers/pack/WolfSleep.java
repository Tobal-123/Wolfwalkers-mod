package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.network.WolfSleepPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Which wolves are asleep (not just sitting). Kept on the server, never saved, and sent to the players who can see
 * the wolf so their client can lay it down. A packet is used because vanilla wolves cannot get new synced data.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class WolfSleep {
    private static final Set<Wolf> ASLEEP = Collections.newSetFromMap(new WeakHashMap<>());

    private WolfSleep() {}

    static void set(Wolf wolf, boolean asleep) {
        boolean changed = asleep ? ASLEEP.add(wolf) : ASLEEP.remove(wolf);
        if (changed) {
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> wolf),
                    new WolfSleepPacket(wolf.getId(), asleep));
        }
    }

    /** A player who arrives later must also see the sleepers lying down. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Wolf wolf && event.getEntity() instanceof ServerPlayer player && ASLEEP.contains(wolf)) {
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WolfSleepPacket(wolf.getId(), true));
        }
    }
}
