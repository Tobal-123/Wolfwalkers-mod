package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID, value = Dist.CLIENT)
public class ClientForgeEvents {
    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        while (ClientKeys.CUSTOMIZE.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new WolfCustomizeScreen());
            }
        }
        while (ClientKeys.QUESTS.consumeClick()) {
            if (mc.player != null && mc.screen == null) {
                mc.setScreen(new QuestLogScreen());
            }
        }
    }
}
