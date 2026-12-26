package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Aldeas subterráneas: torre de escalera hasta la superficie y sonidos de vida cotidiana. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class CaveVillageLife {
    private static final int FLAGS = 2;

    private CaveVillageLife() { }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 100 != 0) return;
        ServerLevel level = event.getServer().overworld();
        for (ServerPlayer player : level.players()) {
            StructureStart start = caveVillageNear(level, player.blockPosition());
            if (start == null) continue;
            CaveVillageData data = CaveVillageData.get(level);
            long key = start.getChunkPos().toLong();
            if (!data.done.contains(key) && buildStairs(level, start)) {
                data.done.add(key);
                data.setDirty();
            }
            if (start.getBoundingBox().isInside(player.blockPosition())) ambience(level, player);
        }
    }

    private static StructureStart caveVillageNear(ServerLevel level, BlockPos pos) {
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Structure village = registry.get(new ResourceLocation(WolfwalkersMod.MODID, "cave_village"));
        if (village == null) return null;
        ChunkPos here = new ChunkPos(pos);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (!level.getChunkSource().hasChunk(here.x + dx, here.z + dz)) continue;
                for (StructureStart start : level.structureManager()
                        .startsForStructure(new ChunkPos(here.x + dx, here.z + dz), s -> s == village)) {
                    if (start.isValid()) return start;
                }
            }
        }
        return null;
    }

    /**
     * Levanta la escalera en una esquina de la plaza (la primera pieza) que no tenga otra recámara encima.
     * Devuelve false solo si hay que reintentar porque faltan chunks por cargar.
     */
    private static boolean buildStairs(ServerLevel level, StructureStart start) {
        List<StructurePiece> pieces = start.getPieces();
        BoundingBox plaza = pieces.get(0).getBoundingBox();
        int[][] corners = {
                {plaza.minX() + 4, plaza.minZ() + 4}, {plaza.maxX() - 4, plaza.minZ() + 4},
                {plaza.minX() + 4, plaza.maxZ() - 4}, {plaza.maxX() - 4, plaza.maxZ() - 4}};

        for (int[] c : corners) {
            int x = c[0], z = c[1];
            BoundingBox column = new BoundingBox(x - R, plaza.maxY() + 1, z - R, x + R, level.getMaxBuildHeight() - 1, z + 2);
            if (pieces.stream().skip(1).anyMatch(p -> p.getBoundingBox().intersects(column))) continue;
            for (int cx = (x - R - 1) >> 4; cx <= (x + R + 1) >> 4; cx++) {
                for (int cz = (z - R - 1) >> 4; cz <= (z + R + 1) >> 4; cz++) {
                    if (!level.getChunkSource().hasChunk(cx, cz)) return false;
                }
            }
            int surface = level.getMinBuildHeight();
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    surface = Math.max(surface, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz));
                }
            }
            if (surface <= plaza.maxY() + 1 || surface + 8 >= level.getMaxBuildHeight()) continue;
            if (blocksDoor(level, plaza, x, z)) continue;
            // la puerta de abajo mira hacia el centro de la plaza
            boolean doorSouth = z < plaza.getCenter().getZ();
            clearOfTower(level, plaza, x, z);
            carve(level, x, plaza.minY() + 1, z, surface, doorSouth);
            return true;
        }
        return true;    // ninguna esquina sirve: no insistir
    }

    /** La torre queda pegada a dos muros de la plaza: ninguno puede tener ahí una puerta, gire como gire la plaza. */
    private static boolean blocksDoor(ServerLevel level, BoundingBox plaza, int x, int z) {
        int wallX = x < plaza.getCenter().getX() ? plaza.minX() : plaza.maxX();
        int wallZ = z < plaza.getCenter().getZ() ? plaza.minZ() : plaza.maxZ();
        int y = plaza.minY() + 1;
        for (int k = -R; k <= R; k++) {
            if (level.getBlockState(new BlockPos(wallX, y, z + k)).isAir()
                    || level.getBlockState(new BlockPos(x + k, y, wallZ)).isAir()) return true;
        }
        return false;
    }

    /** Radio exterior de la torre: ocupa 7 x 7 con las esquinas recortadas. */
    private static final int R = 3;

    /** Las 16 casillas exteriores de la huella (anillo de 5 x 5), en orden de giro. */
    private static final int[][] OUTER = {
            {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2}, {2, -1}, {2, 0}, {2, 1},
            {2, 2}, {1, 2}, {0, 2}, {-1, 2}, {-2, 2}, {-2, 1}, {-2, 0}, {-2, -1}};

    /**
     * floor = primera capa de aire de la plaza; top = altura a la que se pisa en la superficie.
     * Torre octogonal con entramado de madera, escalera ancha de medias losas (8 bloques por vuelta),
     * barandilla de adobe alrededor de un mástil central y un templete con tejado a cuatro aguas arriba.
     */
    private static void carve(ServerLevel level, int x, int floor, int z, int top, boolean doorSouth) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState post = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

        for (int y = floor; y <= top + 3; y++) {
            boolean beam = (y - floor) % 6 == 5 || y == top + 3;
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    int ax = Math.abs(dx), az = Math.abs(dz);
                    if (ax == R && az == R) continue;                 // esquinas recortadas
                    boolean wall = ax == R || az == R;
                    BlockState state = air;
                    if (wall) {
                        boolean timber = Math.min(ax, az) == 2;       // los ocho montantes
                        if (timber) state = post;
                        else if (beam) state = Blocks.SPRUCE_PLANKS.defaultBlockState();
                        else if (y >= top) state = y == top ? Blocks.MOSSY_COBBLESTONE_WALL.defaultBlockState() : air;
                        else state = masonry(x + dx, y, z + dz, y - floor);
                        // luz empotrada: un punto cálido por pared, alternando de cara cada pocos bloques
                        if (!timber && !beam && y < top && (dx == 0 || dz == 0) && (y - floor) % 6 == 2
                                && ((y - floor) / 6 % 2 == 0) == (dx == 0)) {
                            state = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
                        }
                    } else if (dx == 0 && dz == 0) {
                        state = post;
                    }
                    level.setBlock(new BlockPos(x + dx, y, z + dz), state, FLAGS);
                }
            }
        }

        // el primer escalón queda justo detrás de la puerta de abajo
        int first = doorSouth ? 10 : 2;
        int steps = 2 * (top - floor);
        for (int i = 0; i < steps; i++) {
            int[] c = OUTER[(first + i) % 16];
            int y = floor + i / 2;
            BlockState slab = Blocks.SPRUCE_SLAB.defaultBlockState()
                    .setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP);
            level.setBlock(new BlockPos(x + c[0], y, z + c[1]), slab, FLAGS);
            if (i % 2 == 0) {       // zanca de adobe y barandilla junto al mástil
                int ix = Integer.signum(c[0]), iz = Integer.signum(c[1]);
                level.setBlock(new BlockPos(x + ix, y, z + iz), Blocks.MUD_BRICKS.defaultBlockState(), FLAGS);
                level.setBlock(new BlockPos(x + ix, y + 1, z + iz), Blocks.MUD_BRICK_WALL.defaultBlockState(), FLAGS);
                if (i % 16 == 12) {
                    level.setBlock(new BlockPos(x + ix, y - 1, z + iz),
                            Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), FLAGS);
                }
            }
        }

        // arco de entrada abajo, hacia la plaza
        int side = doorSouth ? R : -R;
        for (int dx = -1; dx <= 1; dx++) {
            for (int y = floor; y <= floor + 2; y++) level.setBlock(new BlockPos(x + dx, y, z + side), air, FLAGS);
        }
        for (int dx : new int[]{-1, 1}) {       // dovelas: escaleras invertidas en las dos esquinas del arco
            level.setBlock(new BlockPos(x + dx, floor + 2, z + side), Blocks.MUD_BRICK_STAIRS.defaultBlockState()
                    .setValue(StairBlock.HALF, Half.TOP)
                    .setValue(StairBlock.FACING, dx < 0 ? Direction.WEST : Direction.EAST), FLAGS);
        }

        // salida arriba, junto al último escalón, con un porche apoyado en el terreno
        int[] last = OUTER[(first + steps - 1) % 16];
        int outX = Math.abs(last[0]) == 2 ? Integer.signum(last[0]) : 0;
        int outZ = outX == 0 ? Integer.signum(last[1]) : 0;
        int doorX = x + last[0] + outX, doorZ = z + last[1] + outZ;
        for (int y = top; y <= top + 2; y++) level.setBlock(new BlockPos(doorX, y, doorZ), air, FLAGS);
        for (int y = top - 1; y >= top - 8; y--) {
            BlockPos step = new BlockPos(doorX + outX, y, doorZ + outZ);
            if (!level.getBlockState(step).canBeReplaced()) break;
            level.setBlock(step, Blocks.COBBLESTONE.defaultBlockState(), FLAGS);
        }
        // tope junto a la salida: sin él se podría caer por el hueco de la última vuelta
        int[] beyond = OUTER[(first + steps) % 16];
        level.setBlock(new BlockPos(x + beyond[0], top, z + beyond[1]), Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);

        roof(level, x, top + 4, z);

        for (int[] corner : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
            // abajo: contrafuertes que asientan la torre en la plaza
            for (int y = floor; y <= floor + 2; y++) {
                level.setBlock(new BlockPos(x + corner[0], y, z + corner[1]),
                        (y == floor + 2 ? Blocks.MUD_BRICK_WALL : Blocks.PACKED_MUD).defaultBlockState(), FLAGS);
            }
            // arriba: faroles que señalan la entrada
            BlockPos lamp = new BlockPos(x + corner[0], top, z + corner[1]);
            if (!level.getBlockState(lamp).canBeReplaced() || level.getBlockState(lamp.below()).canBeReplaced()) continue;
            level.setBlock(lamp, Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);
            level.setBlock(lamp.above(), Blocks.LANTERN.defaultBlockState(), FLAGS);
        }
    }

    /** Mampostería irregular pero fija: base de piedra musgosa y adobe con parches. */
    private static BlockState masonry(int x, int y, int z, int height) {
        int n = Math.floorMod(x * 73428767 ^ y * 912931 ^ z * 42317861, 100);
        if (height == 0 || (height == 1 && n < 45)) {
            return (n % 2 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE).defaultBlockState();
        }
        if (n < 18) return Blocks.PACKED_MUD.defaultBlockState();
        if (n < 24) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        return Blocks.MUD_BRICKS.defaultBlockState();
    }

    /** Tejado a cuatro aguas con alero, en tres alturas, y un farol colgado del remate. */
    private static void roof(ServerLevel level, int x, int y, int z) {
        for (int layer = 0; layer < 3; layer++) {
            int r = R - layer;
            for (int k = -r + 1; k < r; k++) {
                stair(level, x + k, y + layer, z - r, Direction.SOUTH);
                stair(level, x + k, y + layer, z + r, Direction.NORTH);
                stair(level, x - r, y + layer, z + k, Direction.EAST);
                stair(level, x + r, y + layer, z + k, Direction.WEST);
            }
            for (int[] c : new int[][]{{-r, -r}, {r, -r}, {-r, r}, {r, r}}) {
                level.setBlock(new BlockPos(x + c[0], y + layer, z + c[1]), Blocks.SPRUCE_SLAB.defaultBlockState(), FLAGS);
            }
        }
        BlockPos cap = new BlockPos(x, y + 2, z);
        level.setBlock(cap, Blocks.SPRUCE_PLANKS.defaultBlockState(), FLAGS);
        level.setBlock(cap.above(), Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);
        level.setBlock(cap.below(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), FLAGS);
    }

    private static void stair(ServerLevel level, int x, int y, int z, Direction facing) {
        level.setBlock(new BlockPos(x, y, z), Blocks.SPRUCE_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, facing), FLAGS);
    }

    /** Vecinos y gatos que estén donde va a levantarse la torre pasan antes a suelo firme de la plaza. */
    private static void clearOfTower(ServerLevel level, BoundingBox plaza, int x, int z) {
        int floor = plaza.minY() + 1;
        AABB tower = new AABB(x - R, floor, z - R, x + R + 1, plaza.maxY(), z + R + 1);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, tower,
                m -> m instanceof WolfwalkerNpc || m instanceof Cat)) {
            BlockPos spot = safeSpot(level, plaza.getCenter().getX(), floor, plaza.getCenter().getZ(), tower);
            if (spot != null) {
                mob.getNavigation().stop();
                mob.teleportTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D);
            }
        }
    }

    /** La casilla libre más cercana al centro: suelo entero debajo (ni escaleras ni losas) y dos de aire. */
    private static BlockPos safeSpot(ServerLevel level, int cx, int y, int cz, AABB avoid) {
        for (int r = 2; r <= 9; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                    if (avoid.contains(p.getX() + 0.5D, p.getY(), p.getZ() + 0.5D)) continue;
                    if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                            && level.getBlockState(p.below()).isCollisionShapeFullBlock(level, p.below())) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    /** Cada pocos segundos, un ruido de faena cerca de algún vecino. */
    private static void ambience(ServerLevel level, ServerPlayer player) {
        List<WolfwalkerNpc> people = level.getEntitiesOfClass(WolfwalkerNpc.class,
                new AABB(player.blockPosition()).inflate(20, 6, 20));
        if (people.isEmpty() || level.random.nextInt(2) != 0) return;
        WolfwalkerNpc someone = people.get(level.random.nextInt(people.size()));
        SoundEvent sound = switch (level.random.nextInt(6)) {
            case 0 -> SoundEvents.ANVIL_LAND;
            case 1 -> SoundEvents.VILLAGER_WORK_TOOLSMITH;
            case 2 -> SoundEvents.VILLAGER_WORK_BUTCHER;
            case 3 -> SoundEvents.VILLAGER_WORK_SHEPHERD;
            case 4 -> SoundEvents.VILLAGER_WORK_LIBRARIAN;
            default -> SoundEvents.WOLF_AMBIENT;
        };
        level.playSound(null, someone.blockPosition(), sound, SoundSource.NEUTRAL,
                sound == SoundEvents.ANVIL_LAND ? 0.15F : 0.6F, 0.9F + level.random.nextFloat() * 0.2F);
    }
}
