package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.hunter.HuntRegistry;
import com.example.wolfwalkers.hunter.HunterEvents;
import com.example.wolfwalkers.hunter.HunterSentiment;
import com.example.wolfwalkers.pack.WolfPackData;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.village.VillageStanding;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * A villager who hunts wolves for a living. Hostile to wolves and to wolf-form players, ignores every other animal.
 *
 * <p>How a hunt works (all of it server side, all of it cheap):
 * <ol>
 *   <li><b>Patrol.</b> Hunters walk the forest in small parties ({@link PartyData}), around the spot where they spawned or
 *       wherever their leader sent them.</li>
 *   <li><b>Signs.</b> Once a second a hunter looks around its {@link HunterRole#signRange()} and may notice the signs of a wolf or a
 *       wolf-form player. The chance grows with the size of the group it is following, falls with distance and with sneaking, and
 *       depends on what the neighbouring villagers think of wolves ({@link HunterSentiment}). Nobody knows where wolves are for free.</li>
 *   <li><b>Trail.</b> Enough clues make the hunter follow the last sign, and call the hunters nearby. Trackers do this earlier and for longer.</li>
 *   <li><b>Den.</b> If the party gathers enough clues near one pack's territory ({@link HuntRegistry}), it learns where that pack rests and the whole
 *       party marches there. Only then do tamed wolves of that pack become prey.</li>
 *   <li><b>Fight or flight.</b> Scouts and trackers fall back when the wolves outnumber them or they are badly hurt; leaders only fight with company.</li>
 * </ol>
 */
public class WolfHunter extends Monster {
    private static final EntityDataAccessor<Integer> ROLE =
            SynchedEntityData.defineId(WolfHunter.class, EntityDataSerializers.INT);

    private static final String TAG_ROLE = "WwHunterRole";
    private static final String TAG_PARTY = "WwHuntParty";
    private static final String TAG_CLUES = "WwHuntClues";
    private static final String TAG_ANCHOR = "WwHuntAnchor";

    /** Never more than this many hunters in one party: a band, not an army. */
    public static final int MAX_PARTY = 5;
    private static final int SCAN_EVERY = 20;
    private static final double CALL_RANGE = 40.0D;

    private UUID party = UUID.randomUUID();
    @Nullable private BlockPos anchor;
    @Nullable private BlockPos trail;
    private long trailUntil;
    private int trailSearches;
    private int clues;
    private long lastClue;
    private long retreatUntil;
    private long nextCall;
    private long nextAlert;
    // runtime cache of the surroundings (refreshed every 10 ticks, only while fighting)
    private int cachedPrey;
    private int cachedAllies;
    private long cacheTick = -100L;

    public WolfHunter(EntityType<? extends WolfHunter> type, Level level) {
        super(type, level);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)
                .add(Attributes.FOLLOW_RANGE, 26.0D);
    }

    // ------------------------------------------------------------------ data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ROLE, HunterRole.SCOUT.ordinal());
    }

    public HunterRole getRole() { return HunterRole.byId(this.entityData.get(ROLE)); }

    /** Sets the role and everything that depends on it (stats and gear). Safe to call again (spawn egg NBT, commands). */
    public void applyRole(HunterRole role) {
        this.entityData.set(ROLE, role.ordinal());
        base(Attributes.MAX_HEALTH, role.health());
        base(Attributes.ARMOR, role.armor());
        base(Attributes.ATTACK_DAMAGE, role.attack());
        base(Attributes.FOLLOW_RANGE, role.followRange());
        this.setHealth(this.getMaxHealth());
        equip(role);
    }

    private void base(net.minecraft.world.entity.ai.attributes.Attribute attribute, double value) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance != null) instance.setBaseValue(value);
    }

    private void equip(HunterRole role) {
        // Iron hurts a wolf-form player 50% more (see WolfFormEvents), which is exactly why hunters carry it.
        ItemStack weapon = new ItemStack(role == HunterRole.SCOUT ? Items.STONE_SWORD : Items.IRON_SWORD);
        this.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        this.setDropChance(EquipmentSlot.MAINHAND, 0.04F);
        if (role == HunterRole.LEADER) {
            this.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.LEATHER_CHESTPLATE));
            this.setDropChance(EquipmentSlot.CHEST, 0.04F);
        }
    }

    public UUID getPartyId() { return this.party; }
    public void setPartyId(UUID id) { this.party = id; }
    public int getClues() { return this.clues; }
    @Nullable public BlockPos getTrail() { return this.trail; }

    @Override
    public Component getTypeName() {
        return Lang.tr(getRole().nameKey());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_ROLE, getRole().ordinal());
        tag.putUUID(TAG_PARTY, this.party);
        tag.putInt(TAG_CLUES, this.clues);
        if (this.anchor != null) tag.putIntArray(TAG_ANCHOR, new int[]{anchor.getX(), anchor.getY(), anchor.getZ()});
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(TAG_ROLE)) {
            HunterRole role = HunterRole.byId(tag.getInt(TAG_ROLE));
            this.entityData.set(ROLE, role.ordinal());
            // attributes are saved by vanilla, so only the synced role needs restoring here
        }
        if (tag.hasUUID(TAG_PARTY)) this.party = tag.getUUID(TAG_PARTY);
        this.clues = tag.getInt(TAG_CLUES);
        int[] a = tag.getIntArray(TAG_ANCHOR);
        if (a.length == 3) this.anchor = new BlockPos(a[0], a[1], a[2]);
    }

    // ------------------------------------------------------------------ spawning
    /** One roll shared by the hunters that spawn together: who is the leader, and the party id. */
    public static final class PartyData implements SpawnGroupData {
        final UUID id = UUID.randomUUID();
        boolean leader;
        int count;

        HunterRole nextRole(RandomSource random) {
            this.count++;
            if (!this.leader && this.count >= 2 && random.nextFloat() < 0.35F) {
                this.leader = true;
                return HunterRole.LEADER;
            }
            return random.nextFloat() < 0.30F ? HunterRole.TRACKER : HunterRole.SCOUT;
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        super.finalizeSpawn(level, difficulty, reason, data, tag);
        PartyData group = data instanceof PartyData existing ? existing : new PartyData();
        this.party = group.id;
        this.anchor = this.blockPosition();
        applyRole(group.nextRole(level.getRandom()));
        return group;
    }

    @Override
    public int getMaxSpawnClusterSize() { return 3; }

    /**
     * Rare and spread out: a forest must not become a dangerous place. One in three attempts at most, never next to another party,
     * and never when four or more hunters are already around.
     */
    public static boolean checkSpawn(EntityType<WolfHunter> type, ServerLevelAccessor level, MobSpawnType reason,
                                     BlockPos pos, RandomSource random) {
        if (!Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        if (random.nextInt(3) != 0) return false;
        List<WolfHunter> near = level.getEntitiesOfClass(WolfHunter.class, new AABB(pos).inflate(96.0D, 48.0D, 96.0D));
        return near.size() < 4;
    }

    @Override
    public boolean removeWhenFarAway(double distance) { return true; }

    // ------------------------------------------------------------------ goals
    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RetreatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(3, new TrailGoal(this, 1.05D));
        this.goalSelector.addGoal(4, new PatrolGoal(this, 0.85D));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(WolfHunter.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Wolf.class, 20, true, false,
                e -> isPreyWolf(e)));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false,
                e -> e instanceof Player p && isPreyPlayer(p)));
    }

    /** A wild wolf, or a tamed one only when this party knows where its pack rests. Never anything else: hunters ignore the other animals. */
    public boolean isPreyWolf(LivingEntity entity) {
        if (!(entity instanceof Wolf wolf) || !wolf.isAlive()) return false;
        if (!wolf.isTame()) return true;
        if (!(this.level() instanceof ServerLevel level)) return false;
        WolfPackData.Pack pack = WolfPackData.get(level).packOf(wolf.getUUID());
        return pack != null && HuntRegistry.party(this.party, level.getGameTime()).knowsPack(pack.id);
    }

    /** A wolf-form player who is not under the Peace effect and is not being sheltered by a village that adores them. */
    public boolean isPreyPlayer(Player player) {
        if (!player.isAlive() || player.isSpectator() || player.isCreative()) return false;
        if (!ModEffects.isWolf(player) || ModEffects.hasPeace(player)) return false;
        if (this.level() instanceof ServerLevel level) {
            // a village that holds you in esteem, with neighbours on your side, does not let hunters shoot you at its doorstep
            if (VillageStanding.of(level, player.getUUID(), this.blockPosition()) >= 41
                    && HunterSentiment.around(level, this.blockPosition()) > 0.25F) return false;
        }
        return true;
    }

    private boolean isPrey(LivingEntity entity) {
        return entity instanceof Player p ? isPreyPlayer(p) : isPreyWolf(entity);
    }

    // ------------------------------------------------------------------ the tick
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if ((this.tickCount + this.getId()) % SCAN_EVERY != 0 || !(this.level() instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        if (this.clues > 0 && now - this.lastClue > 1200L) {          // a cold trail loses a clue every minute
            this.clues--;
            this.lastClue = now;
        }
        if (this.trail != null && now > this.trailUntil) endTrail();
        if (getTarget() == null) scanForSigns(level, now);
        if (getRole() == HunterRole.LEADER) giveOrders(level, now);
    }

    private HuntRegistry.Party partyState(long now) {
        return HuntRegistry.party(this.party, now);
    }

    /** Once a second: does this hunter notice the signs of a wolf (or of a wolf-form player) nearby? */
    private void scanForSigns(ServerLevel level, long now) {
        HunterRole role = getRole();
        double range = role.signRange();
        AABB box = this.getBoundingBox().inflate(range, Math.min(range, 12.0D), range);
        List<LivingEntity> sources = new ArrayList<>();
        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, box, Wolf::isAlive)) {
            if (isPreyWolf(wolf) || wolf.isTame()) sources.add(wolf);     // a tame wolf still leaves tracks: they just are not prey yet
        }
        for (Player player : level.getEntitiesOfClass(Player.class, box, this::isPreyPlayer)) sources.add(player);
        if (sources.isEmpty()) return;

        for (LivingEntity source : sources) {
            double distance = this.distanceTo(source);
            double chance = role.skill() * 0.25D * (1.0D - distance / (range * 1.1D));
            int group = 0;
            for (LivingEntity other : sources) {
                if (other.distanceToSqr(source) < 100.0D) group++;
            }
            chance *= 1.0D + 0.25D * Math.min(6, group - 1);               // a big pack leaves more tracks (up to x2.5)
            if (source instanceof Player p && p.isCrouching()) chance *= 0.25D;
            if (source instanceof Wolf w && w.isInSittingPose()) chance *= 0.6D;
            if (this.random.nextDouble() >= chance) continue;              // roll first: the villager lookup below is the dear part
            double mood = HunterSentiment.detectMultiplier(HunterSentiment.around(level, source.blockPosition()));
            if (mood < 1.0D && this.random.nextDouble() > mood) continue;
            foundSign(level, source, now);
            return;                                                          // one sign per second is plenty
        }
    }

    private void foundSign(ServerLevel level, LivingEntity source, long now) {
        HunterRole role = getRole();
        this.clues += role.clueGain();
        this.lastClue = now;
        HuntRegistry.Party state = partyState(now);

        WolfPackData.Pack pack = source instanceof Wolf wolf ? WolfPackData.get(level).packOf(wolf.getUUID()) : null;
        if (pack != null) {
            boolean nearDen = pack.territory != null && source.blockPosition().distSqr(pack.territory) < 40.0D * 40.0D;
            HuntRegistry.addClue(state, pack.id, role.clueGain(), nearDen);
            // a bigger pack is easier to find: it needs fewer clues to give its den away
            int needed = Mth.clamp(9 - pack.size() / 2, 4, 9);
            if (!state.knowsPack(pack.id) && state.denCluesFor(pack.id) >= needed && pack.territory != null) {
                HuntRegistry.learnDen(state, pack.id, pack.territory, now);
                level.playSound(null, this.blockPosition(), SoundEvents.PILLAGER_CELEBRATE, this.getSoundSource(), 1.0F, 0.9F);
                alertParty(level, source.blockPosition(), now);
            }
        }
        level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getEyeY() + 0.4D, this.getZ(), 3, 0.15D, 0.05D, 0.15D, 0.0D);
        if (this.clues >= role.trailAt()) startTrail(level, source.blockPosition(), now);
    }

    private void startTrail(ServerLevel level, BlockPos where, long now) {
        this.trail = where;
        this.trailUntil = now + getRole().trailTicks();
        this.trailSearches = 0;
        if (now >= this.nextAlert) {
            this.nextAlert = now + 300L;
            alertParty(level, where, now);
        }
    }

    private void endTrail() {
        this.trail = null;
        this.trailSearches = 0;
        this.clues = Math.max(0, this.clues - 2);
    }

    /** Other hunters within earshot take up the trail and join this party (up to {@link #MAX_PARTY}). */
    private void alertParty(ServerLevel level, BlockPos where, long now) {
        AABB box = this.getBoundingBox().inflate(CALL_RANGE, 16.0D, CALL_RANGE);
        List<WolfHunter> hunters = level.getEntitiesOfClass(WolfHunter.class, box, h -> h != this && h.isAlive());
        int size = partyMembers(level, this.party);
        for (WolfHunter other : hunters) {
            if (!other.party.equals(this.party)) {
                if (size >= MAX_PARTY) continue;                 // a band, not an army
                HuntRegistry.merge(this.party, other.party, now);
                other.party = this.party;
                size++;
            }
            if (other.getTarget() == null && other.trail == null) other.startTrailQuiet(where, now);
        }
    }

    private void startTrailQuiet(BlockPos where, long now) {
        this.trail = where;
        this.trailUntil = now + getRole().trailTicks();
        this.trailSearches = 0;
    }

    /** How many live hunters of a party are within earshot of this one (this one included when it belongs to it). */
    private int partyMembers(ServerLevel level, UUID partyId) {
        AABB box = this.getBoundingBox().inflate(CALL_RANGE * 2.0D, 24.0D, CALL_RANGE * 2.0D);
        return level.getEntitiesOfClass(WolfHunter.class, box, h -> h.isAlive() && h.party.equals(partyId)).size();
    }

    /** The leader sends the party somewhere new now and then (an expedition), unless it already knows where a pack rests. */
    private void giveOrders(ServerLevel level, long now) {
        HuntRegistry.Party state = partyState(now);
        if (now < state.nextOrder) return;
        state.nextOrder = now + 2400L + this.random.nextInt(1200);
        if (state.hasDen(now) || this.anchor == null) return;
        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double distance = 40.0D + this.random.nextInt(40);
        int x = this.anchor.getX() + (int) Math.round(Math.cos(angle) * distance);
        int z = this.anchor.getZ() + (int) Math.round(Math.sin(angle) * distance);
        if (!level.hasChunkAt(new BlockPos(x, this.anchor.getY(), z))) return;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        state.patrolCenter = new BlockPos(x, y, z);
        state.patrolUntil = now + 2400L;
    }

    /** Where this hunter should be heading when nothing else is going on. */
    @Nullable
    private BlockPos patrolFocus(long now) {
        HuntRegistry.Party state = partyState(now);
        if (state.hasDen(now)) return state.denPos;
        if (state.patrolCenter != null && now < state.patrolUntil) return state.patrolCenter;
        return this.anchor;
    }

    // ------------------------------------------------------------------ fighting
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && this.level().getGameTime() < this.retreatUntil) return;   // falling back: no new fights
        LivingEntity before = getTarget();
        super.setTarget(target);
        if (target != null && target != before && this.level() instanceof ServerLevel level) {
            if (target instanceof ServerPlayer player) HunterEvents.villagersReact(level, this, player);
            callParty(level, target);
        }
    }

    /** First contact: every hunter of the party within earshot joins the fight (at most one call every 15 seconds). */
    private void callParty(ServerLevel level, LivingEntity target) {
        long now = level.getGameTime();
        if (now < this.nextCall) return;
        this.nextCall = now + 300L;
        AABB box = this.getBoundingBox().inflate(CALL_RANGE, 16.0D, CALL_RANGE);
        for (WolfHunter other : level.getEntitiesOfClass(WolfHunter.class, box,
                h -> h != this && h.isAlive() && h.party.equals(this.party) && h.getTarget() == null)) {
            if (other.isPrey(target)) other.setTarget(target);
        }
    }

    private void refreshCache(ServerLevel level) {
        long now = level.getGameTime();
        if (now - this.cacheTick < 10L) return;
        this.cacheTick = now;
        AABB box = this.getBoundingBox().inflate(14.0D, 6.0D, 14.0D);
        int prey = 0;
        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, box, w -> w.isAlive() && !w.isInSittingPose())) {
            if (isPreyWolf(wolf)) prey++;
        }
        for (Player player : level.getEntitiesOfClass(Player.class, box, this::isPreyPlayer)) prey++;
        this.cachedPrey = prey;
        this.cachedAllies = level.getEntitiesOfClass(WolfHunter.class, box.inflate(4.0D), h -> h != this && h.isAlive()).size();
    }

    /** True when the fight is lost: badly hurt, or the wolves clearly outnumber this hunter and its friends. */
    boolean shouldRetreat() {
        if (getTarget() == null || !(this.level() instanceof ServerLevel level)) return false;
        HunterRole role = getRole();
        if (this.getHealth() < this.getMaxHealth() * role.retreatHealth()) return true;
        refreshCache(level);
        if (role == HunterRole.LEADER && this.cachedAllies == 0 && this.cachedPrey >= 3) return true;   // never alone against a pack
        return this.cachedPrey > (this.cachedAllies + 1) * role.courage() + 0.5D;
    }

    void beginRetreat(ServerLevel level) {
        long now = level.getGameTime();
        this.retreatUntil = now + 200L;
        LivingEntity target = getTarget();
        super.setTarget(null);
        // tell the others where the pack is: the retreat is not a surrender
        if (target != null) startTrail(level, target.blockPosition(), now);
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living && isPrey(living)) {
            this.clues = Math.max(this.clues, getRole().trailAt());     // blood in the snow: it will not lose this trail easily
        }
        return hit;
    }

    // ------------------------------------------------------------------ sounds
    @Nullable @Override protected SoundEvent getAmbientSound() { return SoundEvents.PILLAGER_AMBIENT; }
    @Nullable @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PILLAGER_HURT; }
    @Nullable @Override protected SoundEvent getDeathSound() { return SoundEvents.PILLAGER_DEATH; }

    // ================================================================== goals
    /** Falls back from a lost fight: runs away from the wolves towards the rest of the party for a few seconds. */
    static final class RetreatGoal extends Goal {
        private final WolfHunter hunter;
        private int ticks;

        RetreatGoal(WolfHunter hunter) {
            this.hunter = hunter;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return hunter.getTarget() != null && hunter.shouldRetreat();    // shouldRetreat() caches its surroundings, so this is cheap
        }

        @Override
        public void start() {
            if (hunter.level() instanceof ServerLevel level && hunter.getTarget() != null) hunter.beginRetreat(level);
            this.ticks = 160;
            run();
        }

        private void run() {
            Vec3 from = hunter.getTarget() != null ? hunter.getTarget().position() : hunter.position();
            Vec3 away = DefaultRandomPos.getPosAway(hunter, 16, 7, from);
            if (away != null) hunter.getNavigation().moveTo(away.x, away.y, away.z, 1.25D);
        }

        @Override
        public boolean canContinueToUse() {
            return this.ticks > 0 && hunter.level().getGameTime() < hunter.retreatUntil;
        }

        @Override
        public void tick() {
            this.ticks--;
            if (hunter.getNavigation().isDone()) run();
        }
    }

    /** Follows the last sign it found; on arrival it looks around, and either finds its prey or moves on a little. */
    static final class TrailGoal extends Goal {
        private final WolfHunter hunter;
        private final double speed;
        private int repath;

        TrailGoal(WolfHunter hunter, double speed) {
            this.hunter = hunter;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return hunter.trail != null && hunter.getTarget() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            BlockPos trail = hunter.trail;
            if (trail == null) return;
            double distance = hunter.position().distanceTo(Vec3.atBottomCenterOf(trail));
            if (distance < 6.0D) {
                hunter.getNavigation().stop();
                if (hunter.tickCount % 20 == 0 && hunter.level() instanceof ServerLevel level) hunter.investigate(level);
                return;
            }
            if (--this.repath <= 0 || hunter.getNavigation().isDone()) {
                this.repath = 20;
                if (!hunter.getNavigation().moveTo(trail.getX() + 0.5D, trail.getY(), trail.getZ() + 0.5D, this.speed)) {
                    if (++hunter.trailSearches >= 5) hunter.endTrail();       // cannot get there: the trail is lost
                }
            }
        }

        @Override
        public void stop() {
            hunter.getNavigation().stop();
        }
    }

    /** What to do at the end of a trail: look for the wolves, move the trail to where they are, or give up after a few tries. */
    void investigate(ServerLevel level) {
        double range = getRole().signRange() * 1.4D;
        AABB box = this.getBoundingBox().inflate(range, Math.min(range, 12.0D), range);
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, box, this::isPreyWolf)) {
            double d = this.distanceToSqr(wolf);
            if (d < best) { best = d; nearest = wolf; }
        }
        for (Player player : level.getEntitiesOfClass(Player.class, box, this::isPreyPlayer)) {
            double d = this.distanceToSqr(player);
            if (d < best) { best = d; nearest = player; }
        }
        long now = level.getGameTime();
        if (nearest != null) {
            this.trail = nearest.blockPosition();
            this.trailUntil = now + getRole().trailTicks() / 2;
            this.trailSearches = 0;
            if (best < 24.0D * 24.0D && this.hasLineOfSight(nearest)) setTarget(nearest);
            return;
        }
        if (++this.trailSearches >= 3 || this.trail == null) {
            endTrail();
            return;
        }
        // the wolves moved on: look a little further along
        this.trail = this.trail.offset(this.random.nextInt(21) - 10, 0, this.random.nextInt(21) - 10);
    }

    /** Walks around the spot where it spawned, or wherever the leader (or a discovered den) points. */
    static final class PatrolGoal extends Goal {
        private final WolfHunter hunter;
        private final double speed;
        private int cooldown;
        @Nullable private Vec3 destination;

        PatrolGoal(WolfHunter hunter, double speed) {
            this.hunter = hunter;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (hunter.getTarget() != null || hunter.trail != null || !hunter.getNavigation().isDone()) return false;
            if (--this.cooldown > 0) return false;
            this.cooldown = 40 + hunter.getRandom().nextInt(80);
            this.destination = hunter.pickPatrolPoint();
            return this.destination != null;
        }

        @Override
        public void start() {
            if (this.destination != null) {
                hunter.getNavigation().moveTo(this.destination.x, this.destination.y, this.destination.z, this.speed);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return hunter.getTarget() == null && hunter.trail == null && !hunter.getNavigation().isDone();
        }
    }

    @Nullable
    Vec3 pickPatrolPoint() {
        long now = this.level().getGameTime();
        BlockPos focus = patrolFocus(now);
        if (focus != null && this.position().distanceToSqr(Vec3.atBottomCenterOf(focus)) > 14.0D * 14.0D) {
            Vec3 towards = DefaultRandomPos.getPosTowards(this, 14, 6, Vec3.atBottomCenterOf(focus), Math.PI / 2.0D);
            if (towards != null) return towards;
        }
        return LandRandomPos.getPos(this, 10, 5);
    }
}
