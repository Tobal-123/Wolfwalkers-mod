package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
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
}
