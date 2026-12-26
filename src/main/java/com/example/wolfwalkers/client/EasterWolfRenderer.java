package com.example.wolfwalkers.client;

import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

/** The vanilla wolf renderer, plus the 1.20.5 variants and the name-tag Easter egg skins (see {@link EasterEggs}). */
public class EasterWolfRenderer extends WolfRenderer {
    public EasterWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SleepingWolfModel(context.bakeLayer(ModelLayers.WOLF));
        this.addLayer(new SleepEyesLayer(this));    // closed eyes while a vanilla wolf sleeps
        this.addLayer(new WolfEyesLayer(this));     // night eyeshine, like the mod's wolves
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        ResourceLocation egg = EasterEggs.wolfSkin(wolf);
        if (egg != null) return egg;
        ResourceLocation variant = ClientWolfVariants.texture(wolf);
        return variant != null ? variant : super.getTextureLocation(wolf);
    }
}
