package com.example.wolfwalkers.christmas;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Coloca el mercado y adorna puertas y ventanas UNA vez por aldea, solo en huecos de aire: no rompe ni sustituye nada de
 * lo que ya había, y lo colocado se queda. Solo en el Overworld.
 */
final class ChristmasDecorator {
    private static final int RADIUS = 24;

    private ChristmasDecorator() { }

    /** La aldea ya decorada a menos de 64 bloques, o null. */
    static Long knownVillage(ChristmasVillages data, BlockPos pos) {
        for (Long key : data.villages.keySet()) {
            if (BlockPos.of(key).distSqr(pos) < 64 * 64) return key;
        }
        return null;
    }

    static void decorate(ServerLevel level, ChristmasVillages data, BlockPos center) {
        if (!level.hasChunksAt(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) return;
        List<BlockPos> placed = new ArrayList<>();
        market(level, placed, center);
        houses(level, placed, center);
        data.villages.put(center.asLong(), (placed.isEmpty() ? center : placed.get(0)).asLong());
        data.setDirty();
    }

    // ---------------------------------------------------------------- mercado
    private static void market(ServerLevel level, List<BlockPos> placed, BlockPos center) {
        // el primer bloque es el hogar: allí se reúne la gente
        List<Block> stalls = List.of(Blocks.CAMPFIRE, get(ChristmasContent.TABLE), get(ChristmasContent.BENCH),
                get(ChristmasContent.YULE_LOG), get(ChristmasContent.BENCH), get(ChristmasContent.TABLE),
                get(ChristmasContent.CRIB), get(ChristmasContent.CANDELABRUM), get(ChristmasContent.WOODEN_WREN),
                get(ChristmasContent.TABLE), get(ChristmasContent.CANDELABRUM), get(ChristmasContent.CELTIC_STONE),
                get(ChristmasContent.CHAIR), get(ChristmasContent.CHAIR), get(ChristmasContent.CHAIR));
        int next = 0;
        for (int r = 4; r <= 10 && next < stalls.size(); r += 2) {
            for (int i = 0; i < 12 && next < stalls.size(); i++) {
                double a = Math.PI * 2 * i / 12 + r;
                BlockPos ground = center.offset((int) Math.round(Math.cos(a) * r), 0, (int) Math.round(Math.sin(a) * r));
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ground);
                if (Math.abs(pos.getY() - center.getY()) > 4 || !free(level, pos) || !free(level, pos.above())
                        || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
                Block block = stalls.get(next++);
                Direction facing = Direction.getNearest(center.getX() - pos.getX(), 0, center.getZ() - pos.getZ());
                BlockState state = block.defaultBlockState();
                if (block instanceof FestiveBlock) state = state.setValue(FestiveBlock.FACING, facing);
                put(level, placed, pos, state);
                if (block == get(ChristmasContent.TABLE)) {
                    if (next % 2 == 0) {
                        put(level, placed, pos.above(), get(ChristmasContent.CANDLE).defaultBlockState());
                    } else {   // una mesa servida
                        put(level, placed, pos, state.setValue(TableBlock.DISH, 1 + level.random.nextInt(8)));
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- puertas y ventanas
    private static void houses(ServerLevel level, List<BlockPos> placed, BlockPos center) {
        int wreaths = 0, candles = 0;
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-RADIUS, -4, -RADIUS), center.offset(RADIUS, 8, RADIUS))) {
            BlockState state = level.getBlockState(p);
            if (wreaths < 10 && state.is(BlockTags.WOODEN_DOORS)
                    && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
                Direction out = state.getValue(DoorBlock.FACING).getOpposite();
                BlockPos front = p.relative(out).immutable();
                if (hang(level, placed, front, out, ChristmasContent.WREATH)) wreaths++;
                hang(level, placed, front.relative(out.getClockWise()), out,
                        wreaths % 2 == 0 ? ChristmasContent.HOLLY : ChristmasContent.LAUREL);
                hang(level, placed, front.relative(out.getCounterClockWise()), out, ChristmasContent.IVY);
            } else if (candles < 8 && state.getBlock() instanceof IronBarsBlock) {   // los cristales también lo son
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockPos in = p.relative(d).immutable();
                    // por dentro (sin cielo) y sobre algo firme
                    if (!free(level, in) || level.canSeeSky(in)) continue;
                    BlockPos under = in.below();
                    if (!level.getBlockState(under).isFaceSturdy(level, under, Direction.UP)) {
                        // sin alféizar: una mesita bajo la ventana, si hay suelo y no estorba a una puerta
                        if (!free(level, under) || !level.getBlockState(under.below()).isFaceSturdy(level, under.below(), Direction.UP)
                                || nextToDoor(level, under)) continue;
                        put(level, placed, under, get(ChristmasContent.TABLE).defaultBlockState());
                    }
                    put(level, placed, in, get(ChristmasContent.CANDLE).defaultBlockState());
                    candles++;
                    break;
                }
            }
        }
    }

    private static boolean nextToDoor(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).getBlock() instanceof DoorBlock) return true;
        }
        return false;
    }

    private static boolean hang(ServerLevel level, List<BlockPos> placed, BlockPos pos, Direction facing, RegistryObject<Block> block) {
        BlockState state = get(block).defaultBlockState().setValue(FestiveBlock.FACING, facing);
        if (!free(level, pos) || !state.canSurvive(level, pos)) return false;
        put(level, placed, pos, state);
        return true;
    }

    private static Block get(RegistryObject<Block> block) {
        return block.get();
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isAir();
    }

    private static void put(ServerLevel level, List<BlockPos> placed, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_ALL);
        placed.add(pos.immutable());
    }
}
