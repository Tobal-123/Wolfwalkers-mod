package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.item.HealingSalveItem;
import com.example.wolfwalkers.item.PeaceSoupItem;
import com.example.wolfwalkers.item.WolfwalkerBroochItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, WolfwalkersMod.MODID);

    public static final RegistryObject<Item> BROOCH = ITEMS.register("wolfwalker_brooch",
            () -> new WolfwalkerBroochItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> HEALING_SALVE = ITEMS.register("healing_salve",
            () -> new HealingSalveItem(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.3F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 1), 1.0F)
                    .build())));

    public static final RegistryObject<Item> SPIRIT_BLOOM = ITEMS.register("spirit_bloom",
            () -> new BlockItem(ModBlocks.SPIRIT_BLOOM.get(), new Item.Properties()));

    public static final RegistryObject<Item> SPIRIT_WOLF_SPAWN_EGG = ITEMS.register("spirit_wolf_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SPIRIT_WOLF, 0xBFE3FF, 0x3A6EA5, new Item.Properties()));

    public static final RegistryObject<Item> PEACE_SOUP = ITEMS.register("peace_soup",
            () -> new PeaceSoupItem(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder()
                    .nutrition(6).saturationMod(0.6F).alwaysEat().build())));

    public static final RegistryObject<Item> WILD_WOLF_SPAWN_EGG = ITEMS.register("wild_wolf_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WILD_WOLF, 0x8C7355, 0xE0D2B4, new Item.Properties()));

    public static final RegistryObject<Item> WOLFWALKER_SPAWN_EGG = ITEMS.register("wolfwalker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WOLFWALKER, 0x7A5A3A, 0xB8E0FF, new Item.Properties()));

    // ---- Christmas edition ----
    public static final RegistryObject<Item> CANDY_CANE = ITEMS.register("candy_cane",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(2).saturationMod(0.3F).fast()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0), 1.0F)
                    .build())));

    public static final RegistryObject<Item> GINGERBREAD_WOLF = ITEMS.register("gingerbread_wolf",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(5).saturationMod(0.6F)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F)
                    .build())));

    public static final RegistryObject<Item> GIFT_BOX = ITEMS.register("gift_box",
            () -> new BlockItem(ModBlocks.GIFT_BOX.get(), new Item.Properties()));
}
