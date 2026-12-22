package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.block.PanDePascuaBlock;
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

    /** A bed of straw for wolves (see UseBedGoal). */
    public static final RegistryObject<Block> STRAW_BED = BLOCKS.register("straw_bed",
            () -> new com.example.wolfwalkers.totem.StrawBedBlock(BlockBehaviour.Properties.copy(Blocks.HAY_BLOCK)
                    .strength(0.4F).noOcclusion()));

    /** The Pack Totem: ceremonial pillar, centre of the pack's progression. */
    public static final RegistryObject<Block> PACK_TOTEM = BLOCKS.register("pack_totem",
            () -> new com.example.wolfwalkers.totem.PackTotemBlock(BlockBehaviour.Properties.copy(Blocks.OAK_PLANKS)
                    .strength(3.0F, 1200.0F).lightLevel(state -> 6)));

    /** The chess board of the two cultures (see chess/). Keeps its game when picked up (loot table copies the block entity). */
    public static final RegistryObject<Block> CHESS_BOARD = BLOCKS.register("chess_board",
            () -> new com.example.wolfwalkers.chess.ChessBoardBlock(BlockBehaviour.Properties.of()
                    .strength(0.6F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));

    /** Marks the beds and doors of tavern rooms (see tavern/). No item: it only comes with the structure. */
    public static final RegistryObject<Block> TAVERN_ROOM_FLOOR = BLOCKS.register("tavern_room_floor",
            () -> new com.example.wolfwalkers.tavern.TavernRoomFloorBlock(BlockBehaviour.Properties.of()
                    .strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.WOOD)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    /** The Christmas fruit bread, placed like a cake with 6 slices. */
    public static final RegistryObject<Block> PAN_DE_PASCUA = BLOCKS.register("pan_de_pascua",
            () -> new PanDePascuaBlock(BlockBehaviour.Properties.copy(Blocks.CAKE)));
}
