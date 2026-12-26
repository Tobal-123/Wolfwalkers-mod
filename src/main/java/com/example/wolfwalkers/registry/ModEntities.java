package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.SpiritWolf;
import com.example.wolfwalkers.entity.WolfHunter;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WolfwalkersMod.MODID);

    public static final RegistryObject<EntityType<SpiritWolf>> SPIRIT_WOLF = ENTITIES.register("spirit_wolf",
            () -> EntityType.Builder.of(SpiritWolf::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .clientTrackingRange(8)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "spirit_wolf").toString()));

    public static final RegistryObject<EntityType<WildWolf>> WILD_WOLF = ENTITIES.register("wild_wolf",
            () -> EntityType.Builder.of(WildWolf::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .clientTrackingRange(8)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "wild_wolf").toString()));

    public static final RegistryObject<EntityType<WolfwalkerNpc>> WOLFWALKER = ENTITIES.register("wolfwalker",
            () -> EntityType.Builder.of(WolfwalkerNpc::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(8)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "wolfwalker").toString()));

    /** Wandering traders of the 1.11 (see trader/): a villager walking to a wolfwalker village, and a wolfwalker walking to a vanilla one. */
    public static final RegistryObject<EntityType<com.example.wolfwalkers.entity.TravelingVillagerTrader>> TRAVELING_VILLAGER = ENTITIES.register("traveling_villager",
            () -> EntityType.Builder.of(com.example.wolfwalkers.entity.TravelingVillagerTrader::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(10)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "traveling_villager").toString()));

    public static final RegistryObject<EntityType<com.example.wolfwalkers.entity.WolfwalkerTrader>> WOLFWALKER_TRADER = ENTITIES.register("wolfwalker_trader",
            () -> EntityType.Builder.of(com.example.wolfwalkers.entity.WolfwalkerTrader::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .clientTrackingRange(10)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "wolfwalker_trader").toString()));

    public static final RegistryObject<EntityType<com.example.wolfwalkers.entity.Goose>> GOOSE = ENTITIES.register("goose",
            () -> EntityType.Builder.of(com.example.wolfwalkers.entity.Goose::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.0F)
                    .clientTrackingRange(10)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "goose").toString()));

    /** The wolf hunters: villagers who patrol the woods looking for wolves (see {@link WolfHunter}). */
    public static final RegistryObject<EntityType<WolfHunter>> WOLF_HUNTER = ENTITIES.register("wolf_hunter",
            () -> EntityType.Builder.of(WolfHunter::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build(new ResourceLocation(WolfwalkersMod.MODID, "wolf_hunter").toString()));
}
