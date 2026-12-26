package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.MissingMappingsEvent;

/** Objetos retirados: los mundos antiguos cargan sin avisos de registro (las pilas guardadas simplemente desaparecen). */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class MissingMappings {
    private MissingMappings() { }

    @SubscribeEvent
    public static void onMissing(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(ForgeRegistries.Keys.ITEMS, WolfwalkersMod.MODID)) {
            if (mapping.getKey().getPath().equals("cabbage")) mapping.ignore();
        }
    }
}
