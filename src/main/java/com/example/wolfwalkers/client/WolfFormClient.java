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

@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public class WolfFormClient {

    private static final Map<UUID, WildWolf> PROXIES = new HashMap<>();

    private record Seen(Player player, boolean wolf) { }

    private static final Map<UUID, Seen> SEEN = new HashMap<>();

    /**
     * Actualiza las dimensiones y la altura de cámara del jugador
     * en el cliente al cambiar entre humano y lobo.
     */
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {

        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null) {
            SEEN.clear();
            return;
        }

        if (SEEN.size() > 128) {
            SEEN.clear();
        }

        for (Player player : mc.level.players()) {

            boolean wolf = ModEffects.isWolf(player);

            // DIAGNÓSTICO: comprobar la altura real de los ojos y la hitbox.
            if (player == mc.player && player.tickCount % 40 == 0) {
                System.out.println(
                    "[Wolfwalkers Camera] " +
                    "Wolf: " + wolf +
                    " | Pose: " + player.getPose() +
                    " | Hitbox: " + player.getBbHeight() +
                    " | Eye Height: " + player.getEyeHeight() +
                    " | Camera Y: " + player.getEyePosition().y
                );
            }

            Seen before = SEEN.get(player.getUUID());

            boolean needsRefresh =
                    before == null
                    || before.player() != player
                    || before.wolf() != wolf;

            if (needsRefresh) {
                player.refreshDimensions();

                SEEN.put(
                        player.getUUID(),
                        new Seen(player, wolf)
                );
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

        if (PROXIES.size() > 64) {
            PROXIES.clear();
        }

        WildWolf wolf = PROXIES.get(player.getUUID());

        if (wolf == null || wolf.level() != player.level()) {

            wolf = new WildWolf(
                    ModEntities.WILD_WOLF.get(),
                    player.level()
            );

            PROXIES.put(player.getUUID(), wolf);
        }

        wolf.setCoat(WolfLook.coatOf(player));
        wolf.setEyes(WolfLook.eyesOf(player));

        wolf.setPos(
                player.getX(),
                player.getY(),
                player.getZ()
        );

        wolf.xo = player.xo;
        wolf.yo = player.yo;
        wolf.zo = player.zo;

        wolf.setYRot(player.getYRot());
        wolf.yRotO = player.yRotO;

        wolf.setXRot(player.getXRot());
        wolf.xRotO = player.xRotO;

        wolf.yBodyRot = player.yBodyRot;
        wolf.yBodyRotO = player.yBodyRotO;

        wolf.yHeadRot = player.yHeadRot;
        wolf.yHeadRotO = player.yHeadRotO;

        wolf.hurtTime = player.hurtTime;
        wolf.deathTime = player.deathTime;

        wolf.setOnGround(player.onGround());

        wolf.setHealth(
                Math.max(1.0F, player.getHealth())
        );

        // Durmiendo en cama: el lobo del jugador usa la misma pose, respiración y ojos cerrados que los lobos de la manada.
        boolean asleep = player.isSleeping();
        wolf.setInSittingPose(asleep);
        ClientWolfSleep.set(wolf.getId(), asleep);
        if (asleep) {
            net.minecraft.core.Direction bed = player.getBedOrientation();
            if (bed != null) {                       // cabeza hacia la almohada
                float yaw = bed.toYRot();
                wolf.setYRot(yaw);
                wolf.yRotO = yaw;
                wolf.yBodyRot = yaw;
                wolf.yBodyRotO = yaw;
                wolf.yHeadRot = yaw;
                wolf.yHeadRotO = yaw;
            }
            wolf.setXRot(0.0F);
            wolf.xRotO = 0.0F;
        }

        // Animación de las patas según el movimiento del jugador.
        if (wolf.tickCount != player.tickCount) {

            wolf.tickCount = player.tickCount;

            double dx = player.getX() - player.xo;
            double dz = player.getZ() - player.zo;

            float speed = (float) Math.min(
                    Math.sqrt(dx * dx + dz * dz) * 4.0D,
                    1.0D
            );

            wolf.walkAnimation.update(speed, 0.4F);
        }

        EntityRenderer<Wolf> renderer =
                (EntityRenderer<Wolf>)
                (EntityRenderer<?>)
                Minecraft.getInstance()
                        .getEntityRenderDispatcher()
                        .getRenderer(wolf);

        renderer.render(
                wolf,
                wolf.getYRot(),
                event.getPartialTick(),
                event.getPoseStack(),
                event.getMultiBufferSource(),
                event.getPackedLight()
        );
    }

    /**
     * Los lobos no tienen manos:
     * oculta el brazo en primera persona.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {

        Player player = Minecraft.getInstance().player;

        if (player != null && ModEffects.isWolf(player)) {
            event.setCanceled(true);
        }
    }
}
