package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.totem.PackTotemBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, WolfwalkersMod.MODID);

    public static final RegistryObject<BlockEntityType<PackTotemBlockEntity>> PACK_TOTEM = TYPES.register("pack_totem",
            () -> BlockEntityType.Builder.of(PackTotemBlockEntity::new, ModBlocks.PACK_TOTEM.get()).build(null));
}
