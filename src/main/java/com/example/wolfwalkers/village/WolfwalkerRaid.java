package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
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
 *  - Trigger: every 30 s, for each player standing near 3 or more wolfwalker villagers, with a cooldown of 30 minutes
 *    since their last raid and a 10% chance (30% for the very first one). Operators can use /wolfraid start|cancel.
 *  - ANGRY RAIDS (reputation): a player who is "Rechazado" (-41 or worse) in any village is followed by the villagers'
 *    grudge. When such a player stands near 3 or more wolfwalkers, a raid is likelier (15% at -41 up to 60% at -100),
 *    comes back sooner (every 15 minutes) and brings more raiders. They are the player's own doing, so winning one gives no
 *    reward. Whatever the cause, only ONE raid can be active in an area: a new one never starts near another.
 *  - Raiders are ordinary villagers marked with {@link #RAIDER_TAG}. They have no attack of their own, so this class
 *    walks them to the nearest wolfwalker (through the Brain, which is what villagers obey) and hits for them.
 *    Everything runs on one server tick listener that does nothing unless a raid is active.
 *  - Raiders ignore players and are ignored by the opinion / preacher / village-keeper code (see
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

    private static final long COOLDOWN = 36000L;           // 30 minutes between raids on the same player
    private static final long TIME_LIMIT = 6000L;          // 5 minutes
    private static final int CHECK_INTERVAL = 600;         // ticks between chances (per player)
    private static final int MIN_WOLFWALKERS = 3;
    private static final float CHANCE = 0.10F;
    private static final float FIRST_CHANCE = 0.30F;
    // angry raids (see the class comment)
    private static final int ANGRY_STANDING = -41;      // tier 0 of VillageStanding ("Rechazado")
    private static final long ANGRY_COOLDOWN = 18000L;     // 15 minutes
    private static final float ANGRY_MIN_CHANCE = 0.15F;
    private static final float ANGRY_MAX_CHANCE = 0.60F;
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

    private static final class Raid {
        final UUID id = UUID.randomUUID();
        final UUID owner;
        final ResourceKey<Level> dimension;
        final BlockPos center;
        final long started;
        final Set<UUID> raiders = new HashSet<>();
        final boolean angry;                  // started by the player's bad reputation, not by chance
        final ServerBossEvent bar;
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
        // the worst grudge this player has in any village: below "Rechazado" the angry villagers come looking for them
        int grudge = VillageStanding.get(level).worst(player.getUUID(), now);
        boolean angry = grudge <= ANGRY_STANDING;
        if (data.contains(LAST_RAID) && now - data.getLong(LAST_RAID) < (angry ? ANGRY_COOLDOWN : COOLDOWN)) return;
        float chance = angry ? angryChance(grudge)
                : data.contains(LAST_RAID) || data.getInt(RAIDS_WON) > 0 ? CHANCE : FIRST_CHANCE;
        if (level.random.nextFloat() >= chance) return;   // roll first: the search below is the expensive part
        List<WolfwalkerNpc> villagers = nearbyWolfwalkers(level, player.position(), 40.0D);
        if (villagers.size() < MIN_WOLFWALKERS) return;
        start(level, player, villagers, angry);           // start() makes sure no other raid is going on around here
    }

    /** 15% at the first point of "Rechazado" (-41), growing to 60% at -100 (the village's hatred is complete). */
    private static float angryChance(int grudge) {
        float t = Math.max(0.0F, Math.min(1.0F, (-grudge + ANGRY_STANDING) / (float) (100 + ANGRY_STANDING)));
        return ANGRY_MIN_CHANCE + t * (ANGRY_MAX_CHANCE - ANGRY_MIN_CHANCE);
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
        Raid raid = new Raid(owner.getUUID(), level.dimension(), center, level.getGameTime(), angry);
        RAIDS.put(raid.id, raid);    // registered before the raiders exist, so the join check below lets them in
        int wanted = Mth.clamp(2 + villagers.size() / 2, 3, 7);
        if (angry) {          // the angrier the village, the more of them: up to two extra raiders
            int grudge = VillageStanding.get(level).worst(owner.getUUID(), level.getGameTime());
            wanted = Math.min(9, wanted + (VillageStanding.isHated(grudge) ? 2 : 1));
        }
        for (int i = 0; i < wanted; i++) {
            Villager raider = spawnRaider(level, raid);
            if (raider != null) raid.raiders.add(raider.getUUID());
        }
        if (raid.raiders.size() < 2) {          // nowhere to stand around this village: try again another time
            for (UUID id : raid.raiders) {
                Entity entity = level.getEntity(id);
                if (entity != null) entity.discard();
            }
            RAIDS.remove(raid.id);
            return false;
        }
        raid.total = raid.raiders.size();
        owner.getPersistentData().putLong(LAST_RAID, level.getGameTime());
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
        updateBar(level, raid, raid.total);
        return true;
    }

    @Nullable
    private static Villager spawnRaider(ServerLevel level, Raid raid) {
        BlockPos pos = findSpot(level, raid.center, 16, 26);
        if (pos == null) return null;
        Villager villager = EntityType.VILLAGER.create(level);
        if (villager == null) return null;
        villager.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        villager.getPersistentData().putUUID(RAIDER_TAG, raid.id);
        villager.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        villager.setVillagerData(villager.getVillagerData().setType(VillagerType.byBiome(level.getBiome(pos))));
        villager.setCustomName(Lang.tr("entity.wolfwalkers.raider").withStyle(ChatFormatting.DARK_RED));
        villager.setCustomNameVisible(true);
        villager.setPersistenceRequired();
        villager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(level.random.nextBoolean() ? Items.IRON_AXE : Items.IRON_SHOVEL));
        villager.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        level.addFreshEntityWithPassengers(villager);
        return villager;
    }

    /** A free standing spot on a ring around the village (works in caves too: it looks up and down from the centre). */
    @Nullable
    private static BlockPos findSpot(ServerLevel level, BlockPos center, int min, int max) {
        RandomSource random = level.random;
        for (int attempt = 0; attempt < 40; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double distance = min + random.nextDouble() * (max - min);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * distance);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * distance);
            if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
            for (int y = center.getY() + 8; y >= center.getY() - 8; y--) {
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

        List<Villager> alive = new ArrayList<>();
        for (UUID id : raid.raiders) {
            if (level.getEntity(id) instanceof Villager villager && villager.isAlive()) alive.add(villager);
        }
        raid.raiders.removeIf(id -> alive.stream().noneMatch(v -> v.getUUID().equals(id)));
        List<WolfwalkerNpc> defenders = nearbyWolfwalkers(level, center, AREA);

        if (alive.isEmpty()) {
            finish(level, raid, defenders.isEmpty() ? Outcome.DEFEATED : Outcome.WON, defenders);
            return false;
        }
        if (defenders.isEmpty()) {
            finish(level, raid, Outcome.DEFEATED, defenders);
            return false;
        }
        if (level.getGameTime() - raid.started > TIME_LIMIT) {
            finish(level, raid, Outcome.RETREATED, defenders);
            return false;
        }

        for (Villager raider : alive) drive(level, raider, defenders);
        if (second) {
            wakeDefenders(defenders, alive);
            updateBar(level, raid, alive.size());
        }
        return true;
    }

    /** Walks a raider to the nearest wolfwalker and hits it when it gets there. */
    private static void drive(ServerLevel level, Villager raider, List<WolfwalkerNpc> defenders) {
        WolfwalkerNpc target = null;
        double best = Double.MAX_VALUE;
        for (WolfwalkerNpc npc : defenders) {
            double distance = raider.distanceToSqr(npc);
            if (distance < best) {
                best = distance;
                target = npc;
            }
        }
        if (target == null) return;
        var brain = raider.getBrain();
        // a villager that is hurt panics and runs away: this raider has made up its mind
        brain.eraseMemory(MemoryModuleType.HURT_BY);
        brain.eraseMemory(MemoryModuleType.HURT_BY_ENTITY);
        brain.eraseMemory(MemoryModuleType.NEAREST_HOSTILE);
        brain.eraseMemory(MemoryModuleType.AVOID_TARGET);
        brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(target, false), 0.65F, 1));
        brain.setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(target, true));

        CompoundTag data = raider.getPersistentData();
        if (best <= 2.8D * 2.8D && raider.hasLineOfSight(target) && raider.tickCount - data.getInt(HIT_TICK) >= 18) {
            data.putInt(HIT_TICK, raider.tickCount);
            raider.swing(InteractionHand.MAIN_HAND);
            float damage = 2.5F + level.random.nextInt(3);          // 2.5 - 4.5 (a villager has no attack attribute of its own)
            if (target.hurt(level.damageSources().mobAttack(raider), damage)) {
                target.knockback(0.4D, raider.getX() - target.getX(), raider.getZ() - target.getZ());
            }
        }
        if (raider.tickCount % 40 == 0) {
            level.sendParticles(ParticleTypes.ANGRY_VILLAGER, raider.getX(), raider.getEyeY() + 0.5D, raider.getZ(),
                    2, 0.2D, 0.1D, 0.2D, 0.0D);
        }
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
        if (alive != raid.lastShown) {
            raid.lastShown = alive;
            raid.bar.setName(Lang.tr("quest.wolfwalkers.raid.bar", alive).withStyle(ChatFormatting.RED));
            raid.bar.setProgress(raid.total == 0 ? 0.0F : alive / (float) raid.total);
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
        if (outcome == Outcome.CANCELLED) return;

        Vec3 center = Vec3.atCenterOf(raid.center);
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(center) > REWARD_RANGE * REWARD_RANGE) continue;
            switch (outcome) {
                case WON -> {
                    player.getPersistentData().putInt(RAIDS_WON, player.getPersistentData().getInt(RAIDS_WON) + 1);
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
                        reward(level, player, defenders);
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
    private static void reward(ServerLevel level, ServerPlayer player, List<WolfwalkerNpc> survivors) {
        RandomSource random = level.random;
        boolean any = false;
        if (random.nextFloat() < BOOK_CHANCE) {
            ItemStack book = EnchantmentHelper.enchantItem(random, new ItemStack(Items.BOOK), 20 + random.nextInt(11), true);
            ItemHandlerHelper.giveItemToPlayer(player, book);
            player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.book").withStyle(ChatFormatting.AQUA));
            any = true;
        }
        if (random.nextFloat() < EMERALD_CHANCE) {
            giveEmeralds(player, 4 + random.nextInt(9));
            any = true;
        }
        if (random.nextFloat() < WOLF_CHANCE && giveWolf(level, player)) {
            player.sendSystemMessage(Lang.tr("quest.wolfwalkers.raid.reward.wolf").withStyle(ChatFormatting.AQUA));
            any = true;
        }
        if (random.nextFloat() < VALUABLE_CHANCE) {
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
