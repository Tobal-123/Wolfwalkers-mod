package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.TravelingVillagerTrader;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** El comerciante aldeano errante: modelo de aldeano con su propia piel (no usa las capas de profesión ni de bioma). */
public class TravelingVillagerRenderer extends MobRenderer<TravelingVillagerTrader, VillagerModel<TravelingVillagerTrader>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("wolfwalkers", "textures/entity/trader/traveling_villager.png");

    public TravelingVillagerRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(TravelingVillagerTrader entity) {
        return TEXTURE;
    }
}
