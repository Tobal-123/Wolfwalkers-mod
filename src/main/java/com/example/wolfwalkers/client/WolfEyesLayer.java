package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfEyes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.WolfModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

/** Draws two glowing, tinted eye pixels over the coat when the wolf has custom eyes. */
public class WolfEyesLayer extends RenderLayer<Wolf, WolfModel<Wolf>> {
    private static final ResourceLocation EYES =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf/eyes.png");

    public WolfEyesLayer(RenderLayerParent<Wolf, WolfModel<Wolf>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffer, int light, Wolf wolf,
                       float limbSwing, float limbSwingAmount, float partialTick,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(wolf instanceof WildWolf wild) || wild.isInvisible() || EasterEggs.wolfSkin(wolf) != null) return;
        if (ClientWolfSleep.amount(wolf, partialTick) > 0.5F) return;     // asleep: the glow goes out
        int eyes = wild.getEyes();
        if (eyes <= 0) return;
        float[] c = WolfEyes.rgb(eyes);
        renderColoredCutoutModel(this.getParentModel(), EYES, poseStack, buffer,
                LightTexture.FULL_BRIGHT, wolf, c[0], c[1], c[2]);
    }
}
