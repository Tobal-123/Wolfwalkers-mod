package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfHunter;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.registry.ModEntities;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(
        modid = WolfwalkersMod.MODID,
        bus = Mod.EventBusSubscriber.Bus.MOD
)
public class ModBusEvents {

    private static final TagKey<Block> WOLVES_SPAWNABLE_ON =
            BlockTags.create(new ResourceLocation(
                    WolfwalkersMod.MODID,
                    "wolves_spawnable_on"
            ));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.SPIRIT_WOLF.get(), Wolf.createAttributes().build());
        event.put(ModEntities.WILD_WOLF.get(), Wolf.createAttributes().build());
        event.put(ModEntities.WOLFWALKER.get(), WolfwalkerNpc.createAttributes().build());
        event.put(ModEntities.WOLF_HUNTER.get(), WolfHunter.createAttributes().build());

        event.put(
                ModEntities.TRAVELING_VILLAGER.get(),
                net.minecraft.world.entity.npc.Villager.createAttributes().build()
        );

        event.put(
                ModEntities.WOLFWALKER_TRADER.get(),
                WolfwalkerNpc.createAttributes().build()
        );
    }

    @SubscribeEvent
    public static void spawnPlacements(SpawnPlacementRegisterEvent event) {

        // Spirit Wolf
        event.register(
                ModEntities.SPIRIT_WOLF.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.OR
        );

        // Wild Wolf
        event.register(
                ModEntities.WILD_WOLF.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules,
                SpawnPlacementRegisterEvent.Operation.OR
        );

        // Vanilla Wolf
        // REPLACE evita el error de registro en Forge 1.20.1.
        // Esta regla personalizada sustituye las condiciones vanilla.
        event.register(
                EntityType.WOLF,
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) ->
                        level.getBlockState(pos.below()).is(WOLVES_SPAWNABLE_ON)
                                && level.getRawBrightness(pos, 0) > 8,
                SpawnPlacementRegisterEvent.Operation.REPLACE
        );

        // Wolf Hunter
        // Conserva sus reglas de aparición personalizadas.
        event.register(
                ModEntities.WOLF_HUNTER.get(),
                SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WolfHunter::checkSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE
        );
    }
}
