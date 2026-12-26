package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.Goose;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class GooseRenderer extends MobRenderer<Goose, GooseModel> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/goose.png");

    public GooseRenderer(EntityRendererProvider.Context context) {
        super(context, new GooseModel(context.bakeLayer(GooseModel.LAYER)), 0.4F);
    }

    @Override
    protected void scale(Goose goose, PoseStack pose, float partialTick) {
        if (goose.isBaby()) pose.scale(0.5F, 0.5F, 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(Goose goose) {
        return TEXTURE;
    }
}
