package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

/** Paints closed eyes over any wolf texture (vanilla coats included) while the wolf is lying asleep. */
public class SleepEyesLayer extends RenderLayer<Wolf, WolfModel<Wolf>> {
    private static final ResourceLocation CLOSED =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf/eyes_closed.png");

    public SleepEyesLayer(RenderLayerParent<Wolf, WolfModel<Wolf>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, Wolf wolf,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (wolf.isInvisible() || EasterEggs.wolfSkin(wolf) != null || !ClientWolfVariants.isPale(wolf)) return;
        // other mod coats bring their own "_sleep" texture
        if (wolf instanceof com.example.wolfwalkers.entity.WildWolf wild
                && com.example.wolfwalkers.entity.WolfCoat.byId(wild.getCoat()) != com.example.wolfwalkers.entity.WolfCoat.VANILLA_PALE) return;
        if (ClientWolfSleep.amount(wolf, partialTick) <= 0.5F) return;
        renderColoredCutoutModel(this.getParentModel(), CLOSED, poseStack, buffer, light, wolf, 1.0F, 1.0F, 1.0F);
    }
}
