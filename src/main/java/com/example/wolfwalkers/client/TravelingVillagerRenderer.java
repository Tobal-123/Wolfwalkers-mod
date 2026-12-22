package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.TravelingVillagerTrader;
import net.minecraft.client.model.VillagerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** El comerciante aldeano errante: modelo de aldeano con su propia piel (no usa las capas de profesión ni de bioma). */
public class TravelingVillagerRenderer extends MobRenderer<TravelingVillagerTrader, VillagerModel<TravelingVillagerTrader>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("wolfwalkers", "textures/entity/trader/traveling_villager.png");

    public TravelingVillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new SeatedVillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TravelingVillagerTrader entity) {
        return TEXTURE;
    }

    @Override
    public void render(TravelingVillagerTrader entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        poseStack.pushPose();
        poseStack.translate(0.0D, -SeatedVillagerModel.DROP * ClientSeats.progress(entity, entity.tickCount + partialTick), 0.0D);
        super.render(entity, yaw, partialTick, poseStack, buffer, light);
        poseStack.popPose();
    }
}
