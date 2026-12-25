package com.example.wolfwalkers;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.registry.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WolfwalkersMod.MODID)
public class WolfwalkersMod {
    public static final String MODID = "wolfwalkers";

    public WolfwalkersMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        com.example.wolfwalkers.christmas.ChristmasContent.init();
        ModBlocks.BLOCKS.register(bus);
        com.example.wolfwalkers.registry.ModBlockEntities.TYPES.register(bus);
        ModEffects.EFFECTS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModSounds.SOUNDS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        event.enqueueWork(com.example.wolfwalkers.advancement.ModTriggers::register);
    }
}
