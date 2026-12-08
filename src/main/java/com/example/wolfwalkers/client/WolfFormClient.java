package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Wolf form visuals: instead of drawing the player model, we draw a (client-only) wolf
 * that copies the player's rotation and walk animation. Works for you and for other players.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public class WolfFormClient {
    private static Wolf proxy;

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ModEffects.isWolf(player)) return;

        event.setCanceled(true);
        if (player.isInvisible()) return;

        if (proxy == null || proxy.level() != player.level()) {
            proxy = new Wolf(EntityType.WOLF, player.level());
        }
        Wolf wolf = proxy;

        wolf.setPos(player.getX(), player.getY(), player.getZ());
        wolf.xo = player.xo; wolf.yo = player.yo; wolf.zo = player.zo;
        wolf.setYRot(player.getYRot());           wolf.yRotO = player.yRotO;
        wolf.setXRot(player.getXRot());           wolf.xRotO = player.xRotO;
        wolf.yBodyRot = player.yBodyRot;          wolf.yBodyRotO = player.yBodyRotO;
        wolf.yHeadRot = player.yHeadRot;          wolf.yHeadRotO = player.yHeadRotO;
        wolf.tickCount = player.tickCount;
        wolf.animationPosition = player.animationPosition;
        wolf.animationSpeed = player.animationSpeed;
        wolf.animationSpeedOld = player.animationSpeedOld;
        wolf.hurtTime = player.hurtTime;
        wolf.deathTime = player.deathTime;
        wolf.setOnGround(player.onGround());
        wolf.setHealth(Math.max(1.0F, player.getHealth()));

        EntityRenderer<Wolf> renderer = (EntityRenderer<Wolf>) (EntityRenderer<?>)
                Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(wolf);
        renderer.render(wolf, wolf.getYRot(), event.getPartialTick(), event.getPoseStack(),
                event.getMultiBufferSource(), event.getPackedLight());
    }

    /** Wolves have no hands: hide the first-person arm. */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Player player = Minecraft.getInstance().player;
        if (player != null && ModEffects.isWolf(player)) {
            event.setCanceled(true);
        }
    }
}
