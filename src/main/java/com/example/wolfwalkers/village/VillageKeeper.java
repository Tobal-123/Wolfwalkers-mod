package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.entity.WolfwalkerRole;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.village.VillagerOpinions.Preacher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Keeps the villages alive, in vanilla villages and in the wolfwalker villages (wild and cave):
 *  - a village that has been without a single villager for 3 minutes (while somebody was close enough to load it)
 *    gets new ones, so an emptied village does not stay empty for ever;
 *  - a wolfwalker village always has a guard: one arrives after 2 minutes without;
 *  - every vanilla village gets its two preachers (hate and love, see VillagerOpinions) as soon as it has two adults.
 *
 * It looks at the villages near each player (5 chunks around, already-loaded chunks only) every 20 seconds.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class VillageKeeper {
    private static final int INTERVAL = 400;                 // ticks between passes
    private static final int SCAN_CHUNKS = 5;
    private static final long EMPTY_DELAY = 3600L;           // 3 minutes
    private static final long NO_GUARD_DELAY = 2400L;        // 2 minutes
    private static final long GUARD_KEY = 0x5DEECE66DL;
    private static final int VANILLA_SETTLERS = 3;
    private static final int WOLFWALKER_SETTLERS = 4;
    /** After a lost raid the village gets its habitual population back over this long (30 real minutes of play). */
    public static final long RECOVERY_TICKS = 36000L;
    private static final int RECOVERY_PER_PASS = 2;          // never a crowd at once: they arrive a couple at a time
    /** Neighbours that must stay unnamed before one of them becomes the preacher of both paths. */
    private static final int DUAL_MIN_NEIGHBOURS = 3;
    /** Is-a-village answers per structure type: the scan below asks about every structure of every chunk, every 20 seconds. */
    private static final Map<Structure, Boolean> VILLAGE_CACHE = new WeakHashMap<>();

    private VillageKeeper() { }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % INTERVAL != 0 || level.players().isEmpty()) return;

        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<Long> done = new HashSet<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            ChunkPos center = player.chunkPosition();
            for (int dx = -SCAN_CHUNKS; dx <= SCAN_CHUNKS; dx++) {
                for (int dz = -SCAN_CHUNKS; dz <= SCAN_CHUNKS; dz++) {
                    int cx = center.x + dx, cz = center.z + dz;
                    if (!level.getChunkSource().hasChunk(cx, cz)) continue;
                    for (StructureStart start : level.structureManager().startsForStructure(new ChunkPos(cx, cz),
                            s -> isVillage(registry, s))) {
                        if (!start.isValid() || !done.add(start.getChunkPos().toLong())) continue;
                        ResourceLocation key = registry.getKey(start.getStructure());
                        if (key != null && key.getPath().contains("ruin")) continue;   // abandoned on purpose: the player may claim it
                        boolean wolfwalkers = key != null && key.getNamespace().equals(WolfwalkersMod.MODID);
                        look(level, start, wolfwalkers);
                    }
                }
            }
        }
    }

    private static boolean isVillage(Registry<Structure> registry, Structure structure) {
        Boolean cached = VILLAGE_CACHE.get(structure);
        if (cached != null) return cached;
        ResourceLocation key = registry.getKey(structure);
        boolean village = key != null && (key.getNamespace().equals(WolfwalkersMod.MODID)
                || registry.wrapAsHolder(structure).is(StructureTags.VILLAGE));
        VILLAGE_CACHE.put(structure, village);
        return village;
    }

    /**
     * The key (chunk where the structure starts, the same key this class uses to remember villages) of the village this
     * position belongs to, or null when it is not in or next to one. A village counts out to 24 blocks beyond its edge
     * (villagers wander), and if two overlap the one with the closest centre wins. Looks only at the 3x3 loaded chunks
     * around the position, so it is cheap enough to call when somebody talks to a villager.
     */
    @Nullable
    public static Long villageAt(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        return nearest(level, pos, s -> isVillage(registry, s));
    }

    /** Like {@link #villageAt}, but only wild and cave wolfwalker villages: not vanilla ones, not ruins. */
    @Nullable
    public static Long wolfVillageAt(ServerLevel level, BlockPos pos) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Long village = villageAt(level, pos);
        if (village == null) return null;
        Long wolves = nearest(level, pos, s -> {
            ResourceLocation key = registry.getKey(s);
            return key != null && key.getNamespace().equals(WolfwalkersMod.MODID)
                    && (key.getPath().equals("wild_village") || key.getPath().equals("cave_village"));
        });
        return village.equals(wolves) ? wolves : null;   // the same village the reputation bar is showing
    }

    @Nullable
    private static Long nearest(ServerLevel level, BlockPos pos, java.util.function.Predicate<Structure> wanted) {
        ChunkPos here = new ChunkPos(pos);
        Long best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int cx = here.x + dx, cz = here.z + dz;
                if (!level.getChunkSource().hasChunk(cx, cz)) continue;
                for (StructureStart start : level.structureManager().startsForStructure(new ChunkPos(cx, cz),
                        wanted)) {
                    if (!start.isValid()) continue;
                    BoundingBox box = start.getBoundingBox();
                    if (!box.inflatedBy(24).isInside(pos)) continue;
                    double distance = box.getCenter().distSqr(pos);
                    if (distance < bestDistance) {
                        bestDistance = distance;
                        best = start.getChunkPos().toLong();
                    }
                }
            }
        }
        return best;
    }

    // ---------------------------------------------------------------- one village
    private static void look(ServerLevel level, StructureStart start, boolean wolfwalkers) {
        BoundingBox box = start.getBoundingBox();
        if (!allLoaded(level, box)) return;     // counting people is only honest when the whole village is loaded
        AABB area = AABB.of(box).inflate(16.0D, 12.0D, 16.0D);
        List<AbstractVillager> people = level.getEntitiesOfClass(AbstractVillager.class, area,
                v -> v.isAlive() && !(v instanceof com.example.wolfwalkers.trader.Traveler) && ((v instanceof Villager villager && !VillagerOpinions.isDecoration(villager))
                        || v instanceof WolfwalkerNpc));
        VillageKeeperData data = VillageKeeperData.get(level);
        long key = start.getChunkPos().toLong();
        long now = level.getGameTime();

        // a village that lost a raid is refilled progressively by recover(), not all at once by the 3-minute rule below
        boolean recovering = wolfwalkers && data.recovery(key) != null;
        if (recovering) recover(level, box, data, key, now, people);

        if (!people.isEmpty()) {
            data.touch(key, now);
        } else if (!recovering && level.getEntitiesOfClass(ZombieVillager.class, area).isEmpty()
                && now - data.lastSeen(key, now) >= EMPTY_DELAY) {
            repopulate(level, box, wolfwalkers);
            data.touchNow(key, now);
            return;
        }

        if (wolfwalkers) {
            boolean guard = people.stream().anyMatch(p -> p instanceof WolfwalkerNpc n && n.getRole() == WolfwalkerRole.GUARD);
            long guardKey = key ^ GUARD_KEY;
            if (guard || people.isEmpty()) {
                data.touch(guardKey, now);
            } else if (now - data.lastSeen(guardKey, now) >= NO_GUARD_DELAY) {
                spawnWolfwalker(level, box, WolfwalkerRole.GUARD);
                data.touchNow(guardKey, now);
            }
        } else {
            ensurePreachers(people);
        }
    }

    // ---------------------------------------------------------------- recovery after a lost raid
    /**
     * The people of a village that lost a raid come back in proportion to the time passed: none right away, then
     * {@code target * elapsed / RECOVERY_TICKS} in total, so after {@link #RECOVERY_TICKS} the habitual population is back.
     * A couple per pass at most (so they trickle in), the guard first, and never while a raid is still going on here.
     * It only runs while the village is loaded; if nobody is around, the clock keeps running and they all return together
     * (a couple at a time) when somebody comes back.
     */
    private static void recover(ServerLevel level, BoundingBox box, VillageKeeperData data, long key, long now,
                                List<AbstractVillager> people) {
        long[] rec = data.recovery(key);
        if (rec == null) return;
        int target = (int) rec[1];
        if (people.size() >= target || rec[2] >= target) {      // already whole again (or somebody else filled it)
            data.endRecovery(key);
            return;
        }
        if (WolfwalkerRaid.isRaidActiveNear(level, box.getCenter())) return;   // no one comes back in the middle of a fight
        long elapsed = Math.max(0L, now - rec[0]);
        int due = elapsed >= RECOVERY_TICKS ? target : (int) (target * elapsed / RECOVERY_TICKS);
        int missing = Math.min(due - (int) rec[2], target - people.size());
        boolean guard = people.stream().anyMatch(p -> p instanceof WolfwalkerNpc n && n.getRole() == WolfwalkerRole.GUARD);
        int spawned = 0;
        for (int i = 0; i < missing && spawned < RECOVERY_PER_PASS; i++) {
            WolfwalkerRole role = guard ? WolfwalkerRole.randomCivilian(level.random) : WolfwalkerRole.GUARD;
            if (!spawnWolfwalker(level, box, role)) break;       // no room right now: try again next pass
            guard = true;
            spawned++;
        }
        if (spawned > 0) {
            data.addRecovered(key, spawned);
            data.touchNow(key, now);
        }
        long[] after = data.recovery(key);
        if (after != null && after[2] >= target) data.endRecovery(key);
    }

    private static boolean allLoaded(ServerLevel level, BoundingBox box) {
        for (int cx = (box.minX() - 16) >> 4; cx <= (box.maxX() + 16) >> 4; cx++) {
            for (int cz = (box.minZ() - 16) >> 4; cz <= (box.maxZ() + 16) >> 4; cz++) {
                if (!level.getChunkSource().hasChunk(cx, cz)) return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- repopulating
    private static void repopulate(ServerLevel level, BoundingBox box, boolean wolfwalkers) {
        if (wolfwalkers) {
            spawnWolfwalker(level, box, WolfwalkerRole.GUARD);
            for (int i = 1; i < WOLFWALKER_SETTLERS; i++) {
                spawnWolfwalker(level, box, WolfwalkerRole.randomCivilian(level.random));
            }
        } else {
            for (int i = 0; i < VANILLA_SETTLERS; i++) {
                spawnVillager(level, box);
            }
        }
    }

    private static void spawnVillager(ServerLevel level, BoundingBox box) {
        BlockPos pos = findSpot(level, box, level.random);
        if (pos == null) return;
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return;
        villager.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, null);
        villager.setVillagerData(villager.getVillagerData().setType(VillagerType.byBiome(level.getBiome(pos))));
        level.addFreshEntityWithPassengers(villager);
        arrivalEffect(level, pos);
    }

    private static boolean spawnWolfwalker(ServerLevel level, BoundingBox box, WolfwalkerRole role) {
        BlockPos pos = findSpot(level, box, level.random);
        if (pos == null) return false;
        WolfwalkerNpc npc = ModEntities.WOLFWALKER.get().create(level);
        if (npc == null) return false;
        npc.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        CompoundTag tag = new CompoundTag();
        tag.putInt("Role", role.ordinal());
        npc.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null, tag);
        level.addFreshEntityWithPassengers(npc);
        arrivalEffect(level, pos);
        return true;
    }

    private static void arrivalEffect(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5D, pos.getY() + 1.0D, pos.getZ() + 0.5D, 8, 0.3D, 0.5D, 0.3D, 0.0D);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.1F);
    }

    /**
     * A spot a villager can stand on inside the village, away from the players (nobody pops up in your face).
     * It looks for a solid floor with two free blocks above, from the bottom up, so it works in cave villages too.
     */
    @Nullable
    private static BlockPos findSpot(ServerLevel level, BoundingBox box, RandomSource random) {
        for (int attempt = 0; attempt < 48; attempt++) {
            int x = box.minX() + 2 + random.nextInt(Math.max(1, box.getXSpan() - 4));
            int z = box.minZ() + 2 + random.nextInt(Math.max(1, box.getZSpan() - 4));
            for (int y = box.minY(); y <= box.maxY(); y++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockPos below = pos.below();
                if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                        && free(level, pos) && free(level, pos.above())
                        && level.getNearestPlayer(x + 0.5D, y, z + 0.5D, 6.0D, false) == null) {
                    return pos;
                }
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    // ---------------------------------------------------------------- preachers
    /**
     * Each vanilla village has one preacher of hate and one of love, chosen among its adults (never one already named).
     * A village with enough neighbours left also gets the preacher of both paths, who argues both sides.
     */
    private static void ensurePreachers(List<AbstractVillager> people) {
        List<Villager> adults = new ArrayList<>();
        boolean hate = false, love = false, dual = false;
        for (AbstractVillager person : people) {
            if (!(person instanceof Villager villager) || villager.isBaby()) continue;
            Preacher type = VillagerOpinions.preacherOf(villager);
            hate |= type == Preacher.HATE;
            love |= type == Preacher.LOVE;
            dual |= type == Preacher.DUAL;
            if (type == Preacher.NONE && !villager.hasCustomName()) adults.add(villager);
        }
        if (hate && love && dual) return;
        adults.sort(Comparator.comparing(Villager::getUUID));
        if (!(hate && love)) {
            if (adults.size() < (hate || love ? 1 : 2)) return;
            if (!hate) VillagerOpinions.makePreacher(adults.remove(0), Preacher.HATE);
            if (!love && !adults.isEmpty()) VillagerOpinions.makePreacher(adults.remove(adults.size() - 1), Preacher.LOVE);
        }
        if (!dual && adults.size() >= DUAL_MIN_NEIGHBOURS) {
            VillagerOpinions.makePreacher(adults.remove(adults.size() / 2), Preacher.DUAL);
        }
    }
}
