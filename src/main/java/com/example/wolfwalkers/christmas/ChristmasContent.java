package com.example.wolfwalkers.christmas;

import com.example.wolfwalkers.registry.ModBlocks;
import com.example.wolfwalkers.registry.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import com.example.wolfwalkers.registry.ModItems;
import com.example.wolfwalkers.registry.ModSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Registro del contenido navideño, sobre los DeferredRegister que ya tiene el mod. */
public final class ChristmasContent {
    /** Todo lo que va a la pestaña creativa, en orden. */
    public static final List<RegistryObject<Item>> TAB = new ArrayList<>();

    private static final double[] WALL = {0, 2, 14, 16, 14, 16};
    private static final double[] SMALL = {5, 0, 5, 11, 12, 11};

    public static final RegistryObject<Block> HOLLY = deco("holly_bough", FestiveBlock.Kind.WALL, WALL, 0, 0);
    public static final RegistryObject<Block> IVY = deco("ivy_garland", FestiveBlock.Kind.WALL, WALL, 0, 0);
    public static final RegistryObject<Block> LAUREL = deco("laurel_bough", FestiveBlock.Kind.WALL, WALL, 0, 0);
    public static final RegistryObject<Block> WREATH = deco("door_wreath", FestiveBlock.Kind.WALL, new double[]{2, 2, 14, 14, 14, 16}, 0, 0);
    public static final RegistryObject<Block> STRAW_CROSS = deco("straw_cross", FestiveBlock.Kind.WALL, new double[]{3, 3, 15, 13, 13, 16}, 0, 0);
    public static final RegistryObject<Block> CANDLE = deco("christmas_candle", FestiveBlock.Kind.FLAME, SMALL, 13, 13);
    public static final RegistryObject<Block> CANDELABRUM = deco("iron_candelabrum", FestiveBlock.Kind.FLAME, new double[]{2, 0, 6, 14, 15, 10}, 15, 15);
    public static final RegistryObject<Block> CRIB = deco("crib", FestiveBlock.Kind.FLOOR, new double[]{1, 0, 3, 15, 10, 13}, 0, 0);
    public static final RegistryObject<Block> WOODEN_WREN = deco("wooden_wren", FestiveBlock.Kind.FLOOR, SMALL, 0, 0);
    public static final RegistryObject<Block> TABLE = block("rustic_table", () -> new TableBlock(wood()));
    public static final RegistryObject<Block> BENCH = block("rustic_bench",
            () -> new ChairBlock(wood(), new double[]{0, 0, 4, 16, 8, 12}));
    public static final RegistryObject<Block> CHAIR = block("rustic_chair",
            () -> new ChairBlock(wood(), new double[]{3, 0, 3, 13, 16, 13}));
    public static final RegistryObject<Block> YULE_LOG = deco("yule_log", FestiveBlock.Kind.FLAME, new double[]{0, 0, 4, 16, 8, 12}, 9, 14);
    public static final RegistryObject<Block> CELTIC_STONE = block("celtic_stone", () -> new FestiveBlock(
            BlockBehaviour.Properties.copy(Blocks.MOSSY_COBBLESTONE).noOcclusion(), FestiveBlock.Kind.STONE,
            new double[]{3, 0, 6, 13, 16, 10}, 0));
    public static final RegistryObject<Block> THATCH = block("thatch", () -> new RotatedPillarBlock(
            BlockBehaviour.Properties.copy(Blocks.HAY_BLOCK)));

