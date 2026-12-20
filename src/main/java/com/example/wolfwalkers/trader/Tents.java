package com.example.wolfwalkers.trader;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;

/**
 * Las carpas de los comerciantes. Se levantan por código (no hay archivo de estructura) y se recogen al marcharse.
 * Solo se colocan en aire o plantas, nunca sustituyen un bloque sólido, y al recoger solo se quita lo que sigue siendo
 * lo que se puso: si el jugador cambió algo, eso se respeta.
 *
 * Plano (x = ancho, z = fondo; la entrada mira a +z): carpa en A de 5 de ancho y 5 de largo con la cumbrera a 3 de alto,
 * y un puesto delante (z = 3) para exponer la mercancía.
 *  - Aldeana: lana roja y blanca a rayas, alfombra roja, barriles y faroles; un fardo de paja como cama.
 *  - Wolfwalker: pieles (lana marrón y gris), cumbrera de tronco de abeto, alfombra de musgo, tocones y una fogata.
 */
public final class Tents {
    private static final int WIDTH = 2, BACK = -2, FRONT = 4;   // lx en [-WIDTH, WIDTH], lz en [BACK, FRONT]
    private static final int MAX_FILL = 8;                      // como mucho 8 bloques de tierra para nivelar

    private Tents() { }

    private record Placed(int lx, int ly, int lz, BlockState state) { }

    private static Placed p(int lx, int ly, int lz, BlockState s) {
        return new Placed(lx, ly, lz, s);
    }

    private static BlockPos at(BlockPos base, Direction facing, int lx, int ly, int lz) {
        Direction right = facing.getClockWise();
        return base.offset(right.getStepX() * lx + facing.getStepX() * lz, ly, right.getStepZ() * lx + facing.getStepZ() * lz);
    }

    private static List<Placed> layout(boolean wolf, Direction facing) {
        List<Placed> l = new ArrayList<>();
        Block a = wolf ? Blocks.BROWN_WOOL : Blocks.RED_WOOL;
        Block b = wolf ? Blocks.GRAY_WOOL : Blocks.WHITE_WOOL;
        for (int lz = -2; lz <= 2; lz++) {
            BlockState stripe = ((lz & 1) == 0 ? a : b).defaultBlockState();
            l.add(p(-2, 0, lz, stripe));
            l.add(p(2, 0, lz, stripe));
            l.add(p(-1, 1, lz, stripe));
            l.add(p(1, 1, lz, stripe));
            l.add(p(0, 2, lz, wolf
                    ? Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, facing.getAxis())
                    : stripe));
        }
        BlockState back = a.defaultBlockState();
        l.add(p(-1, 0, -2, back));
        l.add(p(0, 0, -2, back));
        l.add(p(1, 0, -2, back));
        l.add(p(0, 1, -2, back));
        BlockState carpet = (wolf ? Blocks.MOSS_CARPET : Blocks.RED_CARPET).defaultBlockState();
        for (int lx = -1; lx <= 1; lx++) {
            for (int lz = -1; lz <= 1; lz++) {
                if (lz == -1 && lx != 0) continue;            // en esas dos casillas van el barril y la cama
                l.add(p(lx, 0, lz, carpet));
            }
        }
        l.add(p(-1, 0, -1, Blocks.BARREL.defaultBlockState()));
        l.add(p(1, 0, -1, Blocks.HAY_BLOCK.defaultBlockState()));
        // el puesto, delante de la entrada
        if (wolf) {
            l.add(p(-1, 0, 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
            l.add(p(1, 0, 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()));
            l.add(p(0, 0, 4, Blocks.CAMPFIRE.defaultBlockState()));
        } else {
            l.add(p(-1, 0, 3, Blocks.BARREL.defaultBlockState()));
            l.add(p(1, 0, 3, Blocks.BARREL.defaultBlockState()));
            l.add(p(-1, 1, 3, Blocks.LANTERN.defaultBlockState()));
            l.add(p(1, 1, 3, Blocks.LANTERN.defaultBlockState()));
        }
        l.add(p(0, 1, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)));
        return l;
    }

    // ---------------------------------------------------------------- levantar

