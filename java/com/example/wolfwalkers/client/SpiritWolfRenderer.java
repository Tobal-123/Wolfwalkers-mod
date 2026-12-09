package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.util.Season;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

public class SpiritWolfRenderer extends WolfRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/spirit_wolf.png");
    private static final ResourceLocation FESTIVE_TEXTURE =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/festive/spirit_wolf.png");

    public SpiritWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        return Season.isChristmas() ? FESTIVE_TEXTURE : TEXTURE;
    }
}
