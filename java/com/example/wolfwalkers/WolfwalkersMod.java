package com.example.wolfwalkers;

import com.example.wolfwalkers.network.ModNetwork;
import com.example.wolfwalkers.registry.*;
import com.example.wolfwalkers.util.DecemberCondition;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(WolfwalkersMod.MODID)
public class WolfwalkersMod {
    public static final String MODID = "wolfwalkers";

    public WolfwalkersMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(bus);
        ModEffects.EFFECTS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        ModCreativeTabs.TABS.register(bus);
        bus.addListener(this::commonSetup);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModNetwork::register);
        // Christmas recipes carry {"type": "wolfwalkers:december"}: they exist only in December.
        event.enqueueWork(() -> CraftingHelper.register(DecemberCondition.Serializer.INSTANCE));
    }
}