    /** Busca un sitio llano cerca de {@code near} y levanta la carpa mirando hacia {@code lookAt}. */
    public static boolean pitch(ServerLevel level, TravelerState s, BlockPos near, BlockPos lookAt, boolean wolf) {
        if (s.hasTent()) return true;
        RandomSource random = level.random;
        for (int ring = 0; ring <= 6; ring++) {
            int count = ring == 0 ? 1 : 8;
            for (int i = 0; i < count; i++) {
                double angle = i / (double) count * Math.PI * 2.0D + random.nextDouble() * 0.4D;
                int x = near.getX() + (int) Math.round(Math.cos(angle) * ring * 3);
                int z = near.getZ() + (int) Math.round(Math.sin(angle) * ring * 3);
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                BlockPos base = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                Direction facing = Direction.getNearest(lookAt.getX() - x, 0.0D, lookAt.getZ() - z);
                List<Placed> cells = layout(wolf, facing);
                if (!fits(level, base, facing, cells)) continue;
                build(level, s, base, facing, cells);
                return true;
            }
        }
        return false;
    }

    private static boolean fits(ServerLevel level, BlockPos base, Direction facing, List<Placed> cells) {
        int fill = 0;
        for (int lx = -WIDTH; lx <= WIDTH; lx++) {
            for (int lz = BACK; lz <= FRONT; lz++) {
                BlockPos column = at(base, facing, lx, 0, lz);
                if (!level.hasChunkAt(column)) return false;
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
                if (top == base.getY() - 1) {
                    fill++;                                         // un escalón: se nivela con tierra
                } else if (top != base.getY()) {
                    return false;
                }
                BlockPos groundPos = new BlockPos(column.getX(), top - 1, column.getZ());
                BlockState ground = level.getBlockState(groundPos);
                if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, groundPos, Direction.UP)) return false;
            }
        }
        if (fill > MAX_FILL) return false;
        for (Placed c : cells) {
            BlockState now = level.getBlockState(at(base, facing, c.lx, c.ly, c.lz));
            if (!now.isAir() && !now.canBeReplaced()) return false;
        }
        return true;
    }

    private static void build(ServerLevel level, TravelerState s, BlockPos base, Direction facing, List<Placed> cells) {
        for (int lx = -WIDTH; lx <= WIDTH; lx++) {
            for (int lz = BACK; lz <= FRONT; lz++) {
                BlockPos column = at(base, facing, lx, 0, lz);
                BlockPos below = new BlockPos(column.getX(), base.getY() - 1, column.getZ());
                if (level.getBlockState(below).isAir() || level.getBlockState(below).canBeReplaced()) {
                    level.setBlock(below, Blocks.DIRT.defaultBlockState(), 3);   // el relleno se queda: es terreno
                }
            }
        }
        for (Placed c : cells) {
            BlockPos pos = at(base, facing, c.lx, c.ly, c.lz);
            level.setBlock(pos, c.state, 3);
            s.tentPos.add(pos.asLong());
            s.tentBlocks.add(BuiltInRegistries.BLOCK.getKey(c.state.getBlock()).toString());
        }
        s.tentSpot = at(base, facing, 0, 0, 0);
        s.stallSpot = at(base, facing, 0, 0, 3);
    }

    // ----------------------------------------------------------------- recoger

    /** Quita la carpa (lo último que se puso, primero, para que faroles y carteles no suelten objetos al caer). */
    public static void dismantle(ServerLevel level, TravelerState s) {
        for (int i = s.tentPos.size() - 1; i >= 0; i--) {
            BlockPos pos = BlockPos.of(s.tentPos.get(i));
            if (!level.hasChunkAt(pos)) continue;                 // fuera de los chunks cargados: queda como campamento abandonado
            Block expected = BuiltInRegistries.BLOCK.get(new ResourceLocation(s.tentBlocks.get(i)));
            if (level.getBlockState(pos).is(expected)) level.removeBlock(pos, false);
        }
        s.tentPos.clear();
        s.tentBlocks.clear();
        s.tentSpot = null;
        s.stallSpot = null;
    }
}
