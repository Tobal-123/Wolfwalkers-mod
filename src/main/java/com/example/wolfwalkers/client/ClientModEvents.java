package com.example.wolfwalkers.client;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.registry.ModItems;
import com.example.wolfwalkers.item.WolfArmorItem;
import com.example.wolfwalkers.item.WolfArmorTier;
import net.minecraft.world.item.Item;

import java.util.List;
import net.minecraft.client.renderer.entity.WolfRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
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
        event.registerEntityRenderer(ModEntities.WOLF_HUNTER.get(), HunterRenderer::new);
        event.registerEntityRenderer(ModEntities.GOOSE.get(), GooseRenderer::new);
        event.registerEntityRenderer(com.example.wolfwalkers.christmas.ChristmasContent.SEAT.get(),
                net.minecraft.client.renderer.entity.NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.TRAVELING_VILLAGER.get(), TravelingVillagerRenderer::new);
        event.registerBlockEntityRenderer(com.example.wolfwalkers.registry.ModBlockEntities.CHESS_BOARD.get(), ChessBoardRenderer::new);
        event.registerEntityRenderer(ModEntities.WOLFWALKER_TRADER.get(), WolfwalkerRenderer::new);
        // name-tag Easter eggs (Argos / Link / Loona): the vanilla renderers, with a different skin for those names
        event.registerEntityRenderer(EntityType.WOLF, EasterWolfRenderer::new);
        event.registerEntityRenderer(EntityType.CAT, EasterCatRenderer::new);
        event.registerEntityRenderer(EntityType.VILLAGER, SeatedVillagerRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GooseModel.LAYER, GooseModel::createLayer);
    }

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(ClientKeys.CUSTOMIZE);
        event.register(ClientKeys.QUESTS);
    }

    /** Wolf armor also shows on vanilla wolves (tamed ones, spawn-egg ones); ours add the layer in their own constructors. */
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        var renderer = event.getRenderer(EntityType.WOLF);
        if (renderer instanceof WolfRenderer wolfRenderer) {
            wolfRenderer.addLayer(new WolfArmorLayer(wolfRenderer));
        }
    }

    private static List<Item> wolfArmors() {
        return List.of(ModItems.LEATHER_WOLF_ARMOR.get(), ModItems.COPPER_WOLF_ARMOR.get(), ModItems.IRON_WOLF_ARMOR.get(),
                ModItems.GOLD_WOLF_ARMOR.get(), ModItems.DIAMOND_WOLF_ARMOR.get(), ModItems.NETHERITE_WOLF_ARMOR.get());
    }

    /** "wolfwalkers:trimmed" is 1 when a wolf armor carries an armor trim: its model then draws the trim layer on the icon. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item armor : wolfArmors()) {
                ItemProperties.register(armor, new ResourceLocation(WolfwalkersMod.MODID, "trimmed"),
                        (stack, level, entity, seed) -> WolfTrims.hasTrim(stack) ? 1.0F : 0.0F);
            }
        });
    }

    /**
     * Icon colours. Leather: layer 0 is dyed, layer 1 (fur, belts) stays as painted, layer 2 is the trim.
     * The others: layer 1 is the trim. The trim layer takes the colour of the trim material.
     */
    @SubscribeEvent
    public static void itemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 0 ? ((DyeableLeatherItem) stack.getItem()).getColor(stack)
                        : tint == 2 ? WolfTrims.iconColor(stack, WolfArmorTier.LEATHER) : -1,
                ModItems.LEATHER_WOLF_ARMOR.get());
        for (Item armor : wolfArmors()) {
            if (armor == ModItems.LEATHER_WOLF_ARMOR.get()) continue;
            event.register((stack, tint) -> tint == 1 && stack.getItem() instanceof WolfArmorItem worn
                    ? WolfTrims.iconColor(stack, worn.tier()) : -1, armor);
        }
    }
}
