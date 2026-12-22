package com.example.wolfwalkers.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.world.entity.npc.Villager;

/** El renderizador vanilla del aldeano, que además sabe dibujarlo sentado al tablero. */
public class SeatedVillagerRenderer extends VillagerRenderer {
    public SeatedVillagerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SeatedVillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER));
    }

    @Override
    public void render(Villager villager, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int light) {
        float drop = SeatedVillagerModel.DROP * ClientSeats.progress(villager, villager.tickCount + partialTick)
                * (villager.isBaby() ? 0.5F : 1.0F);
        poseStack.pushPose();
        poseStack.translate(0.0D, -drop, 0.0D);
        super.render(villager, yaw, partialTick, poseStack, buffer, light);
        poseStack.popPose();
    }
}
