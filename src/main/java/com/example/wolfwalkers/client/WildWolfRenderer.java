package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfCoat;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Wolf;

public class WildWolfRenderer extends WolfRenderer {
    public WildWolfRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SleepingWolfModel(context.bakeLayer(ModelLayers.WOLF));
        this.addLayer(new SleepEyesLayer(this));
        this.addLayer(new WolfEyesLayer(this));
        this.addLayer(new WolfArmorLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Wolf wolf) {
        ResourceLocation egg = EasterEggs.wolfSkin(wolf);
        if (egg != null) return egg;
        if (wolf instanceof WildWolf wild) {
            WolfCoat coat = WolfCoat.byId(wild.getCoat());
            // the game's own texture has no "_sleep" twin: SleepEyesLayer closes its eyes instead
            return coat == WolfCoat.VANILLA_PALE ? coat.texture() : ClientWolfSleep.texture(wolf, coat.texture());
        }
        return super.getTextureLocation(wolf);
    }
}