    // figuras del pesebre
    public static final RegistryObject<Block> MARY = deco("nativity_mary", FestiveBlock.Kind.FLOOR, new double[]{3, 0, 3, 13, 16, 13}, 0, 0);
    public static final RegistryObject<Block> JOSEPH = deco("nativity_joseph", FestiveBlock.Kind.FLOOR, new double[]{3, 0, 3, 13, 16, 13}, 0, 0);
    public static final RegistryObject<Block> CHILD = deco("nativity_child", FestiveBlock.Kind.FLOOR, new double[]{2, 0, 3, 14, 10, 13}, 7, 0);
    public static final RegistryObject<Block> OX = deco("nativity_ox", FestiveBlock.Kind.FLOOR, new double[]{3, 0, 1, 13, 13, 15}, 0, 0);
    public static final RegistryObject<Block> DONKEY = deco("nativity_donkey", FestiveBlock.Kind.FLOOR, new double[]{3, 0, 1, 13, 14, 15}, 0, 0);
    public static final RegistryObject<Block> SHEEP = deco("nativity_sheep", FestiveBlock.Kind.FLOOR, new double[]{4, 0, 2, 12, 10, 14}, 0, 0);
    public static final RegistryObject<Block> STAR = deco("nativity_star", FestiveBlock.Kind.WALL, new double[]{2, 2, 14, 14, 14, 16}, 9, 0);

    public static final RegistryObject<EntityType<SeatEntity>> SEAT = ModEntities.ENTITIES.register("seat",
            () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC).sized(0.01F, 0.01F)
                    .noSave().noSummon().clientTrackingRange(10).build("seat"));

    public static final RegistryObject<Item> OAT_BREAD = food("oat_bread", 5, 0.6F, false);
    public static final RegistryObject<Item> BARLEY_BREAD = food("barley_bread", 5, 0.6F, false);
    public static final RegistryObject<Item> ROAST_GOOSE = food("roast_goose", 10, 0.8F, true);
    public static final RegistryObject<Item> RAW_GOOSE = food("raw_goose", 3, 0.3F, true);
    public static final RegistryObject<Item> RAW_ROAST_GOOSE = food("raw_roast_goose", 4, 0.3F, true);
    public static final RegistryObject<Item> MEAT_PIE = food("meat_pie", 8, 0.8F, true);
    public static final RegistryObject<Item> WALNUT = food("walnut", 2, 0.4F, false);
    public static final RegistryObject<Item> HAZELNUT = food("hazelnut", 2, 0.4F, false);
    public static final RegistryObject<Item> DRIED_FRUIT = food("dried_fruit", 3, 0.5F, false);
    public static final RegistryObject<Item> TURNIP = food("turnip", 3, 0.3F, false);

    public static final RegistryObject<SoundEvent> CAROL_HARP = ModSounds.register("christmas.carol_harp");
    public static final RegistryObject<SoundEvent> CAROL_FIDDLE = ModSounds.register("christmas.carol_fiddle");
    public static final RegistryObject<SoundEvent> CAROL_FLUTE = ModSounds.register("christmas.carol_flute");
    public static final RegistryObject<SoundEvent> CHURCH_BELLS = ModSounds.register("christmas.church_bells");
    public static final RegistryObject<SoundEvent> HEARTH_CHATTER = ModSounds.register("christmas.hearth_chatter");

    private ChristmasContent() { }

    /** Llamado desde el constructor del mod para que los campos estáticos se registren a tiempo. */
    public static void init() { }

    private static BlockBehaviour.Properties wood() {
        return BlockBehaviour.Properties.of().strength(0.6F).sound(SoundType.WOOD).noOcclusion().ignitedByLava();
    }

    private static RegistryObject<Block> deco(String name, FestiveBlock.Kind kind, double[] box, int light, double flameY) {
        return block(name, () -> {
            BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(0.6F)
                    .sound(SoundType.WOOD).noOcclusion().lightLevel(s -> light).ignitedByLava();
            if (kind == FestiveBlock.Kind.WALL) p.noCollission().sound(SoundType.GRASS);
            return new FestiveBlock(p, kind, box, flameY);
        });
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = ModBlocks.BLOCKS.register(name, supplier);
        TAB.add(ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    private static RegistryObject<Item> food(String name, int nutrition, float saturation, boolean meat) {
        RegistryObject<Item> item = ModItems.ITEMS.register(name, () -> {
            FoodProperties.Builder b = new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation);
            if (meat) b.meat();
            return new Item(new Item.Properties().food(b.build()));
        });
        TAB.add(item);
        return item;
    }
}
