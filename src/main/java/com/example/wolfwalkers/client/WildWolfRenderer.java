package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfCoat;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

public class WildWolfRenderer extends WolfRenderer {
    public WildWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.addLayer(new WolfEyesLayer(this));
        this.addLayer(new WolfArmorLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        ResourceLocation egg = EasterEggs.wolfSkin(wolf);
        if (egg != null) return egg;
        if (wolf instanceof WildWolf wild) {
            return WolfCoat.byId(wild.getCoat()).texture();
        }
        return super.getTextureLocation(wolf);
    }
}
