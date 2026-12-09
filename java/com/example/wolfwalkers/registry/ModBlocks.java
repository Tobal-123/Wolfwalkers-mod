package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.block.FestiveMarkerBlock;
import com.example.wolfwalkers.block.GiftBoxBlock;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, WolfwalkersMod.MODID);

    /** A softly glowing forest flower; the base ingredient for the brooch and the salve. */
    public static final RegistryObject<Block> SPIRIT_BLOOM = BLOCKS.register("spirit_bloom",
            () -> new FlowerBlock(() -> MobEffects.NIGHT_VISION, 5,
                    BlockBehaviour.Properties.copy(Blocks.DANDELION)
                            .lightLevel(state -> 9)
                            .sound(SoundType.GRASS)));

    /** A wrapped Christmas present: right-click to open it. Found under the tree in the Wild Village. */
    public static final RegistryObject<Block> GIFT_BOX = BLOCKS.register("gift_box",
            () -> new GiftBoxBlock(BlockBehaviour.Properties.copy(Blocks.RED_WOOL).strength(0.4F)));

    /** Invisible Christmas decoration slot baked into the Wild Village (see FestiveDecorEvents). No item on purpose. */
    public static final RegistryObject<Block> FESTIVE_MARKER = BLOCKS.register("festive_marker",
            () -> new FestiveMarkerBlock(BlockBehaviour.Properties.of().noCollission().noOcclusion().noLootTable()));
}
