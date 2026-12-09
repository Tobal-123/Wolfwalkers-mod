package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.block.FestiveMarkerBlock;
import com.example.wolfwalkers.block.BaubleBlock;
import com.example.wolfwalkers.block.FloorDecorBlock;
import com.example.wolfwalkers.block.GiftBoxBlock;
import com.example.wolfwalkers.block.PanDePascuaBlock;
import com.example.wolfwalkers.block.WallDecorBlock;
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

    // ---- Christmas decoration (v1.6). Everything here is obtained, crafted, traded and generated only in December. ----
    private static BlockBehaviour.Properties decor(SoundType sound) {
        return BlockBehaviour.Properties.of().strength(0.3F).noOcclusion().sound(sound);
    }

    public static final RegistryObject<Block> BAUBLE_RED = BLOCKS.register("christmas_bauble_red",
            () -> new BaubleBlock(decor(SoundType.GLASS)));
    public static final RegistryObject<Block> BAUBLE_GOLD = BLOCKS.register("christmas_bauble_gold",
            () -> new BaubleBlock(decor(SoundType.GLASS)));
    public static final RegistryObject<Block> BAUBLE_BLUE = BLOCKS.register("christmas_bauble_blue",
            () -> new BaubleBlock(decor(SoundType.GLASS)));

    /** A spruce wreath with three lit candles. Flame positions are in 1/16 block units. */
    public static final RegistryObject<Block> CHRISTMAS_CANDLES = BLOCKS.register("christmas_candles",
            () -> new FloorDecorBlock(decor(SoundType.WOOL).lightLevel(state -> 12), Block.box(1, 0, 1, 15, 10, 15),
                    new double[][]{{8.0D, 9.5D, 8.0D}, {5.5D, 7.5D, 6.0D}, {10.5D, 6.5D, 10.5D}}));

    public static final RegistryObject<Block> WOODEN_HORSE = BLOCKS.register("wooden_horse",
            () -> new FloorDecorBlock(decor(SoundType.WOOD), Block.box(3, 0, 0, 13, 16, 15)));
    public static final RegistryObject<Block> WOODEN_TRAIN = BLOCKS.register("wooden_train",
            () -> new FloorDecorBlock(decor(SoundType.WOOD), Block.box(3, 0, 0.5, 13, 12, 15)));
    public static final RegistryObject<Block> WOODEN_BLOCKS = BLOCKS.register("wooden_blocks",
            () -> new FloorDecorBlock(decor(SoundType.WOOD), Block.box(2, 0, 3, 14, 10, 14)));
    public static final RegistryObject<Block> NUTCRACKER = BLOCKS.register("nutcracker",
            () -> new FloorDecorBlock(decor(SoundType.WOOD), Block.box(3, 0, 4, 13, 16, 10)));

    public static final RegistryObject<Block> STOCKING_RED = BLOCKS.register("stocking_red",
            () -> new WallDecorBlock(decor(SoundType.WOOL), 4, 2, 13, 14, 15, 16));
    public static final RegistryObject<Block> STOCKING_GREEN = BLOCKS.register("stocking_green",
            () -> new WallDecorBlock(decor(SoundType.WOOL), 4, 2, 13, 14, 15, 16));
    public static final RegistryObject<Block> CHRISTMAS_GARLAND = BLOCKS.register("christmas_garland",
            () -> new WallDecorBlock(decor(SoundType.GRASS), 0, 8, 13, 16, 16, 16));

    public static final RegistryObject<Block> PAN_DE_PASCUA = BLOCKS.register("pan_de_pascua",
            () -> new PanDePascuaBlock(decor(SoundType.WOOL)));
}
