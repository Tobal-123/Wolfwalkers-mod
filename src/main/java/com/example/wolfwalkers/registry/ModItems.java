package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.item.HealingSalveItem;
import com.example.wolfwalkers.item.MoonBookItem;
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

    /** Christmas treat sold by the baker. */
    public static final RegistryObject<Item> GINGERBREAD_COOKIE = ITEMS.register("gingerbread_cookie",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(3).saturationMod(0.4F).fast()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0), 1.0F)
                    .build())));

    /** Pan de Pascua: the whole loaf (6 slices) is one item in one slot; place it and eat it slice by slice like a cake. */
    public static final RegistryObject<Item> PAN_DE_PASCUA = ITEMS.register("pan_de_pascua",
            () -> new BlockItem(ModBlocks.PAN_DE_PASCUA.get(), new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> STRAW_BED = ITEMS.register("straw_bed",
            () -> new BlockItem(ModBlocks.STRAW_BED.get(), new Item.Properties()));

    public static final RegistryObject<Item> PACK_TOTEM = ITEMS.register("pack_totem",
            () -> new BlockItem(ModBlocks.PACK_TOTEM.get(), new Item.Properties().rarity(Rarity.RARE)));

    /** The staff that binds a wolf to a Pack Totem. Craft: iron ingot on top, copper ingots at the sides, two sticks. */
    public static final RegistryObject<Item> PACK_STAFF = ITEMS.register("pack_staff",
            () -> new com.example.wolfwalkers.item.PackStaffItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    /** Guide book. Craft: bone + book. */
    public static final RegistryObject<Item> MOON_BOOK = ITEMS.register("moon_book",
            () -> new MoonBookItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> WILD_WOLF_SPAWN_EGG = ITEMS.register("wild_wolf_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WILD_WOLF, 0x8C7355, 0xE0D2B4, new Item.Properties()));

    public static final RegistryObject<Item> WOLFWALKER_SPAWN_EGG = ITEMS.register("wolfwalker_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.WOLFWALKER, 0x7A5A3A, 0xB8E0FF, new Item.Properties()));

    // ---- wolf armor (concepts: leather, copper, iron, gold & amethyst, diamond, netherite)
    public static final RegistryObject<Item> LEATHER_WOLF_ARMOR = ITEMS.register("leather_wolf_armor",
            () -> new com.example.wolfwalkers.item.DyeableWolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.LEATHER));
    public static final RegistryObject<Item> COPPER_WOLF_ARMOR = ITEMS.register("copper_wolf_armor",
            () -> new com.example.wolfwalkers.item.WolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.COPPER));
    public static final RegistryObject<Item> IRON_WOLF_ARMOR = ITEMS.register("iron_wolf_armor",
            () -> new com.example.wolfwalkers.item.WolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.IRON));
    public static final RegistryObject<Item> GOLD_WOLF_ARMOR = ITEMS.register("gold_wolf_armor",
            () -> new com.example.wolfwalkers.item.WolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.GOLD));
    public static final RegistryObject<Item> DIAMOND_WOLF_ARMOR = ITEMS.register("diamond_wolf_armor",
            () -> new com.example.wolfwalkers.item.WolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.DIAMOND));
    public static final RegistryObject<Item> NETHERITE_WOLF_ARMOR = ITEMS.register("netherite_wolf_armor",
            () -> new com.example.wolfwalkers.item.WolfArmorItem(com.example.wolfwalkers.item.WolfArmorTier.NETHERITE));
}
