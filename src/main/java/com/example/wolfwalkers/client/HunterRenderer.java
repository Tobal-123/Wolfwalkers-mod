package com.example.wolfwalkers.client;

import com.example.wolfwalkers.entity.WolfHunter;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.CrossedArmsItemLayer;
import net.minecraft.resources.ResourceLocation;

/** A wolf hunter is drawn as a villager-shaped person in a skin of its own role (scout, tracker or leader). */
public class HunterRenderer extends MobRenderer<WolfHunter, VillagerModel<WolfHunter>> {
    public HunterRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
        this.addLayer(new CrossedArmsItemLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(WolfHunter hunter) {
        return hunter.getRole().texture();
    }
}
