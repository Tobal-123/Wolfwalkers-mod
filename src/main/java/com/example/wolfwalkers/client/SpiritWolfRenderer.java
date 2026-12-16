package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

public class SpiritWolfRenderer extends WolfRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/spirit_wolf.png");

    public SpiritWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SleepingWolfModel(context.bakeLayer(ModelLayers.WOLF));
        this.addLayer(new WolfArmorLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        ResourceLocation egg = EasterEggs.wolfSkin(wolf);
        return egg != null ? egg : ClientWolfSleep.texture(wolf, TEXTURE);
    }
}
