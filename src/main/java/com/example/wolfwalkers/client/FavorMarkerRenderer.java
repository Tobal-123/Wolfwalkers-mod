package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * The small floating marker over the villagers that have something for the player: a golden "?" over one that would
 * give a new errand when asked, a golden "!" over one you can hand a finished errand in to, and an envelope over the
 * villager a message errand is addressed to. The server decides who gets one
 * (see village/FavorMarkers) and sends the list; this class only draws it.
 *
 * It is drawn AFTER the villager, in its own pushed pose, as a flat picture that always faces the camera (like a name
 * tag), so it never touches the villager's model, its animations or its other layers. It glows (full brightness) so it can
 * be found in the dark, bobs slowly, grows a little with the distance so it stays readable far away, and is not drawn
 * past {@link #MAX_DISTANCE} blocks, over invisible villagers, or once the server stops listing the villager.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public final class FavorMarkerRenderer {
    private static final ResourceLocation OFFER = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/marker/favor_offer.png");
    private static final ResourceLocation READY = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/marker/favor_ready.png");

    private static final ResourceLocation MESSAGE = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/marker/favor_message.png");

    private static final double MAX_DISTANCE = 32.0D;
    private static final float SIZE = 0.5F;               // blocks, up close
    private static final float FAR_GROWTH = 0.8F;         // +80 % of the size at the maximum distance

    /** Villager entity id -> 1 (offer) or 2 (ready), as last sent by the server. Replaced whole, never edited. */
    private static Map<Integer, Integer> markers = Map.of();

    private FavorMarkerRenderer() { }

    /** Called when the server sends the current list. */
    public static void update(Map<Integer, Integer> list) {
        markers = list;
    }

    @SubscribeEvent
    public static void onLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        markers = Map.of();
    }

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        if (markers.isEmpty() || !(event.getEntity() instanceof AbstractVillager villager) || villager.isInvisible()) return;
        Integer mark = markers.get(villager.getId());
        if (mark == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        double distance = Math.sqrt(mc.player.distanceToSqr(villager));
        if (distance > MAX_DISTANCE) return;

        float time = villager.tickCount + event.getPartialTick();
        float bob = 0.05F * (float) Math.sin(time * 0.12F);
        // above the head; a villager with a name (a preacher) already has a name tag there, so go a little higher
        float height = villager.getBbHeight() + (villager.hasCustomName() ? 0.75F : 0.4F) + bob;
        float size = SIZE * (1.0F + FAR_GROWTH * (float) (distance / MAX_DISTANCE));

        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0.0D, height, 0.0D);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(size, size, size);
        draw(pose, event.getMultiBufferSource(), mark == 3 ? MESSAGE : mark == 2 ? READY : OFFER);
        pose.popPose();
    }

    /** One flat square (1 x 1 before scaling), standing on the origin and facing the camera. */
    private static void draw(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture) {
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose last = pose.last();
        Matrix4f matrix = last.pose();
        Matrix3f normal = last.normal();
        // same corner order as a vanilla particle: the camera's x axis runs to the left of the screen
        vertex(vc, matrix, normal, -0.5F, 0.0F, 1.0F, 1.0F);
        vertex(vc, matrix, normal, -0.5F, 1.0F, 1.0F, 0.0F);
        vertex(vc, matrix, normal, 0.5F, 1.0F, 0.0F, 0.0F);
        vertex(vc, matrix, normal, 0.5F, 0.0F, 0.0F, 1.0F);
    }

    /** The normal points up on the screen (not at the camera) on purpose: the entity shader then lights it at full strength. */
    private static void vertex(VertexConsumer vc, Matrix4f matrix, Matrix3f normal, float x, float y, float u, float v) {
        vc.vertex(matrix, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
