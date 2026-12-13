package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.util.WolfLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Wolf form visuals: instead of drawing the player model, we draw a (client-only) wolf
 * that copies the player's rotation and animates its legs from the player's movement.
 * Works for you and for other players.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public class WolfFormClient {
    private static final Map<UUID, WildWolf> PROXIES = new HashMap<>();

    private record Seen(Player player, boolean wolf) { }
    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    /**
     * HITBOX AND CAMERA, CLIENT SIDE. In 1.20.1 a mob effect only adds or removes its attribute modifiers on the server
     * (WolfFormEffect.addAttributeModifiers never runs on the client), so the server re-measured the player but the client
     * kept the old size until the pose changed: the camera stayed at human height in wolf form (or at wolf height after
     * turning back), and the client moved and collided with a different box than the server. Here every player in the
     * client world is re-measured the moment the wolf-form effect appears or disappears (and when its entity is replaced,
     * as after changing dimension).
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            SEEN.clear();
            return;
        }
        if (SEEN.size() > 128) SEEN.clear();
        for (Player player : mc.level.players()) {
            boolean wolf = ModEffects.isWolf(player);
            Seen before = SEEN.get(player.getUUID());
            boolean wasWolf = before != null && before.player() == player && before.wolf();
            if (wolf != wasWolf) player.refreshDimensions();
            if (before == null || before.player() != player || before.wolf() != wolf) {
                SEEN.put(player.getUUID(), new Seen(player, wolf));
            }
        }
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        if (!ModEffects.isWolf(player)) return;

        event.setCanceled(true);
        if (player.isInvisible()) return;

        if (PROXIES.size() > 64) PROXIES.clear();
        WildWolf wolf = PROXIES.get(player.getUUID());
        if (wolf == null || wolf.level() != player.level()) {
            wolf = new WildWolf(ModEntities.WILD_WOLF.get(), player.level());
            PROXIES.put(player.getUUID(), wolf);
        }

        wolf.setCoat(WolfLook.coatOf(player));
        wolf.setEyes(WolfLook.eyesOf(player));
        wolf.setPos(player.getX(), player.getY(), player.getZ());
        wolf.xo = player.xo; wolf.yo = player.yo; wolf.zo = player.zo;
        wolf.setYRot(player.getYRot());           wolf.yRotO = player.yRotO;
        wolf.setXRot(player.getXRot());           wolf.xRotO = player.xRotO;
        wolf.yBodyRot = player.yBodyRot;          wolf.yBodyRotO = player.yBodyRotO;
        wolf.yHeadRot = player.yHeadRot;          wolf.yHeadRotO = player.yHeadRotO;
        wolf.hurtTime = player.hurtTime;
        wolf.deathTime = player.deathTime;
        wolf.setOnGround(player.onGround());
        wolf.setHealth(Math.max(1.0F, player.getHealth()));

        // Advance the leg animation once per game tick, based on how far the player moved.
        if (wolf.tickCount != player.tickCount) {
            wolf.tickCount = player.tickCount;
            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;
            float speed = (float) Math.min(Math.sqrt(dx * dx + dz * dz) * 4.0D, 1.0D);
            wolf.walkAnimation.update(speed, 0.4F);
        }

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
