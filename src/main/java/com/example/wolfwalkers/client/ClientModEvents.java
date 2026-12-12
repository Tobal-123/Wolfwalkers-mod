package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.SPIRIT_WOLF.get(), SpiritWolfRenderer::new);
        event.registerEntityRenderer(ModEntities.WILD_WOLF.get(), WildWolfRenderer::new);
        event.registerEntityRenderer(ModEntities.WOLFWALKER.get(), WolfwalkerRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ClientKeys.CUSTOMIZE);
    }

    /** Wolf armor also shows on vanilla wolves (tamed ones, spawn-egg ones); ours add the layer in their own constructors. */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        var renderer = event.getRenderer(EntityType.WOLF);
        if (renderer instanceof WolfRenderer wolfRenderer) {
            wolfRenderer.addLayer(new WolfArmorLayer(wolfRenderer));
        }
    }

    /** The leather wolf armor takes its dye colour on layer 0 (layer 1, the fur trim, stays as painted). */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? ((DyeableLeatherItem) stack.getItem()).getColor(stack) : -1,
                ModItems.LEATHER_WOLF_ARMOR.get());
    }
}
