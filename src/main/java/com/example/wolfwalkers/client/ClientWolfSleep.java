package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Client side memory of the sleeping wolves, with the time of the change so lying down is gradual. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public final class ClientWolfSleep {
    /** Ticks to lie down (or get up). */
    private static final float TRANSITION = 20.0F;
    private static final Map<Integer, State> STATES = new HashMap<>();

    private static final class State {
        boolean asleep;
        /** The wolf's tickCount when the change was first drawn; -1 until then. */
        float since = -1.0F;
    }

    private ClientWolfSleep() {}

    public static void set(int entityId, boolean asleep) {
        State state = STATES.computeIfAbsent(entityId, id -> new State());
        if (state.asleep != asleep) {
            state.asleep = asleep;
            state.since = -1.0F;
        }
    }

    /** 0 = normal pose, 1 = fully lying asleep. */
    public static float amount(Wolf wolf, float partialTick) {
        State state = STATES.get(wolf.getId());
        if (state == null) return 0.0F;
        // a wolf that is no longer sitting is awake, whatever we were told last
        if (state.asleep && !wolf.isInSittingPose()) return 0.0F;
        float now = wolf.tickCount + partialTick;
        if (state.since < 0.0F) state.since = now;
        float t = Math.min(1.0F, Math.max(0.0F, (now - state.since) / TRANSITION));
        t = t * t * (3.0F - 2.0F * t);
        return state.asleep ? t : 1.0F - t;
    }

    /** The same texture with the eyes closed ("name_sleep.png") while the wolf is lying asleep. */
    public static ResourceLocation texture(Wolf wolf, ResourceLocation awake) {
        if (amount(wolf, 0.0F) <= 0.5F) return awake;
        return new ResourceLocation(awake.getNamespace(), awake.getPath().replace(".png", "_sleep.png"));
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof Wolf wolf) STATES.remove(wolf.getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        STATES.clear();
    }
}
