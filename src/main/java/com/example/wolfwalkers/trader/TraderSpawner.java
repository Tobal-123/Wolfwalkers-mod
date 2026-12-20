package com.example.wolfwalkers.trader;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.TravelingVillagerTrader;
import com.example.wolfwalkers.entity.WolfwalkerTrader;
import com.example.wolfwalkers.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Decide cuándo llega un comerciante a la aldea que visita un jugador. Es deliberadamente raro:
 *  - un chequeo cada 10 segundos, con 1 posibilidad entre 6, y solo por la mañana;
 *  - como mucho un comerciante por aldea a la vez, y una aldea no vuelve a recibir visita hasta pasados 2 días de Minecraft;
 *  - como mucho 3 comerciantes activos por mundo y 5 minutos entre uno y otro.
 * Una aldea Wolfwalker recibe a un comerciante aldeano (que viene de una aldea vanilla) y una aldea vanilla a un
 * Wolfwalker (que viene de una aldea Wolfwalker). Aparece en el borde de la zona cargada, del lado de su aldea de origen,
 * y recorre a pie el camino hasta el destino.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class TraderSpawner {
    private static final int INTERVAL = 200, CHANCE = 6;
    private static final long VISIT_COOLDOWN = 48_000L, GLOBAL_COOLDOWN = 6_000L, ACTIVE_TICKS = 96_000L;
    private static final int MAX_ACTIVE = 3;
    private static final TagKey<Structure> WOLF_VILLAGES =
            TagKey.create(Registries.STRUCTURE, new ResourceLocation(WolfwalkersMod.MODID, "wolfwalker_villages"));

    private TraderSpawner() { }

    private record Village(long key, BlockPos center, boolean wolfwalkers) { }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || level.getGameTime() % INTERVAL != 0 || level.players().isEmpty()) return;
        long time = level.getDayTime() % 24000L;
        if (time < 500L || time > 9000L) return;
        if (level.random.nextInt(CHANCE) != 0) return;

        long now = level.getGameTime();
        TraderData data = TraderData.get(level);
        if (now - data.lastSpawn() < GLOBAL_COOLDOWN || data.activeCount(now) >= MAX_ACTIVE) return;

        List<ServerPlayer> players = level.players().stream().filter(p -> !p.isSpectator()).toList();
        if (players.isEmpty()) return;
        ServerPlayer player = players.get(level.random.nextInt(players.size()));
        Village village = villageAt(level, player.blockPosition());
        if (village == null) return;
        if (data.isActive(village.key, now) || now - data.lastVisit(village.key, -VISIT_COOLDOWN) < VISIT_COOLDOWN) return;

        BlockPos origin = originOf(level, data, village, now);
        spawn(level, data, village, origin, now);
    }

    // --------------------------------------------------------------- aldeas

    @Nullable
    private static Village villageAt(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos here = new ChunkPos(pos);
        Village best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                ChunkPos c = new ChunkPos(here.x + dx, here.z + dz);
                if (!level.getChunkSource().hasChunk(c.x, c.z)) continue;
                for (StructureStart start : level.structureManager().startsForStructure(c, s -> isTarget(registry, s))) {
                    if (!start.isValid()) continue;
                    BoundingBox box = start.getBoundingBox();
                    if (!box.inflatedBy(24).isInside(pos)) continue;
                    double distance = box.getCenter().distSqr(pos);
                    if (distance < bestDistance) {
                        ResourceLocation key = registry.getKey(start.getStructure());
                        bestDistance = distance;
                        best = new Village(start.getChunkPos().toLong(), box.getCenter(),
                                key != null && key.getNamespace().equals(WolfwalkersMod.MODID));
                    }
                }
            }
        }
        return best;
    }

    /** Aldeas vanilla (no ruinas) y aldeas Wolfwalker de superficie (la aldea de cueva queda fuera: la ruta es a pie). */
    private static boolean isTarget(Registry<Structure> registry, Structure structure) {
        ResourceLocation key = registry.getKey(structure);
        if (key == null || key.getPath().contains("ruin")) return false;
        if (key.getNamespace().equals(WolfwalkersMod.MODID)) return key.getPath().equals("wild_village");
        return registry.wrapAsHolder(structure).is(StructureTags.VILLAGE);
    }

    /** La aldea de la otra cultura más cercana (hasta 24 chunks). Se busca una sola vez por aldea y se recuerda una semana. */
    @Nullable
    private static BlockPos originOf(ServerLevel level, TraderData data, Village village, long now) {
        long[] cached = data.origin(village.key);
        if (cached != null && now - cached[1] < 168_000L) {
            return cached[0] == Long.MIN_VALUE ? null : BlockPos.of(cached[0]);
        }
        BlockPos found = null;
        try {
            found = level.findNearestMapStructure(village.wolfwalkers ? StructureTags.VILLAGE : WOLF_VILLAGES,
                    village.center, 24, false);
        } catch (RuntimeException ignored) {
            // sin origen conocido: el viajero viene "de lejos"
        }
        if (found != null && found.distSqr(village.center) < 96.0D * 96.0D) found = null;   // demasiado cerca para ser un viaje
        data.setOrigin(village.key, found == null ? Long.MIN_VALUE : found.asLong(), now);
        return found;
    }

    // --------------------------------------------------------------- aparición

    private static void spawn(ServerLevel level, TraderData data, Village village, @Nullable BlockPos origin, long now) {
        RandomSource random = level.random;
        double baseAngle = origin != null
                ? Math.atan2(origin.getZ() - village.center.getZ(), origin.getX() - village.center.getX())
                : random.nextDouble() * Math.PI * 2.0D;
        for (int attempt = 0; attempt < 10; attempt++) {
            double angle = baseAngle + (random.nextDouble() - 0.5D) * 1.0D;
            double distance = 64.0D + random.nextDouble() * 20.0D;
            int x = village.center.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = village.center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.hasChunk(x >> 4, z >> 4)) continue;
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (!level.isPositionEntityTicking(pos)) continue;          // tiene que poder caminar de verdad
            BlockState ground = level.getBlockState(pos.below());
            if (!ground.getFluidState().isEmpty() || !ground.isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            if (!level.getBlockState(pos).isAir() && !level.getBlockState(pos).canBeReplaced()) continue;
            if (level.getNearestPlayer(x + 0.5D, pos.getY(), z + 0.5D, 24.0D, false) != null) continue;   // no a la vista

            AbstractVillager trader = village.wolfwalkers
                    ? ModEntities.TRAVELING_VILLAGER.get().create(level)
                    : ModEntities.WOLFWALKER_TRADER.get().create(level);
            if (trader == null) return;
            trader.moveTo(x + 0.5D, pos.getY(), z + 0.5D, random.nextFloat() * 360.0F, 0.0F);
            TravelerState state = ((Traveler) trader).travelState();
            state.destination = village.center;
            state.origin = origin;
            state.startTick = state.phaseTick = now;
            trader.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
            level.addFreshEntity(trader);
            data.recordVisit(village.key, now, ACTIVE_TICKS);
            return;
        }
    }
}
