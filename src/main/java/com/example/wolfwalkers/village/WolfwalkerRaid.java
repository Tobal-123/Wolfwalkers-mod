package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.registry.ModItems;
import com.example.wolfwalkers.util.Lang;
import com.mojang.brigadier.Command;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Villager raids on the wolfwalkers: the first side quest of the mod.
 *
 * Now and then a band of furious villagers marches on a wild village while a player is there. The wolfwalkers
 * answer the attack (a raider close to one of them makes it shift into a wolf and fight), and the player is asked to
 * help. If every raider is beaten and at least one wolfwalker survives, the player is rewarded (see {@link #reward}).
 *
 * How it works, in short:
 *  - Trigger (rare on purpose): every 30 s, for each player standing near 3 or more wolfwalker villagers, ONE of two things
 *    can start a raid. (a) The dice of the VILLAGE: each village is rolled for at most once every 30 minutes, whoever is
 *    there, and one roll in {@link #ONE_IN} brings a raid (about 1 village in 30). (b) The Evil Eye ("Mal de Ojo"): a player
 *    under it, i.e. despised by the village they are in, brings the raid straight away. Either way a village that just had a
 *    raid is left alone for {@link #VILLAGE_COOLDOWN} ticks, so the Evil Eye is a trigger and never a timer.
 *    Operators can use /wolfraid start|cancel.
 *  - ANGRY RAIDS (reputation): when the raid comes from the Evil Eye, or the player is "Rechazado" (-41 or worse) in any
 *    village, the raid is "angry": it brings more raiders and, being the player's own doing, winning it gives no
 *    reward. Whatever the cause, only ONE raid can be active in an area: a new one never starts near another.
 *  - Raiders are neutral towards players, like the hunters: they only go for the wolfwalkers, and they hit back only at
 *    a player who has just hit them (for a few seconds). While a raid is on, the wolfwalkers around get a temporary
 *    boost of health and armour that goes away when it ends.
 *  - A raid that wipes the wolfwalkers out starts the recovery of that village (see {@link VillageKeeper}).
 *  - Raiders are ordinary villagers marked with {@link #RAIDER_TAG}. They have no attack of their own, so this class
 *    walks them to the nearest wolfwalker (through the Brain, which is what villagers obey) and hits for them.
 *    Everything runs on one server tick listener that does nothing unless a raid is active.
 *  - Raiders are ignored by the opinion / preacher / village-keeper code (see
 *    {@link VillagerOpinions#isDecoration}). Leftover raiders from a raid that ended with the server are removed when they load.
 *  - End: raiders all dead = victory; wolfwalkers all dead, or five minutes passed = the raiders leave; the owner
 *    logging off or leaving the area cancels it.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class WolfwalkerRaid {
    /** On a villager: the id of the raid it belongs to. */
    public static final String RAIDER_TAG = "WwRaider";
    /** On a player: game time of the last raid started / raids won. */
    private static final String LAST_RAID = "WwRaidLast";
    private static final String RAIDS_WON = "WwRaidsWon";
    private static final String HIT_TICK = "WwRaidHit";
    private static final String KIND_TAG = "WwRaiderKind";
    private static final String ARROW_TAG = "WwRaidArrow";
    private static final String RETRY_AT = "WwRaidRetry";
    private static final String PROVOKER = "WwRaidProvoker";       // on a raider: the player that last hit it
    private static final String PROVOKED_AT = "WwRaidProvokedAt";

    /** One roll in this many, per village, brings a raid. */
    private static final int ONE_IN = 30;
    private static final long ROLL_GAP = 36000L;           // a village is rolled at most once every 30 minutes
    private static final long VILLAGE_COOLDOWN = 36000L;   // no new raid on a village for 30 minutes after one (also against the Evil Eye)
    private static final long AREA_KEY = 0x2F6E1D4C5A3B9E87L;   // keys the rolls of wolfwalkers that stand outside any village structure
    private static final long PROVOKE_MEMORY = 200L;       // a raider holds a grudge against whoever hit it for 10 s
    private static final int MIN_POPULATION = 4;           // what a village gets back after a lost raid, at least
    private static final int MAX_POPULATION = 12;
    // temporary boost for the wolfwalkers during a raid (removed when it ends)
    private static final UUID RAID_HEALTH_ID = UUID.fromString("b3d7a1c4-6e92-4f58-a0b1-7c2e9d54f386");
    private static final UUID RAID_ARMOR_ID = UUID.fromString("5e1f8a27-c3b9-4d60-92a4-0b7d6c3e8f19");
    private static final double RAID_HEALTH_BONUS = 10.0D;
    private static final double RAID_ARMOR_BONUS = 4.0D;
    private static final long TIME_LIMIT = 4800L;          // 4 minutes for the first wave...
    private static final long TIME_PER_WAVE = 2400L;       // ...plus 2 more for each further one
    private static final long BREATHER = 200L;             // pause between a beaten wave and the next (10 s)
    private static final long WAVE_PRESSURE = 2400L;       // the next wave joins after 2 min even if some are still standing
    private static final int MISSING_STEPS = 120;          // a raider unloaded/discarded for 60 s no longer counts
    private static final double SPAWN_MIN = 24.0D;         // ring around the village where attackers appear
    private static final double SPAWN_MAX = 38.0D;
    private static final double PLAYER_SAFE = 22.0D;       // nobody appears closer than this to ANY player
    private static final int MAX_AT_ONCE = 12;
    private static final int CHECK_INTERVAL = 600;         // ticks between looks (per player)
    private static final int MIN_WOLFWALKERS = 3;
    private static final int HIT_INTERVAL = 22;           // ticks between a raider's blows (it was 18: fights were over too soon)
    // angry raids (see the class comment)
    private static final int ANGRY_STANDING = -41;      // tier 0 of VillageStanding ("Rechazado")
    /** No new raid starts within this many blocks of another active raid in the same dimension. */
    private static final double RAID_SEPARATION = 200.0D;
    private static final double AREA = 64.0D;              // how far from the village centre the fight is followed
    private static final double REWARD_RANGE = 80.0D;

    // rewards: every one is rolled on its own (they add up to more than 100%, so they are not a single draw)
    private static final float BOOK_CHANCE = 0.10F;
    private static final float EMERALD_CHANCE = 0.50F;
    private static final float WOLF_CHANCE = 0.20F;
    private static final float VALUABLE_CHANCE = 0.30F;

    private enum Outcome { WON, DEFEATED, RETREATED, CANCELLED }

    /** What a raider is. Saved on the entity (KIND_TAG) so every other part of the code can ask. */
    private enum Kind {
        GRUNT, BRUTE, ARCHER, CAPTAIN;
        static Kind of(int index) { return values()[Math.floorMod(index, values().length)]; }
    }

    private static final class Raid {
        final UUID id = UUID.randomUUID();
        final UUID owner;
        final ResourceKey<Level> dimension;
        final BlockPos center;
        final long started;
        final Set<UUID> raiders = new HashSet<>();
        final Set<UUID> fighters = new HashSet<>();   // players (or their tamed wolves) that hit a raider: they took part (advancement)
        final Set<UUID> buffed = new HashSet<>();                   // wolfwalkers carrying the raid boost (removed when it ends)
        final Set<UUID> fallen = new HashSet<>();                   // killed (reported by the death event, so "dead" is never confused with "unloaded")
        final Map<UUID, Integer> missing = new HashMap<>();         // steps a raider has not been found (unloaded chunk or discarded)
        final boolean angry;                  // started by the player's bad reputation, not by chance
        final ServerBossEvent bar;
        boolean hated;
        @Nullable Long village;               // the wolfwalker village (structure key) this raid is about, if it is in one
        int defenders;                        // wolfwalkers around at the start: sets the size of every wave
        int wave;                             // wave in play (1-based, 0 before the first)
        int waves;                            // waves planned
        int waveSize;
        long waveStarted;
        long clearedAt = -1L;
        long moraleBrokenUntil;               // the captain fell: they hit weaker until then
        long timeLimit;
        int total;
        int lastShown = -1;

        Raid(UUID owner, ResourceKey<Level> dimension, BlockPos center, long started, boolean angry) {
            this.angry = angry;
            this.owner = owner;
            this.dimension = dimension;
            this.center = center;
            this.started = started;
            this.bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        }
    }

    private static final Map<UUID, Raid> RAIDS = new HashMap<>();

    private WolfwalkerRaid() { }

    public static boolean isRaider(Entity entity) {
        return entity.getPersistentData().hasUUID(RAIDER_TAG);
    }

    // ---------------------------------------------------------------- when a raid starts
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % CHECK_INTERVAL != 211 || player.isSpectator() || hasRaid(player)) return;
        ServerLevel level = player.serverLevel();
        CompoundTag data = player.getPersistentData();
        long now = level.getGameTime();
        if (now < data.getLong(RETRY_AT)) return;          // a raid that found no room to start waits two minutes
        long village = raidKey(level, player.blockPosition());
        VillageKeeperData keeper = VillageKeeperData.get(level);
        if (!keeper.raidCooledDown(village, now, VILLAGE_COOLDOWN)) return;   // this village just had one
        boolean evilEye = !player.isCreative() && player.hasEffect(ModEffects.EVIL_EYE.get());
        List<WolfwalkerNpc> villagers = nearbyWolfwalkers(level, player.position(), 40.0D);
        if (villagers.size() < MIN_WOLFWALKERS) return;
        if (!evilEye) {
            // the dice of the village: spent once per village per ROLL_GAP, whoever is there and however many are
            if (!keeper.rollDue(village, now, ROLL_GAP)) return;
            if (level.random.nextInt(ONE_IN) != 0) return;
        }
        // the worst grudge this player has in any village: below "Rechazado" the angry villagers come looking for them
        int grudge = VillageStanding.get(level).worst(player.getUUID(), now);
        boolean angry = evilEye || grudge <= ANGRY_STANDING;
        start(level, player, villagers, angry);           // start() makes sure no other raid is going on around here
    }

    /**
     * The key under which a place is rolled for raids: the village structure it belongs to or, for wolfwalkers that stand
     * outside any village (a camp, an ambush...), a 128-block cell of the world. Raids are per village, not per player.
     */
    private static long raidKey(ServerLevel level, BlockPos pos) {
        Long village = VillageKeeper.wolfVillageAt(level, pos);
        if (village != null) return village;
        return ChunkPos.asLong(pos.getX() >> 7, pos.getZ() >> 7) ^ AREA_KEY;
    }

    /** True when a raid is going on near this spot: the village keeper waits to refill a village while it lasts. */
    public static boolean isRaidActiveNear(ServerLevel level, BlockPos pos) {
        return raidActiveNear(level, pos);
    }

    /** True when a raid is already going on within {@link #RAID_SEPARATION} blocks of this spot (same dimension). */
    private static boolean raidActiveNear(ServerLevel level, BlockPos pos) {
        for (Raid raid : RAIDS.values()) {
            if (raid.dimension.equals(level.dimension())
                    && raid.center.distSqr(pos) < RAID_SEPARATION * RAID_SEPARATION) return true;
        }
        return false;
    }

    private static boolean hasRaid(ServerPlayer player) {
        for (Raid raid : RAIDS.values()) {
            if (raid.owner.equals(player.getUUID())) return true;
        }
        return false;
    }

    private static List<WolfwalkerNpc> nearbyWolfwalkers(ServerLevel level, Vec3 around, double radius) {
        return level.getEntitiesOfClass(WolfwalkerNpc.class, new AABB(around, around).inflate(radius, radius / 2.0D, radius),
                WolfwalkerNpc::isAlive);
    }

    private static boolean start(ServerLevel level, ServerPlayer owner, List<WolfwalkerNpc> villagers, boolean angry) {
        Vec3 sum = Vec3.ZERO;
        for (WolfwalkerNpc npc : villagers) sum = sum.add(npc.position());
        BlockPos center = BlockPos.containing(sum.scale(1.0D / villagers.size()));
        if (raidActiveNear(level, center) || raidActiveNear(level, owner.blockPosition())) return false;   // never two at once
        long now = level.getGameTime();
        Raid raid = new Raid(owner.getUUID(), level.dimension(), center, now, angry);
        raid.defenders = villagers.size();
        raid.village = VillageKeeper.wolfVillageAt(level, center);
        if (angry) raid.hated = VillageStanding.isHated(VillageStanding.get(level).worst(owner.getUUID(), now));
        // progression: 2 waves for a small village, a third when it is well defended or when the whole village is out for blood, a fourth for both
        raid.waves = Mth.clamp(2 + (raid.defenders >= 6 ? 1 : 0) + (raid.hated ? 1 : 0), 2, 4);
        raid.timeLimit = TIME_LIMIT + TIME_PER_WAVE * (raid.waves - 1);
        RAIDS.put(raid.id, raid);    // registered before the raiders exist, so the join check below lets them in

        spawnWave(level, raid);
        if (raid.raiders.size() < 2) {          // nowhere to stand around this village: try again in two minutes
            for (UUID id : raid.raiders) {
                Entity entity = level.getEntity(id);
                if (entity != null) entity.discard();
            }
            RAIDS.remove(raid.id);
            owner.getPersistentData().putLong(RETRY_AT, now + 2400L);
            return false;
        }
        owner.getPersistentData().putLong(LAST_RAID, now);
        VillageKeeperData keeper = VillageKeeperData.get(level);
        keeper.markRaid(raidKey(level, center), now);
        keeper.markRaid(raidKey(level, owner.blockPosition()), now);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(Vec3.atCenterOf(center)) <= REWARD_RANGE * REWARD_RANGE) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
                player.connection.send(new ClientboundSetTitleTextPacket(
                        Lang.tr("quest.wolfwalkers.raid.title").withStyle(ChatFormatting.DARK_RED)));
                player.connection.send(new ClientboundSetSubtitleTextPacket(
                        Lang.tr("quest.wolfwalkers.raid.subtitle").withStyle(ChatFormatting.GOLD)));
                player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.start").withStyle(ChatFormatting.GOLD));
                if (angry && player == owner) {
                    player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.angry").withStyle(ChatFormatting.DARK_RED));
                }
            }
        }
        level.playSound(null, center, SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 1.5F, 0.7F);
        updateBar(level, raid, raid.raiders.size());
        return true;
    }

    /**
     * How many of each kind make up a wave. Wave 1 is plain grunts; from wave 2 brutes and archers join and grow with every
     * wave; the last wave (from the second on) brings the captain. A well defended village draws more brutes; an angry one more grunts.
     * Never more than {@link #MAX_AT_ONCE} on the field.
     */
    private static int[] composition(Raid raid, int wave) {
        int base = Mth.clamp(2 + raid.defenders / 3, 3, 6);
        int grunts = Math.max(3, base + wave - 2);
        int brutes = wave >= 2 ? (wave - 1) + (raid.defenders >= 7 ? 1 : 0) : 0;
        int archers = wave >= 2 ? 1 + (wave >= 3 ? 1 : 0) : 0;
        int captain = wave == raid.waves && wave >= 2 ? 1 : 0;
        if (raid.angry) {
            grunts += 1;
            if (raid.hated) brutes += 1;
        }
        while (grunts + brutes + archers + captain > MAX_AT_ONCE && grunts > 2) grunts--;
        return new int[]{grunts, brutes, archers, captain};
    }

    /** Sends in the next wave. Returns how many raiders actually found a place to appear. */
    private static int spawnWave(ServerLevel level, Raid raid) {
        raid.wave++;
        raid.waveStarted = level.getGameTime();
        raid.clearedAt = -1L;
        int[] counts = composition(raid, raid.wave);
        int spawned = 0;
        for (int k = 0; k < counts.length; k++) {
            for (int i = 0; i < counts[k]; i++) {
                Villager raider = spawnRaider(level, raid, Kind.of(k));
                if (raider != null) {
                    raid.raiders.add(raider.getUUID());
                    spawned++;
                }
            }
        }
        raid.waveSize = spawned;
        raid.total += spawned;
        if (raid.wave >= 2 && spawned > 0) {
            Vec3 center = Vec3.atCenterOf(raid.center);
            for (ServerPlayer player : level.players()) {
                if (player.isSpectator() || player.distanceToSqr(center) > REWARD_RANGE * REWARD_RANGE) continue;
                player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.wave", raid.wave, raid.waves).withStyle(ChatFormatting.GOLD));
                if (raid.wave == raid.waves) {
                    player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.wave.final").withStyle(ChatFormatting.DARK_RED));
                }
            }
            level.playSound(null, raid.center, SoundEvents.WOLF_HOWL, SoundSource.NEUTRAL, 1.2F, 0.6F);
        }
        return spawned;
    }

    @Nullable
    private static Villager spawnRaider(ServerLevel level, Raid raid, Kind kind) {
        BlockPos pos = findSpot(level, raid.center, (int) SPAWN_MIN, (int) SPAWN_MAX);
        if (pos == null) return null;
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return null;
        villager.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        CompoundTag data = villager.getPersistentData();
        data.putUUID(RAIDER_TAG, raid.id);
        data.putInt(KIND_TAG, kind.ordinal());
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        villager.setVillagerData(villager.getVillagerData().setType(VillagerType.byBiome(level.getBiome(pos))));
        String nameKey = switch (kind) {
            case GRUNT -> "entity.wolfwalkers.raider";
            case BRUTE -> "entity.wolfwalkers.raider.brute";
            case ARCHER -> "entity.wolfwalkers.raider.archer";
            case CAPTAIN -> "entity.wolfwalkers.raider.captain";
        };
        villager.setCustomName(Lang.tr(nameKey).withStyle(kind == Kind.CAPTAIN ? ChatFormatting.GOLD : ChatFormatting.DARK_RED));
        villager.setCustomNameVisible(true);
        villager.setPersistenceRequired();
        ItemStack weapon = switch (kind) {
            case GRUNT -> new ItemStack(level.random.nextBoolean() ? Items.IRON_AXE : Items.IRON_SHOVEL);
            case BRUTE -> new ItemStack(Items.IRON_SWORD);
            case ARCHER -> new ItemStack(Items.BOW);
            case CAPTAIN -> new ItemStack(Items.GOLDEN_AXE);
        };
        villager.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        villager.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        // a villager has 20 health and no armour of its own: the tougher kinds get theirs here
        switch (kind) {
            case BRUTE -> stats(villager, 36.0D, 6.0D);
            case ARCHER -> stats(villager, 18.0D, 0.0D);
            case CAPTAIN -> stats(villager, 44.0D, 8.0D);
            default -> stats(villager, 20.0D, 0.0D);       // grunts: a plain villager's health
        }
        level.addFreshEntityWithPassengers(villager);
        return villager;
    }

    private static void stats(Villager villager, double health, double armor) {
        var maxHealth = villager.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) maxHealth.setBaseValue(health);
        var armour = villager.getAttribute(Attributes.ARMOR);
        if (armour != null) armour.setBaseValue(armor);
        villager.setHealth(villager.getMaxHealth());
    }

    private static Kind kindOf(Entity entity) {
        return Kind.of(entity.getPersistentData().getInt(KIND_TAG));
    }

    /**
     * A free standing spot on a ring around the village. Never near a player ({@link #PLAYER_SAFE} blocks from every player, not just the owner),
     * never in a chunk that is not ticking. Tries the surface first (hills, forests), then looks up and down from the centre (caves).
     */
    @Nullable
    private static BlockPos findSpot(ServerLevel level, BlockPos center, int min, int max) {
        RandomSource random = level.random;
        for (int attempt = 0; attempt < 60; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = min + random.nextDouble() * (max - min);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            BlockPos column = new BlockPos(x, center.getY(), z);
            if (!level.hasChunkAt(column) || !level.isPositionEntityTicking(column)) continue;
            int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(surface - center.getY()) <= 24) {
                BlockPos spot = standable(level, new BlockPos(x, surface, z));
                if (spot != null) return spot;
            }
            for (int y = center.getY() + 8; y >= center.getY() - 8; y--) {
                BlockPos spot = standable(level, new BlockPos(x, y, z));
                if (spot != null) return spot;
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos standable(ServerLevel level, BlockPos pos) {
        BlockPos below = pos.below();
        if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)
                && free(level, pos) && free(level, pos.above())
                && level.getNearestPlayer(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, PLAYER_SAFE, false) == null) {
            return pos;
        }
        return null;
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.getCollisionShape(level, pos).isEmpty();
    }

    // ---------------------------------------------------------------- the fight
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || RAIDS.isEmpty()) return;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getTickCount() % 10 != 0) return;
        boolean second = server.getTickCount() % 20 == 0;
        Iterator<Raid> it = RAIDS.values().iterator();
        while (it.hasNext()) {
            Raid raid = it.next();
            ServerLevel level = server.getLevel(raid.dimension);
            if (level == null || !step(server, level, raid, second)) it.remove();
        }
    }

    /** One step of a raid (every half second). Returns false once the raid is over (it has already been wrapped up). */
    private static boolean step(MinecraftServer server, ServerLevel level, Raid raid, boolean second) {
        ServerPlayer owner = server.getPlayerList().getPlayer(raid.owner);
        Vec3 center = Vec3.atCenterOf(raid.center);
        if (owner == null || owner.level() != level || owner.distanceToSqr(center) > 160.0D * 160.0D) {
            finish(level, raid, Outcome.CANCELLED, List.of());
            return false;
        }
        if (!level.hasChunkAt(raid.center)) return true;

        long now = level.getGameTime();
        List<Villager> alive = new ArrayList<>();
        boolean captainAlive = false;
        for (Iterator<UUID> it = raid.raiders.iterator(); it.hasNext(); ) {
            UUID id = it.next();
            if (raid.fallen.remove(id)) {          // killed: the death event said so
                raid.missing.remove(id);
                it.remove();
                continue;
            }
            if (level.getEntity(id) instanceof Villager villager && villager.isAlive()) {
                alive.add(villager);
                raid.missing.remove(id);
                if (kindOf(villager) == Kind.CAPTAIN) captainAlive = true;
            } else if (raid.missing.merge(id, 1, Integer::sum) > MISSING_STEPS) {
                // not found for a full minute: unloaded for good or discarded. Waiting that long first is what stops a raider that
                // merely wandered into an unloaded chunk from counting as dead (which used to hand out false victories).
                raid.missing.remove(id);
                it.remove();
            }
        }
        List<WolfwalkerNpc> defenders = nearbyWolfwalkers(level, center, AREA);
        for (WolfwalkerNpc npc : defenders) boost(raid, npc);       // idempotent: also catches the ones that arrive later

        if (defenders.isEmpty()) {
            finish(level, raid, Outcome.DEFEATED, defenders);
            return false;
        }
        if (now - raid.started > raid.timeLimit) {
            finish(level, raid, Outcome.RETREATED, defenders);
            return false;
        }

        if (raid.raiders.isEmpty()) {                          // the wave is beaten
            if (raid.wave >= raid.waves) {
                finish(level, raid, Outcome.WON, defenders);
                return false;
            }
            if (raid.clearedAt < 0L) raid.clearedAt = now;
            if (now - raid.clearedAt >= BREATHER && spawnWave(level, raid) == 0) {
                finish(level, raid, Outcome.WON, defenders);    // nowhere left to appear: the village held
                return false;
            }
        } else if (raid.wave < raid.waves && now - raid.waveStarted > 600L
                && (alive.size() <= Math.max(1, raid.waveSize / 4) || now - raid.waveStarted > WAVE_PRESSURE)) {
            spawnWave(level, raid);                              // reinforcements: stragglers do not stall the raid
        }

        boolean rallied = captainAlive;
        boolean broken = now < raid.moraleBrokenUntil;
        for (Villager raider : alive) drive(level, raider, defenders, rallied, broken);
        if (second) {
            wakeDefenders(defenders, alive);
            updateBar(level, raid, alive.size());
        }
        return true;
    }

    /** Walks a raider at its target and hits it. Archers shoot from a distance; the captain stays behind the others. */
    private static void drive(ServerLevel level, Villager raider, List<WolfwalkerNpc> defenders, boolean rallied, boolean broken) {
        Kind kind = kindOf(raider);
        // Neutral towards players, like the hunters: they only go for the wolfwalkers, unless a player has just hit THEM
        LivingEntity target = provoker(level, raider);
        double best = Double.MAX_VALUE;
        if (target == null) {
            for (WolfwalkerNpc npc : defenders) {
                double distance = raider.distanceToSqr(npc);
                // archers pick on the weakest defender within range, everyone else the nearest
                if (kind == Kind.ARCHER && distance < 16.0D * 16.0D) distance = distance * (0.3D + 0.7D * (npc.getHealth() / npc.getMaxHealth()));
                if (distance < best) {
                    best = distance;
                    target = npc;
                }
            }
        }
        if (target == null) return;
        double real = raider.distanceToSqr(target);
        var brain = raider.getBrain();
        // a villager that is hurt panics and runs away: this raider has made up its mind
        brain.eraseMemory(MemoryModuleType.HURT_BY);
        brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
        brain.eraseMemory(MemoryModuleType.NEAREST_HOSTILE);
        brain.eraseMemory(MemoryModuleType.AVOID_TARGET);
        brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));

        boolean holdBack = (kind == Kind.ARCHER && real < 14.0D * 14.0D && real > 5.0D * 5.0D && raider.hasLineOfSight(target))
                || (kind == Kind.CAPTAIN && real < 7.0D * 7.0D);
        float speed = switch (kind) {
            case GRUNT -> 0.65F;
            case BRUTE -> 0.6F;
            case ARCHER -> 0.7F;
            case CAPTAIN -> 0.6F;
        };
        if (holdBack) {
            brain.eraseMemory(MemoryModuleType.WALK_TARGET);
        } else {
            brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(target, false), speed, 1));
        }

        CompoundTag data = raider.getPersistentData();
        int sinceHit = raider.tickCount - data.getInt(HIT_TICK);
        if (kind == Kind.ARCHER && real <= 14.0D * 14.0D && real > 4.0D * 4.0D && sinceHit >= 50 && raider.hasLineOfSight(target)) {
            data.putInt(HIT_TICK, raider.tickCount);
            shoot(level, raider, target, broken);
        } else if (real <= 2.8D * 2.8D && raider.hasLineOfSight(target) && sinceHit >= HIT_INTERVAL) {
            data.putInt(HIT_TICK, raider.tickCount);
            raider.swing(InteractionHand.MAIN_HAND);
            float damage = switch (kind) {                          // a villager has no attack attribute of its own
                case GRUNT -> 2.5F + level.random.nextInt(3);       // 2.5 - 4.5
                case BRUTE -> 4.0F + level.random.nextInt(3);       // 4 - 6
                case CAPTAIN -> 3.0F + level.random.nextInt(3);     // 3 - 5
                case ARCHER -> 1.5F;
            };
            if (rallied && kind != Kind.CAPTAIN) damage *= 1.25F;   // the captain's presence drives them on
            if (broken) damage *= 0.6F;                             // the captain fell
            if (target.hurt(level.damageSources().mobAttack(raider), damage)) {
                target.knockback(kind == Kind.BRUTE ? 0.7D : 0.4D, raider.getX() - target.getX(), raider.getZ() - target.getZ());
            }
        }
        if (raider.tickCount % 40 == 0) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, raider.getX(), raider.getEyeY() + 0.5D, raider.getZ(),
                    2, 0.2D, 0.1D, 0.2D, 0.0D);
        }
    }

    /** The player this raider is angry at (they hit it in the last few seconds and are still close), or null. */
    @Nullable
    private static ServerPlayer provoker(ServerLevel level, Villager raider) {
        CompoundTag data = raider.getPersistentData();
        if (!data.hasUUID(PROVOKER)) return null;
        if (level.getGameTime() - data.getLong(PROVOKED_AT) > PROVOKE_MEMORY) {
            data.remove(PROVOKER);
            return null;
        }
        if (!(level.getPlayerByUUID(data.getUUID(PROVOKER)) instanceof ServerPlayer player) || !player.isAlive()
                || player.isSpectator() || player.isCreative() || player.distanceToSqr(raider) > 20.0D * 20.0D) return null;
        return player;
    }

    /** Did this player provoke the archer that fired the arrow? Only then may its arrows hurt them. */
    private static boolean provokedBy(@Nullable Entity owner, Player player) {
        return owner instanceof Villager archer && archer.level() instanceof ServerLevel level
                && provoker(level, archer) == player;
    }

    /** The raid boost: more health (it starts full) and armour for a wolfwalker while the raid lasts. Never stacks. */
    private static void boost(Raid raid, WolfwalkerNpc npc) {
        if (!npc.isAlive()) return;
        AttributeInstance health = npc.getAttribute(Attributes.MAX_HEALTH);
        if (health != null && health.getModifier(RAID_HEALTH_ID) == null) {
            health.addTransientModifier(new AttributeModifier(RAID_HEALTH_ID, "Raid resolve", RAID_HEALTH_BONUS,
                    AttributeModifier.Operation.ADDITION));
            npc.heal((float) RAID_HEALTH_BONUS);
        }
        AttributeInstance armor = npc.getAttribute(Attributes.ARMOR);
        if (armor != null && armor.getModifier(RAID_ARMOR_ID) == null) {
            armor.addTransientModifier(new AttributeModifier(RAID_ARMOR_ID, "Raid resolve", RAID_ARMOR_BONUS,
                    AttributeModifier.Operation.ADDITION));
        }
        raid.buffed.add(npc.getUUID());
    }

    /** The raid is over: everybody who carried the boost goes back to their usual stats. (The boost is never saved either.) */
    private static void unboost(ServerLevel level, Raid raid) {
        for (UUID id : raid.buffed) {
            if (!(level.getEntity(id) instanceof WolfwalkerNpc npc)) continue;
            AttributeInstance armor = npc.getAttribute(Attributes.ARMOR);
            if (armor != null) armor.removeModifier(RAID_ARMOR_ID);
            AttributeInstance health = npc.getAttribute(Attributes.MAX_HEALTH);
            if (health != null) health.removeModifier(RAID_HEALTH_ID);
            if (npc.getHealth() > npc.getMaxHealth()) npc.setHealth(npc.getMaxHealth());
        }
        raid.buffed.clear();
    }

    private static void shoot(ServerLevel level, Villager archer, LivingEntity target, boolean broken) {
        archer.swing(InteractionHand.MAIN_HAND);
        Arrow arrow = new Arrow(level, archer);
        arrow.setBaseDamage(broken ? 1.2D : 2.0D);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.getPersistentData().putBoolean(ARROW_TAG, true);
        double dx = target.getX() - archer.getX();
        double dz = target.getZ() - archer.getZ();
        double dy = target.getY(0.33D) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.18D, dz, 1.6F, 8.0F);
        level.playSound(null, archer.blockPosition(), SoundEvents.SKELETON_SHOOT, SoundSource.HOSTILE, 1.0F, 0.9F);
        level.addFreshEntity(arrow);
    }

    /** A wolfwalker with a raider close by shifts into a wolf and goes for it, even before it has been hit. */
    private static void wakeDefenders(List<WolfwalkerNpc> defenders, List<Villager> raiders) {
        for (WolfwalkerNpc npc : defenders) {
            LivingEntity current = npc.getTarget();
            if (current != null && current.isAlive()) continue;
            Villager nearest = null;
            double best = 14.0D * 14.0D;
            for (Villager raider : raiders) {
                double distance = npc.distanceToSqr(raider);
                if (distance < best) {
                    best = distance;
                    nearest = raider;
                }
            }
            if (nearest != null) npc.alarm(nearest);
        }
    }

    private static void updateBar(ServerLevel level, Raid raid, int alive) {
        int key = raid.wave * 1000 + alive;
        if (key != raid.lastShown) {
            raid.lastShown = key;
            raid.bar.setName(Lang.tr("quest.wolfwalkers.raid.bar.wave", raid.wave, raid.waves, alive).withStyle(ChatFormatting.RED));
            raid.bar.setProgress(raid.waveSize == 0 ? 0.0F : Math.min(1.0F, alive / (float) raid.waveSize));
        }
        Vec3 center = Vec3.atCenterOf(raid.center);
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.distanceToSqr(center) <= REWARD_RANGE * REWARD_RANGE) {
                raid.bar.addPlayer(player);
            } else {
                raid.bar.removePlayer(player);
            }
        }
    }

    /** Reports kills (so a death is never mistaken for an unloaded chunk) and breaks the raiders' morale when the captain falls. */
    @SubscribeEvent
    public static void onRaiderDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Villager villager) || !(villager.level() instanceof ServerLevel level)) return;
        CompoundTag data = villager.getPersistentData();
        if (!data.hasUUID(RAIDER_TAG)) return;
        Raid raid = RAIDS.get(data.getUUID(RAIDER_TAG));
        if (raid == null) return;
        raid.fallen.add(villager.getUUID());
        if (kindOf(villager) == Kind.CAPTAIN) {
            raid.moraleBrokenUntil = level.getGameTime() + 400L;
            Vec3 center = Vec3.atCenterOf(raid.center);
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.distanceToSqr(center) <= REWARD_RANGE * REWARD_RANGE) {
                    player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.captain.fall").withStyle(ChatFormatting.GREEN));
                }
            }
        }
    }

    /** Raiders' arrows pass through other raiders, and through players who have not provoked them, instead of hurting them. */
    @SubscribeEvent
    public static void onArrowImpact(ProjectileImpactEvent event) {
        if (!event.getProjectile().getPersistentData().getBoolean(ARROW_TAG)) return;
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        Entity struck = hit.getEntity();
        if (isRaider(struck)) {
            event.setCanceled(true);
        } else if (struck instanceof Player player && !provokedBy(event.getProjectile().getOwner(), player)) {
            event.setCanceled(true);                   // a stray arrow passes through a player who did nothing to them
        }
    }

    // ---------------------------------------------------------------- who took part (for the advancement)
    @SubscribeEvent
    public static void onRaiderHurt(net.minecraftforge.event.entity.living.LivingHurtEvent event) {
        Entity victim = event.getEntity();
        if (victim.level().isClientSide || !isRaider(victim)) return;
        Entity source = event.getSource().getEntity();
        ServerPlayer fighter = null;
        if (source instanceof ServerPlayer sp) fighter = sp;
        else if (source instanceof net.minecraft.world.entity.TamableAnimal pet && pet.getOwner() instanceof ServerPlayer owner) fighter = owner;
        if (fighter == null) return;
        CompoundTag raiderData = victim.getPersistentData();
        raiderData.putUUID(PROVOKER, fighter.getUUID());               // this raider will answer them for a few seconds
        raiderData.putLong(PROVOKED_AT, victim.level().getGameTime());
        Raid raid = RAIDS.get(raiderData.getUUID(RAIDER_TAG));
        if (raid != null) raid.fighters.add(fighter.getUUID());
    }

    // ---------------------------------------------------------------- the end
    private static void finish(ServerLevel level, Raid raid, Outcome outcome, List<WolfwalkerNpc> defenders) {
        // the raiders still standing go home (and the bar goes away)
        for (UUID id : raid.raiders) {
            Entity entity = level.getEntity(id);
            if (entity != null && entity.isAlive()) {
                level.sendParticles(ParticleTypes.POOF, entity.getX(), entity.getY() + 0.8D, entity.getZ(), 8, 0.3D, 0.4D, 0.3D, 0.02D);
                entity.discard();
            }
        }
        raid.raiders.clear();
        raid.bar.removeAllPlayers();
        raid.bar.setVisible(false);
        unboost(level, raid);                                   // the wolfwalkers get their usual stats back, whatever the outcome
        if (outcome == Outcome.CANCELLED) return;
        if (outcome == Outcome.DEFEATED && raid.village != null) {
            // the village lost: it is left empty, but its people come back over the next 30 minutes (see VillageKeeper)
            VillageKeeperData.get(level).startRecovery(raid.village, level.getGameTime(),
                    Mth.clamp(raid.defenders, MIN_POPULATION, MAX_POPULATION));
        }

        Vec3 center = Vec3.atCenterOf(raid.center);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(center) > REWARD_RANGE * REWARD_RANGE) continue;
            switch (outcome) {
                case WON -> {
                    player.getPersistentData().putInt(RAIDS_WON, player.getPersistentData().getInt(RAIDS_WON) + 1);
                    if (!raid.angry && raid.fighters.contains(player.getUUID())) {
                        com.example.wolfwalkers.advancement.ModTriggers.DEFENDED_VILLAGE.trigger(player);   // advancement
                    }
                    player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
                    player.connection.send(new ClientboundSetTitleTextPacket(
                            Lang.tr("quest.wolfwalkers.raid.win.title").withStyle(ChatFormatting.GREEN)));
                    player.connection.send(new ClientboundSetSubtitleTextPacket(
                            Lang.tr("quest.wolfwalkers.raid.win.subtitle").withStyle(ChatFormatting.GOLD)));
                    player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.win").withStyle(ChatFormatting.GREEN));
                    if (raid.angry) {
                        // the wolfwalkers are safe, but this fight was the player's own doing: no reward for it
                        player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.win.angry").withStyle(ChatFormatting.GRAY));
                    } else {
                        reward(level, player, defenders, raid.waves);
                    }
                }
                case DEFEATED -> player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.lose").withStyle(ChatFormatting.RED));
                case RETREATED -> player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.retreat").withStyle(ChatFormatting.GOLD));
                default -> { }
            }
        }
    }

    // ---------------------------------------------------------------- rewards
    /**
     * Every reward is rolled on its own: an enchanted book 10%, 4-12 emeralds 50%, a new tame wolf 20%, and with 30%
     * diamonds and/or a valuable gift (an item from what the surviving wolfwalkers sell, or a mod item). They add up
     * to 110%, so they cannot be one draw. A victory never ends empty-handed: with no luck at all, a few emeralds.
     */
    private static void reward(ServerLevel level, ServerPlayer player, List<WolfwalkerNpc> survivors, int waves) {
        int extra = Math.max(0, waves - 2);             // each wave beyond the second is worth more
        RandomSource random = level.random;
        boolean any = false;
        if (random.nextFloat() < BOOK_CHANCE) {
            ItemStack book = EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 20 + random.nextInt(11), true);
            ItemHandlerHelper.giveItemToPlayer(player, book);
            player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.book").withStyle(ChatFormatting.AQUA));
            any = true;
        }
        if (random.nextFloat() < EMERALD_CHANCE) {
            giveEmeralds(player, 4 + random.nextInt(9) + extra * 3);
            any = true;
        }
        if (random.nextFloat() < WOLF_CHANCE && giveWolf(level, player)) {
            player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.wolf").withStyle(ChatFormatting.AQUA));
            any = true;
        }
        if (random.nextFloat() < VALUABLE_CHANCE + 0.08F * extra) {
            int pick = random.nextInt(10);           // diamonds only 40%, a gift only 30%, both 30%
            if (pick < 4 || pick >= 7) {
                int diamonds = 1 + random.nextInt(3);
                ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.DIAMOND, diamonds));
                player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.diamonds", diamonds).withStyle(ChatFormatting.AQUA));
            }
            if (pick >= 4) {
                ItemStack gift = valuableGift(random, survivors);
                ItemHandlerHelper.giveItemToPlayer(player, gift.copy());
                player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.gift", gift.getCount(), gift.getHoverName())
                        .withStyle(ChatFormatting.AQUA));
            }
            any = true;
        }
        if (!any) giveEmeralds(player, 3 + random.nextInt(4));
    }

    private static void giveEmeralds(ServerPlayer player, int count) {
        ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(Items.EMERALD, count));
        player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.emeralds", count).withStyle(ChatFormatting.GREEN));
    }

    private static boolean giveWolf(ServerLevel level, ServerPlayer player) {
        WildWolf wolf = ModEntities.WILD_WOLF.get().create(level);
        if (wolf == null) return false;
        wolf.moveTo(player.getX(), player.getY(), player.getZ(), level.random.nextFloat() * 360.0F, 0.0F);
        wolf.finalizeSpawn(level, level.getCurrentDifficultyAt(player.blockPosition()), MobSpawnType.EVENT, null, null);
        wolf.tame(player);
        wolf.setOrderedToSit(false);
        wolf.setHealth(wolf.getMaxHealth());
        level.addFreshEntity(wolf);
        level.broadcastEntityEvent(wolf, (byte) 7);   // hearts: tamed
        return true;
    }

    /** Something valuable the wolfwalkers sell (the dearer trades of whoever survived), or a mod item if they sell nothing worth it. */
    private static ItemStack valuableGift(RandomSource random, List<WolfwalkerNpc> survivors) {
        List<ItemStack> pool = new ArrayList<>();
        for (WolfwalkerNpc npc : survivors) {
            for (MerchantOffer offer : npc.getOffers()) {
                ItemStack result = offer.getResult();
                boolean dear = offer.getBaseCostA().is(Items.EMERALD) && offer.getBaseCostA().getCount() >= 4
                        || !offer.getCostB().isEmpty();
                if (dear && !result.isEmpty() && !result.is(Items.EMERALD)) pool.add(result);
            }
        }
        if (!pool.isEmpty()) {
            ItemStack gift = pool.get(random.nextInt(pool.size())).copy();
            gift.setCount(Math.min(gift.getCount(), gift.getMaxStackSize()));
            return gift;
        }
        return switch (random.nextInt(5)) {
            case 0 -> new ItemStack(ModItems.HEALING_SALVE.get(), 3);
            case 1 -> new ItemStack(ModItems.PEACE_SOUP.get(), 2);
            case 2 -> new ItemStack(ModItems.SPIRIT_BLOOM.get(), 4);
            case 3 -> new ItemStack(ModItems.IRON_WOLF_ARMOR.get());
            default -> new ItemStack(ModItems.GOLD_WOLF_ARMOR.get());
        };
    }

    // ---------------------------------------------------------------- housekeeping
    /** Raiders loaded from a save belong to a raid that no longer exists (it lived in memory): they go away. */
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Villager villager)) return;
        CompoundTag data = villager.getPersistentData();
        if (data.hasUUID(RAIDER_TAG) && !RAIDS.containsKey(data.getUUID(RAIDER_TAG))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag now = event.getEntity().getPersistentData();
        if (old.contains(LAST_RAID)) now.putLong(LAST_RAID, old.getLong(LAST_RAID));
        if (old.contains(RAIDS_WON)) now.putInt(RAIDS_WON, old.getInt(RAIDS_WON));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        for (Raid raid : RAIDS.values()) raid.bar.removeAllPlayers();
        RAIDS.clear();
    }

    // ---------------------------------------------------------------- /wolfraid
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("wolfraid").requires(src -> src.hasPermission(2))
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    if (hasRaid(player)) {
                        ctx.getSource().sendFailure(Lang.tr("command.wolfwalkers.raid.busy"));
                        return 0;
                    }
                    ServerLevel level = player.serverLevel();
                    if (raidActiveNear(level, player.blockPosition())) {
                        ctx.getSource().sendFailure(Lang.tr("command.wolfwalkers.raid.busy"));
                        return 0;
                    }
                    List<WolfwalkerNpc> villagers = nearbyWolfwalkers(level, player.position(), 64.0D);
                    if (villagers.isEmpty()) {
                        ctx.getSource().sendFailure(Lang.tr("command.wolfwalkers.raid.nobody"));
                        return 0;
                    }
                    if (!start(level, player, villagers, false)) {
                        ctx.getSource().sendFailure(Lang.tr("command.wolfwalkers.raid.nospot"));
                        return 0;
                    }
                    ctx.getSource().sendSuccess(() -> Lang.tr("command.wolfwalkers.raid.started"), false);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("cancel").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    int cancelled = 0;
                    for (Iterator<Raid> it = RAIDS.values().iterator(); it.hasNext(); ) {
                        Raid raid = it.next();
                        if (!raid.owner.equals(player.getUUID())) continue;
                        ServerLevel level = ctx.getSource().getServer().getLevel(raid.dimension);
                        if (level != null) finish(level, raid, Outcome.CANCELLED, List.of());
                        it.remove();
                        cancelled++;
                    }
                    int count = cancelled;
                    ctx.getSource().sendSuccess(() -> Lang.tr("command.wolfwalkers.raid.cancelled", count), false);
                    return cancelled;
                })));
    }
}
