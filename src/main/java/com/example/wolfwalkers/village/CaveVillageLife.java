package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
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

/** Aldeas subterráneas: escalera de caracol hasta la superficie y sonidos de vida cotidiana. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class CaveVillageLife {
    /** Las ocho casillas alrededor del pilar central, en orden de giro. */
    private static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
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
                {plaza.minX() + 3, plaza.minZ() + 3}, {plaza.maxX() - 3, plaza.minZ() + 3},
                {plaza.minX() + 3, plaza.maxZ() - 3}, {plaza.maxX() - 3, plaza.maxZ() - 3}};

        for (int[] c : corners) {
            int x = c[0], z = c[1];
            BoundingBox column = new BoundingBox(x - 2, plaza.maxY() + 1, z - 2, x + 2, level.getMaxBuildHeight() - 1, z + 2);
            if (pieces.stream().skip(1).anyMatch(p -> p.getBoundingBox().intersects(column))) continue;
            for (int cx = (x - 3) >> 4; cx <= (x + 3) >> 4; cx++) {
                for (int cz = (z - 3) >> 4; cz <= (z + 3) >> 4; cz++) {
                    if (!level.getChunkSource().hasChunk(cx, cz)) return false;
                }
            }
            int surface = level.getMinBuildHeight();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    surface = Math.max(surface, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz));
                }
            }
            if (surface <= plaza.maxY() + 1 || surface + 5 >= level.getMaxBuildHeight()) continue;
            if (blocksDoor(level, plaza, x, z)) continue;
            // la puerta de abajo mira hacia el centro de la plaza
            boolean doorSouth = z < plaza.getCenter().getZ();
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
        for (int k = -2; k <= 2; k++) {
            if (level.getBlockState(new BlockPos(wallX, y, z + k)).isAir()
                    || level.getBlockState(new BlockPos(x + k, y, wallZ)).isAir()) return true;
        }
        return false;
    }

    /** floor = primera capa de aire de la plaza; top = altura a la que se pisa en la superficie. */
    private static void carve(ServerLevel level, int x, int floor, int z, int top, boolean doorSouth) {
        BlockState wall = Blocks.MUD_BRICKS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState pillar = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();

        // tubo de 5x5 con pilar central, rematado por una caseta de 3 bloques de alto
        for (int y = floor; y <= top + 3; y++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean edge = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    BlockState state = y == top + 3 || edge ? wall : (dx == 0 && dz == 0 ? pillar : air);
                    level.setBlock(new BlockPos(x + dx, y, z + dz), state, FLAGS);
                }
            }
        }

        // medias losas: se sube andando, sin saltar
        int first = doorSouth ? 5 : 1;
        int steps = 2 * (top - floor);
        for (int i = 0; i < steps; i++) {
            int[] r = RING[(first + i) % 8];
            BlockState slab = Blocks.SPRUCE_SLAB.defaultBlockState()
                    .setValue(SlabBlock.TYPE, i % 2 == 0 ? SlabType.BOTTOM : SlabType.TOP);
            level.setBlock(new BlockPos(x + r[0], floor + i / 2, z + r[1]), slab, FLAGS);
            if (i % 16 == 8) {      // un farol colgado bajo la escalera de la vuelta de arriba
                BlockPos lamp = new BlockPos(x + r[0], floor + i / 2 - 1, z + r[1]);
                level.setBlock(lamp, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true), FLAGS);
            }
        }

        // puerta de abajo
        int side = doorSouth ? 2 : -2;
        for (int y = floor; y <= floor + 2; y++) level.setBlock(new BlockPos(x, y, z + side), air, FLAGS);

        // puerta de arriba, junto al último escalón, con un umbral apoyado en el terreno
        int[] last = RING[(first + steps - 1) % 8];
        int outX = last[0] == 0 || last[1] != 0 ? 0 : last[0];
        int outZ = outX == 0 ? last[1] : 0;
        int doorX = x + last[0] + outX, doorZ = z + last[1] + outZ;
        for (int y = top; y <= top + 2; y++) level.setBlock(new BlockPos(doorX, y, doorZ), air, FLAGS);
        for (int y = top - 1; y >= top - 8; y--) {
            BlockPos step = new BlockPos(doorX + outX, y, doorZ + outZ);
            if (!level.getBlockState(step).canBeReplaced()) break;
            level.setBlock(step, Blocks.COBBLESTONE.defaultBlockState(), FLAGS);
        }
        for (int[] corner : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {   // faroles que señalan la entrada
            BlockPos post = new BlockPos(x + corner[0], top, z + corner[1]);
            if (!level.getBlockState(post).canBeReplaced() || level.getBlockState(post.below()).canBeReplaced()) continue;
            level.setBlock(post, Blocks.SPRUCE_FENCE.defaultBlockState(), FLAGS);
            level.setBlock(post.above(), Blocks.LANTERN.defaultBlockState(), FLAGS);
        }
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
