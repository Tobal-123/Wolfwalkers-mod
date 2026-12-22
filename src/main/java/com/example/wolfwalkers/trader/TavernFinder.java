package com.example.wolfwalkers.trader;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.jetbrains.annotations.Nullable;

/** Busca una taberna ya generada cerca de un punto, sin cargar ni generar nada: solo mira los chunks que ya están. */
public final class TavernFinder {
    private TavernFinder() { }

    /** El centro de la taberna más cercana a menos de {@code chunks} chunks, o null. */
    @Nullable
    public static BlockPos nearest(ServerLevel level, BlockPos from, int chunks) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos here = new ChunkPos(from);
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -chunks; dx <= chunks; dx++) {
            for (int dz = -chunks; dz <= chunks; dz++) {
                ChunkPos c = new ChunkPos(here.x + dx, here.z + dz);
                if (!level.getChunkSource().hasChunk(c.x, c.z)) continue;
                for (StructureStart start : level.structureManager().startsForStructure(c, s -> isTavern(registry, s))) {
                    if (!start.isValid()) continue;
                    BlockPos center = start.getBoundingBox().getCenter();
                    double distance = center.distSqr(from);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = center;
                    }
                }
            }
        }
        return best;
    }

    /** ¿Está este punto dentro de una taberna generada? */
    public static boolean contains(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart start : level.structureManager().startsForStructure(new ChunkPos(pos), s -> isTavern(registry, s))) {
            if (start.isValid() && start.getBoundingBox().isInside(pos)) return true;
        }
        return false;
    }

    private static boolean isTavern(Registry<Structure> registry, Structure structure) {
        ResourceLocation key = registry.getKey(structure);
        return key != null && key.getNamespace().equals(WolfwalkersMod.MODID) && key.getPath().endsWith("_tavern");
    }
}
