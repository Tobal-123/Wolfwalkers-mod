package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.entity.WolfwalkerRole;
import com.example.wolfwalkers.registry.ModEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Draws a wolfwalker as a villager-shaped person by day and as a wolf at night. */
public class WolfwalkerRenderer extends MobRenderer<WolfwalkerNpc, VillagerModel<WolfwalkerNpc>> {
    private static final ResourceLocation TRADER_TEXTURE =
            new ResourceLocation("wolfwalkers", "textures/entity/trader/wolfwalker_trader.png");

    private final WildWolfRenderer wolfRenderer;
    private final Map<UUID, WildWolf> proxies = new HashMap<>();

    public WolfwalkerRenderer(EntityRendererProvider.Context context) {
        super(context, new SeatedVillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        this.wolfRenderer = new WildWolfRenderer(context);
        this.addLayer(new net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(WolfwalkerNpc npc) {
        if (npc instanceof com.example.wolfwalkers.entity.WolfwalkerTrader) return TRADER_TEXTURE;   // el viajero tiene su propia piel
        return npc.getRole().texture();
    }

    /** A child is half the size of a grown-up, as a villager child is. */
    @Override
    protected void scale(WolfwalkerNpc npc, PoseStack poseStack, float partialTick) {
        if (npc.isBaby()) {
            poseStack.scale(0.5F, 0.5F, 0.5F);
            this.shadowRadius = 0.25F;
        } else {
            this.shadowRadius = 0.5F;
        }
    }

    @Override
    public void render(WolfwalkerNpc npc, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        if (!npc.isWolfForm()) {
            float drop = SeatedVillagerModel.DROP * ClientSeats.progress(npc, npc.tickCount + partialTick)
                    * (npc.isBaby() ? 0.5F : 1.0F);
            poseStack.pushPose();
            poseStack.translate(0.0D, -drop, 0.0D);
            super.render(npc, yaw, partialTick, poseStack, buffer, light);
            poseStack.popPose();
            return;
        }
        if (this.proxies.size() > 128) this.proxies.clear();
        WildWolf wolf = this.proxies.get(npc.getUUID());
        if (wolf == null || wolf.level() != npc.level()) {
            wolf = new WildWolf(ModEntities.WILD_WOLF.get(), npc.level());
            this.proxies.put(npc.getUUID(), wolf);
        }
        WolfwalkerRole role = npc.getRole();
        wolf.setBaby(npc.isBaby());            // a child is a pup in wolf form
        wolf.setCoat(role.coat().ordinal());
        wolf.setEyes(role.eyes());
        // en forma de lobo se usa la pose de sentado que ya tienen los lobos
        wolf.setInSittingPose(ClientSeats.progress(npc, npc.tickCount + partialTick) >= 0.5F);

        wolf.setPos(npc.getX(), npc.getY(), npc.getZ());
        wolf.xo = npc.xo; wolf.yo = npc.yo; wolf.zo = npc.zo;
        wolf.setYRot(npc.getYRot());           wolf.yRotO = npc.yRotO;
        wolf.setXRot(npc.getXRot());           wolf.xRotO = npc.xRotO;
        wolf.yBodyRot = npc.yBodyRot;          wolf.yBodyRotO = npc.yBodyRotO;
        wolf.yHeadRot = npc.yHeadRot;          wolf.yHeadRotO = npc.yHeadRotO;
        wolf.hurtTime = npc.hurtTime;
        wolf.deathTime = npc.deathTime;
        wolf.setOnGround(npc.onGround());
        wolf.setHealth(Math.max(1.0F, npc.getHealth()));
        wolf.setItemSlot(EquipmentSlot.CHEST, npc.getItemBySlot(EquipmentSlot.CHEST));   // the guard's wolf armor

        if (wolf.tickCount != npc.tickCount) {
            wolf.tickCount = npc.tickCount;
            double dx = npc.getX() - npc.xo;
            double dz = npc.getZ() - npc.zo;
            float speed = (float) Math.min(Math.sqrt(dx * dx + dz * dz) * 4.0D, 1.0D);
            wolf.walkAnimation.update(speed, 0.4F);
        }
        this.wolfRenderer.render(wolf, yaw, partialTick, poseStack, buffer, light);
    }
}
