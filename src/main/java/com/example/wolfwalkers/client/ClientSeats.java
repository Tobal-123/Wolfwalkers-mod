package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.chess.ChessSeats;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;

/** Qué NPC están sentados y por dónde va su animación (0 = de pie, 1 = sentado). */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public final class ClientSeats {
    private static final class Anim {
        boolean seated;
        float from;
        float start = Float.NaN;   // edad de la entidad al empezar; se fija al dibujarla por primera vez
    }

    private static final Map<Integer, Anim> ANIMS = new HashMap<>();

    private ClientSeats() { }

    public static void receive(int entityId, boolean seated, boolean instant) {
        Anim old = ANIMS.get(entityId);
        if (old == null && !seated) return;
        Anim anim = new Anim();
        anim.seated = seated;
        anim.from = instant ? 1.0F : old == null ? 0.0F : old.seated ? 1.0F : 0.0F;
        ANIMS.put(entityId, anim);
    }

    public static float progress(Entity entity, float age) {
        Anim anim = ANIMS.get(entity.getId());
        if (anim == null) return 0.0F;
        if (Float.isNaN(anim.start)) anim.start = age;
        float step = (age - anim.start) / ChessSeats.ANIM_TICKS;
        return Mth.clamp(anim.seated ? anim.from + step : anim.from - step, 0.0F, 1.0F);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide()) ANIMS.remove(event.getEntity().getId());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ANIMS.clear();
    }
}
