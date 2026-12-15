package com.example.wolfwalkers.client;

import net.minecraft.client.renderer.entity.CatRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cat;

/** The vanilla cat renderer, plus the "Argos" Easter egg skin (see {@link EasterEggs}). */
public class EasterCatRenderer extends CatRenderer {
    public EasterCatRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(Cat cat) {
        ResourceLocation egg = EasterEggs.catSkin(cat);
        return egg != null ? egg : super.getTextureLocation(cat);
    }
}
