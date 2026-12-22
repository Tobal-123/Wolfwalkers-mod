package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.chess.ChessSeats;
import com.example.wolfwalkers.village.VillageStanding;
import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.util.WolfForm;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.SimpleContainer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.InteractGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A wild villager. By day it is a person; at night it turns into a wolf (a wolfwalker).
 * A right-click opens the same conversation screen as with any villager (see village/VillagerTalk), in either form.
 *
 * Behaviour:
 *  - Threatened (a monster close by, or hurt by anybody) it shifts into a wolf to fight, whatever the hour, and
 *    goes back to being a person some seconds after the danger has passed. Hurt one and the whole village answers.
 *  - Doors: it opens one only when its path needs it, closes it behind itself when nobody else is about to use it, and
 *    only goes in or out of a house now and then, by its own choice (see NpcDoorGoal and NpcStrollGoal).
 *  - The Shaman heals the wounded around him; the Baker bakes; the Guard fights in both forms with twice the health,
 *    twice the damage and heavy armor (see applyRoleStats), and wears wolf armor that shows when it turns wolf.
 */
public class WolfwalkerNpc extends AbstractVillager {
    private static final EntityDataAccessor<Integer> ROLE =
            SynchedEntityData.defineId(WolfwalkerNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WOLF_FORM =
            SynchedEntityData.defineId(WolfwalkerNpc.class, EntityDataSerializers.BOOLEAN);
    private static final UUID WOLF_HEALTH_ID = UUID.fromString("0c8e4f7b-3a21-4d5e-9f60-b2a1d7c3e805");
    private static final UUID WOLF_SPEED_ID = UUID.fromString("5b3f8e1a-2c7d-4a96-b1e0-9d4c6a7f2e11");
    private static final UUID GUARD_HEALTH_ID = UUID.fromString("7d2c9a40-81b3-4e6f-a5d7-3f0e1b8c4a92");
    private static final UUID GUARD_DAMAGE_ID = UUID.fromString("e4a61f93-0b7c-4d28-9c35-6a1d8f2e7b40");
    private static final UUID GUARD_ARMOR_ID = UUID.fromString("2b8f5d17-c690-4a3e-8e41-d7a3c9f06b58");
    private static final UUID GUARD_TOUGHNESS_ID = UUID.fromString("90c3e7a2-5f14-4b86-b2d9-1e6a4c8f3d70");
    private static final UUID GUARD_KNOCKBACK_ID = UUID.fromString("f1d84b36-27a9-4c05-83be-5c0e9a7d1f62");
    /** Health a wolf form adds. */
    private static final double WOLF_HEALTH_BONUS = 10.0D;
    /** Extra path cost of going through a shut door (see the constructor and NpcDoorGoal). */
    private static final float DOOR_PATH_COST = 1.5F;

    @Nullable
    private BlockPos home;
    /** Two personalities: one used in human form, one in wolf form (see Personalities). -1 = not rolled yet. */
    private int humanPersonality = -1;
    private int wolfPersonality = -1;
    /** Ticks left of "I am in a fight": keeps the wolf form on during the day. Not saved on purpose. */
    private int combatTicks = 0;
    /** The goods are restocked the first dawn after a night as a wolf. */
    private boolean restockPending = false;
    private boolean geared = false;
    /** Food points (0..24) the villager has stored, like a vanilla villager's food level; see {@link #canBreedNow()}. */
    private int foodLevel;
    private long roomCheckedAt = -1000L;
    private boolean roomCached;
    private static final int FOOD_TO_BREED = 12, FOOD_CAP = 24, FOOD_EVERY_TICKS = 600, BREED_COOLDOWN = 6000;

    public WolfwalkerNpc(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        if (this.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
        }
        // a shut door costs a little to walk through (an open way round is preferred), but it is never forbidden
        this.setPathfindingMalus(BlockPathTypes.WALKABLE_DOOR, DOOR_PATH_COST);
        this.setPersistenceRequired();
        this.setCanPickUpLoot(true);        // picks up the food a player throws (see wantsToPickUp)
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D);
    }

    /** A villager that is not ready to fight (a person, not a guard) runs when it is hurt or on fire. */
    public boolean isFighter() {
        return this.isWolfForm() || this.getRole() == WolfwalkerRole.GUARD;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.55D) {
            @Override
            public boolean canUse() {
                return !WolfwalkerNpc.this.isFighter() && super.canUse();
            }
        });
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(4, new NpcDoorGoal(this));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.45D));
        this.goalSelector.addGoal(6, new NpcBreedGoal(this));
        this.goalSelector.addGoal(8, new NpcStrollGoal(this, 0.4D));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        // Whoever hurts one of them is answered by all of them (setAlertOthers with no arguments = the whole village).
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        // Wolves defend the village from monsters; the guard does it in both forms.
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::shouldAttack));
    }

    /** A child does not fight (it still runs from danger: see the panic goal). */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !this.isBaby() && super.canAttack(target);
    }

    private boolean shouldAttack(LivingEntity target) {
        if (!(target instanceof Enemy) || target instanceof WolfwalkerNpc) return false;
        if (this.getRole() == WolfwalkerRole.GUARD) return true;
        return this.isWolfForm() && !(target instanceof Creeper);   // wolves do not walk into creeper blasts
    }

    // ---------------------------------------------------------------- data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ROLE, 0);
        this.entityData.define(WOLF_FORM, false);
    }

    public WolfwalkerRole getRole() { return WolfwalkerRole.byId(this.entityData.get(ROLE)); }
    public void setRole(WolfwalkerRole role) {
        this.entityData.set(ROLE, role.ordinal());
        this.applyRoleStats();
    }
    public boolean isWolfForm() { return this.entityData.get(WOLF_FORM); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (WOLF_FORM.equals(key)) {
            // La forma ya está sincronizada: ahora recalculamos la hitbox y la altura de los ojos.
            this.refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions size = this.isWolfForm() ? WolfForm.WOLF_SIZE : WolfForm.HUMAN_SIZE;
        return this.isBaby() ? size.scale(0.5F) : size;      // a child is half as big
    }

    /**
     * The villager's own eye height (1.62) sits above a 0.85 tall wolf box: in a one-block tunnel the eyes would be
     * inside the ceiling and the wolf would take suffocation damage. In wolf form the eyes follow the wolf's box.
     */
    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return this.isWolfForm() ? WolfForm.WOLF_EYES : super.getStandingEyeHeight(pose, dimensions);
    }

    private void rollPersonalities() {
        if (this.humanPersonality < 0) this.humanPersonality = Personalities.randomHuman(this.random);
        if (this.wolfPersonality < 0) this.wolfPersonality = Personalities.randomWolf(this.random);
    }

    /**
     * Gives a freshly spawned villager personalities that its neighbours do not have, so a village does not
     * repeat itself. When no neighbour is visible (structure generation cannot see other entities) the choice
     * is spread by job and by village area instead, which keeps the 7 jobs of one village all different.
     */
    private void assignPersonalities(ServerLevelAccessor level) {
        if (this.humanPersonality >= 0 && this.wolfPersonality >= 0) return;
        Set<Integer> usedHuman = new HashSet<>();
        Set<Integer> usedWolf = new HashSet<>();
        for (WolfwalkerNpc other : level.getEntitiesOfClass(WolfwalkerNpc.class,
                this.getBoundingBox().inflate(64.0D), o -> o != this)) {
            usedHuman.add(other.humanPersonality);
            usedWolf.add(other.wolfPersonality);
        }
        if (usedHuman.isEmpty() && usedWolf.isEmpty()) {
            BlockPos pos = this.blockPosition();
            int area = Math.floorMod(Math.floorDiv(pos.getX(), 96) * 73856093 ^ Math.floorDiv(pos.getZ(), 96) * 19349663, 1 << 20);
            int job = this.getRole().ordinal();
            // 7 and 11 are coprime with 40 and 30, so different jobs never land on the same personality
            this.humanPersonality = Math.floorMod(area + job * 7 + this.random.nextInt(2), Personalities.HUMAN.length);
            this.wolfPersonality = Math.floorMod(area / 3 + job * 11 + this.random.nextInt(2), Personalities.WOLF.length);
        } else {
            this.humanPersonality = Personalities.pickUnused(false, usedHuman, this.random);
            this.wolfPersonality = Personalities.pickUnused(true, usedWolf, this.random);
        }
    }

    public int getHumanPersonality() { rollPersonalities(); return this.humanPersonality; }
    public int getWolfPersonality() { rollPersonalities(); return this.wolfPersonality; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("HumanPers", getHumanPersonality());
        tag.putInt("WolfPers", getWolfPersonality());
        tag.putInt("Role", this.entityData.get(ROLE));
        tag.putBoolean("WolfForm", this.isWolfForm());
        tag.putInt("BakeBatch", this.bakeBatch);
        tag.putBoolean("GuardGeared", this.geared);
        tag.putInt("FoodLevel", this.foodLevel);
        if (this.home != null) {
            tag.putInt("HomeX", this.home.getX());
            tag.putInt("HomeY", this.home.getY());
            tag.putInt("HomeZ", this.home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("HumanPers")) this.humanPersonality = Math.floorMod(tag.getInt("HumanPers"), Personalities.HUMAN.length);
        if (tag.contains("WolfPers")) this.wolfPersonality = Math.floorMod(tag.getInt("WolfPers"), Personalities.WOLF.length);
        rollPersonalities();   // villagers saved by an older version get theirs now
        if (tag.contains("Role")) {
            this.entityData.set(ROLE, Math.floorMod(tag.getInt("Role"), WolfwalkerRole.COUNT));
        }
        this.bakeBatch = tag.getInt("BakeBatch");
        this.geared = tag.getBoolean("GuardGeared");
        this.foodLevel = Math.max(0, Math.min(FOOD_CAP, tag.getInt("FoodLevel")));
        this.applyRoleStats();
        this.applyForm(tag.getBoolean("WolfForm"));
        this.equipGuardGear();   // a guard made by a spawn egg is loaded from the egg's tag, after finalizeSpawn
        if (tag.contains("HomeX")) {
            this.home = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
            this.restrictTo(this.home, 28);
        }
        this.setPersistenceRequired();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        if (tag != null && tag.contains("Role")) {
            this.setRole(WolfwalkerRole.byId(tag.getInt("Role")));   // villagers placed by a structure keep their job
        } else {
            this.setRole(WolfwalkerRole.randomCivilian(this.random));
        }
        this.home = this.blockPosition();
        this.restrictTo(this.home, 28);
        assignPersonalities(level);
        this.applyForm(isNightNow());
        this.equipGuardGear();
        this.setHealth(this.getMaxHealth());
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    // ---------------------------------------------------------------- children
    /**
     * Wolfwalkers have children like vanilla villagers do: two willing adults (enough food, not on cooldown) meet in a
     * village that has a free bed, and a child is born (see {@link NpcBreedGoal}). It grows up in 20 minutes.
     */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return ModEntities.WOLFWALKER.get().create(level);
    }

    /** How many food points an item is worth to a villager (vanilla values, plus the wolfwalker foods). */
    public static int foodValue(ItemStack stack) {
        if (stack.is(Items.BREAD) || stack.is(ModItems.PAN_DE_PASCUA.get())) return 4;
        if (stack.is(Items.POTATO) || stack.is(Items.CARROT) || stack.is(Items.BEETROOT)) return 1;
        if (stack.is(Items.BAKED_POTATO) || stack.is(ModItems.GINGERBREAD_COOKIE.get())) return 2;
        return 0;
    }

    @Override
    public boolean wantsToPickUp(ItemStack stack) {
        return !this.isBaby() && foodValue(stack) > 0 && this.getInventory().canAddItem(stack);
    }

    @Override
    protected void pickUpItem(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (!this.wantsToPickUp(stack)) return;
        SimpleContainer inventory = this.getInventory();
        this.onItemPickup(item);
        this.take(item, stack.getCount());
        ItemStack left = inventory.addItem(stack);
        if (left.isEmpty()) item.discard(); else stack.setCount(left.getCount());
    }

    public int foodPoints() {
        int points = this.foodLevel;
        SimpleContainer inventory = this.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack s = inventory.getItem(i);
            points += foodValue(s) * s.getCount();
        }
        return points;
    }

    /** Spends food points: first the stored ones, then items from the inventory. */
    public void useUpFood(int points) {
        int fromStore = Math.min(this.foodLevel, points);
        this.foodLevel -= fromStore;
        points -= fromStore;
        SimpleContainer inventory = this.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && points > 0; i++) {
            ItemStack s = inventory.getItem(i);
            int value = foodValue(s);
            while (value > 0 && !s.isEmpty() && points > 0) {
                s.shrink(1);
                points -= value;
            }
        }
    }

    /** Willing to have a child right now: grown up, off cooldown, awake, in good form, and with food. */
    public boolean canBreedNow() {
        return !this.isBaby() && this.getAge() == 0 && !this.isSleeping() && !this.isWolfForm() && this.getTarget() == null
                && !(this instanceof com.example.wolfwalkers.trader.Traveler) && !this.isTrading()
                && !ChessSeats.isSeated(this)
                && this.foodPoints() >= FOOD_TO_BREED;
    }

    /** A free bed nearby, as in vanilla: more beds within 20 blocks than people living there (children count). */
    public boolean hasRoomForChild(ServerLevel level) {
        long now = level.getGameTime();
        if (now - this.roomCheckedAt < 400L) return this.roomCached;
        this.roomCheckedAt = now;
        BlockPos c = this.blockPosition();
        int beds = 0;
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-20, -6, -20), c.offset(20, 6, 20))) {
            net.minecraft.world.level.block.state.BlockState state = level.getBlockState(p);
            if (state.is(com.example.wolfwalkers.registry.ModBlocks.STRAW_BED.get())) {
                beds++;
            } else if (state.is(BlockTags.BEDS)
                    && (!state.hasProperty(net.minecraft.world.level.block.BedBlock.PART)
                    || state.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD)) {
                beds++;
            }
        }
        int people = level.getEntitiesOfClass(WolfwalkerNpc.class, this.getBoundingBox().inflate(20.0D),
                o -> !(o instanceof com.example.wolfwalkers.trader.Traveler)).size();
        this.roomCached = beds > people;
        return this.roomCached;
    }

    /** Called by the breeding goal once two of them have met: a child is born and both parents rest. */
    public void haveChildWith(ServerLevel level, WolfwalkerNpc partner) {
        AgeableMob made = this.getBreedOffspring(level, partner);
        if (!(made instanceof WolfwalkerNpc child)) return;
        child.moveTo(this.getX(), this.getY(), this.getZ(), 0.0F, 0.0F);
        child.finalizeSpawn(level, level.getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.BREEDING, null, null);
        child.setBaby(true);
        level.addFreshEntityWithPassengers(child);
        for (WolfwalkerNpc parent : new WolfwalkerNpc[]{this, partner}) {
            parent.useUpFood(FOOD_TO_BREED);
            parent.setAge(BREED_COOLDOWN);                  // cannot breed again for 5 minutes, like a vanilla villager
            level.sendParticles(ParticleTypes.HEART, parent.getX(), parent.getY() + 1.6D, parent.getZ(), 5, 0.4D, 0.3D, 0.4D, 0.0D);
        }
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, child.getX(), child.getY() + 0.6D, child.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.0D);
    }

    // ---------------------------------------------------------------- guard
    /**
     * The guard has double the health, double the damage and the armor of a soldier (plus the wolf armor it wears):
     * 40 health (60 as a wolf) against 20 (30), 8 damage against 4. Other jobs get none of this.
     */
    private void applyRoleStats() {
        boolean guard = this.getRole() == WolfwalkerRole.GUARD;
        setModifier(Attributes.MAX_HEALTH, GUARD_HEALTH_ID, "Guard health", 1.0D, AttributeModifier.Operation.MULTIPLY_BASE, guard);
        setModifier(Attributes.ATTACK_DAMAGE, GUARD_DAMAGE_ID, "Guard strength", 1.0D, AttributeModifier.Operation.MULTIPLY_BASE, guard);
        setModifier(Attributes.ARMOR, GUARD_ARMOR_ID, "Guard armor", 4.0D, AttributeModifier.Operation.ADDITION, guard);
        setModifier(Attributes.ARMOR_TOUGHNESS, GUARD_TOUGHNESS_ID, "Guard toughness", 2.0D, AttributeModifier.Operation.ADDITION, guard);
        setModifier(Attributes.KNOCKBACK_RESISTANCE, GUARD_KNOCKBACK_ID, "Guard stance", 0.5D, AttributeModifier.Operation.ADDITION, guard);
    }

    private void setModifier(Attribute attribute, UUID id, String name, double amount,
                             AttributeModifier.Operation operation, boolean on) {
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance == null) return;
        boolean has = instance.getModifier(id) != null;
        if (on && !has) {
            instance.addPermanentModifier(new AttributeModifier(id, name, amount, operation));
        } else if (!on && has) {
            instance.removeModifier(id);
        }
    }

    /** Once, when it becomes a guard: wolf armor on its back (shown when it turns wolf) and full health. */
    private void equipGuardGear() {
        if (this.geared || this.getRole() != WolfwalkerRole.GUARD) return;
        this.geared = true;
        if (this.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) {
            float roll = this.random.nextFloat();
            ItemStack armor = new ItemStack(roll < 0.12F ? ModItems.DIAMOND_WOLF_ARMOR.get()
                    : roll < 0.40F ? ModItems.GOLD_WOLF_ARMOR.get() : ModItems.IRON_WOLF_ARMOR.get());
            this.setItemSlot(EquipmentSlot.CHEST, armor);
            this.setDropChance(EquipmentSlot.CHEST, 0.1F);
        }
        this.applyForm(this.isWolfForm());
        this.setHealth(this.getMaxHealth());
    }

    // ---------------------------------------------------------------- night / day
    private boolean isNightNow() {
        long time = this.level().getDayTime() % 24000L;
        return time >= 13000L && time < 23200L;
    }

    /** Sets the form without any effects. */
    private void applyForm(boolean wolf) {
        this.entityData.set(WOLF_FORM, wolf);
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(WOLF_SPEED_ID);
            if (wolf) {
                speed.addTransientModifier(new AttributeModifier(WOLF_SPEED_ID, "Wolfwalker form",
                        0.45D, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
        // wolves are tougher: +10 max health (saved with the entity, so a reload does not lose it).
        // A guard's x2 multiplier applies on top of it: (20 + 10) x 2 = 60 as a wolf, 40 as a person.
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            boolean has = health.getModifier(WOLF_HEALTH_ID) != null;
            if (wolf && !has) {
                health.addPermanentModifier(new AttributeModifier(WOLF_HEALTH_ID, "Wolfwalker health",
                        WOLF_HEALTH_BONUS, AttributeModifier.Operation.ADDITION));
            } else if (!wolf && has) {
                health.removeModifier(WOLF_HEALTH_ID);
                if (this.getHealth() > this.getMaxHealth()) this.setHealth(this.getMaxHealth());
            }
        }
        this.refreshDimensions();
    }

    private void transform(boolean wolf) {
        if (!wolf && !WolfForm.hasRoomForHuman(this)) {
            return;   // no cabe la caja humana aquí: se queda lobo (vale para cualquier llamada, no solo la del tick)
        }
        float ratio = this.getHealth() / Math.max(1.0F, this.getMaxHealth());
        this.applyForm(wolf);
        this.setHealth(Math.max(1.0F, ratio * this.getMaxHealth()));
        if (this.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, this.getX(), this.getY() + 0.5D, this.getZ(),
                    14, 0.3D, 0.4D, 0.3D, 0.04D);
            server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 0.6D, this.getZ(),
                    10, 0.3D, 0.4D, 0.3D, 0.03D);
            server.playSound(null, this.blockPosition(),
                    wolf ? SoundEvents.WOLF_HOWL : SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.NEUTRAL, wolf ? 0.8F : 1.2F, wolf ? 1.0F : 0.8F);
        }
        if (!wolf) {
            this.setTarget(null);
            if (this.restockPending && !isNightNow()) {
                this.restockPending = false;
                for (MerchantOffer offer : this.getOffers()) {
                    offer.resetUses(); // goods are restocked every dawn (not after every scuffle)
                }
                if (this.getRole() == WolfwalkerRole.BAKER) {
                    this.bake();   // the first batch of the day comes out with the sunrise
                }
            }
        }
    }

    /**
     * Servidor y cliente: reparamos la hitbox antes y después del tick vanilla.
     * Así evitamos que la lógica de movimiento/colisión de ese mismo tick use la caja humana
     * justo después de que el NPC haya cambiado a su forma de lobo.
     */
    @Override
    public void tick() {
        if (this.isWolfForm()) {
            WolfForm.ensureWolfSize(this);
        }

        super.tick();

        if (this.isWolfForm()) {
            WolfForm.ensureWolfSize(this);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!this.isBaby() && this.tickCount % FOOD_EVERY_TICKS == 0 && this.foodLevel < FOOD_CAP) {
            this.foodLevel++;        // it forages a little for itself; a player's gift of food makes it quicker
        }
        if (this.home == null) {
            this.home = this.blockPosition();
        }
        if (!this.hasRestriction()) {
            this.restrictTo(this.home, 28);
        }
        if (this.tickCount % 20 == 0 && this.isWolfForm() && this.getHealth() < this.getMaxHealth()
                && this.getHealth() >= this.getMaxHealth() * 0.4F) {
            this.heal(1.0F);   // superficial wounds close fast
        }
        if (this.getRole() == WolfwalkerRole.BAKER && !this.isWolfForm() && !this.isTrading()
                && !ChessSeats.isSeated(this) && this.tickCount % BAKE_INTERVAL == BAKE_INTERVAL / 2) {
            this.bake();
        }
        if (this.tickCount % 20 == 0 && !this.isTrading()) {
            if (this.combatTicks > 0) {
                this.combatTicks = Math.max(0, this.combatTicks - 20);
            }
            // danger close by: become a wolf and fight, even at noon
            if (!this.level().getEntitiesOfClass(Monster.class, this.getBoundingBox().inflate(10.0D, 4.0D, 10.0D),
                    Monster::isAlive).isEmpty()) {
                this.combatTicks = Math.max(this.combatTicks, 200);
            }
            boolean night = isNightNow();
            if (night) {
                this.restockPending = true;
            }
            boolean wantWolf = night || this.combatTicks > 0;
            // Back to a person only if the 0.6 x 1.8 box fits here; otherwise stay a wolf and try again next second.
            if (wantWolf != this.isWolfForm() && (wantWolf || WolfForm.hasRoomForHuman(this))) {
                this.transform(wantWolf);
            }
        }
        if (this.getRole() == WolfwalkerRole.SHAMAN && this.tickCount % 100 == 37 && !this.isTrading()
                && this.getTarget() == null && !ChessSeats.isSeated(this)) {
            this.tendWounded();
        }
    }

    /** Being hurt by anybody puts the villager on guard for half a minute. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && source.getEntity() instanceof LivingEntity) {
            this.combatTicks = Math.max(this.combatTicks, 600);
        }
        return hurt;
    }

    /** Called by a village raid: a raider is close, so this villager shifts into a wolf (the form check runs every second) and goes for it. */
    public void alarm(LivingEntity raider) {
        this.combatTicks = Math.max(this.combatTicks, 600);
        if (raider.isAlive() && this.getTarget() != raider) this.setTarget(raider);
    }

    /** The shaman mends the wounded around him: his neighbours, their villagers, tamed wolves and wolf-form players. */
    private void tendWounded() {
        List<LivingEntity> wounded = this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(6.0D, 3.0D, 6.0D),
                e -> e != this && e.isAlive() && e.getHealth() < e.getMaxHealth()
                        && (e instanceof WolfwalkerNpc || e instanceof Villager
                        || (e instanceof Wolf wolf && wolf.isTame())
                        || (e instanceof Player player && ModEffects.isWolf(player))));
        if (wounded.isEmpty()) return;
        this.swing(InteractionHand.MAIN_HAND);
        for (LivingEntity entity : wounded) {
            entity.heal(2.0F);
            if (this.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HEART, entity.getX(), entity.getEyeY() + 0.3D, entity.getZ(),
                        2, 0.25D, 0.15D, 0.25D, 0.0D);
            }
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.8F, 1.4F);
    }

    // ---------------------------------------------------------------- baking
    /** The baker pulls a fresh batch out of the oven every minute (by day), so bread never runs out for long. */
    private static final int BAKE_INTERVAL = 1200;
    /** Loose loaves lying around the baker beyond this number mean nobody is picking them up: stop baking more. */
    private static final int MAX_LOOSE_LOAVES = 8;

    private int bakeBatch = 0;

    /**
     * The baker really bakes: every batch is 2 or 3 loaves of bread, and every second batch also a Pan de Pascua.
     * They are dropped next to him (anybody can pick them up). His trade offers are restocked too.
     */
    private void bake() {
        boolean restocked = false;
        for (MerchantOffer offer : this.getOffers()) {
            ItemStack result = offer.getResult();
            if (offer.getUses() > 0 && (result.is(Items.BREAD) || result.is(ModItems.PAN_DE_PASCUA.get())
                    || result.is(ModItems.GINGERBREAD_COOKIE.get()))) {
                offer.resetUses();
                restocked = true;
            }
        }
        this.swing(InteractionHand.MAIN_HAND);
        if (!(this.level() instanceof ServerLevel server)) return;

        int loose = server.getEntitiesOfClass(ItemEntity.class, this.getBoundingBox().inflate(6.0D),
                e -> e.getItem().is(Items.BREAD) || e.getItem().is(ModItems.PAN_DE_PASCUA.get())).size();
        boolean baked = false;
        if (loose < MAX_LOOSE_LOAVES) {
            this.bakeBatch++;
            this.spawnAtLocation(new ItemStack(Items.BREAD, 2 + this.random.nextInt(2)));
            if (this.bakeBatch % 2 == 0) {
                this.spawnAtLocation(new ItemStack(ModItems.PAN_DE_PASCUA.get()));
            }
            baked = true;
        }
        server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 1.9D, this.getZ(),
                2, 0.2D, 0.1D, 0.2D, 0.01D);
        if (restocked || baked) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, this.getX(), this.getY() + 1.2D, this.getZ(),
                    5, 0.3D, 0.3D, 0.3D, 0.0D);
        }
        server.playSound(null, this.blockPosition(), SoundEvents.CAMPFIRE_CRACKLE, SoundSource.NEUTRAL, 0.8F, 1.0F);
    }

    // ---------------------------------------------------------------- talking & trading
    /** Called by the conversation screen's "Trade" button (see village/VillagerTalk). */
    public void startTrading(Player player) {
        if (!this.isAlive() || this.isTrading() || this.isBaby()) return;
        if (this.getOffers().isEmpty()) {
            this.talk(player);
            return;
        }
        this.applyDiscounts(player);
        this.setTradingPlayer(player);
        this.openTradingScreen(player, this.getDisplayName(), 1);
    }

    /**
     * What is said depends on the personality of the form it is in right now (wolf personality at night,
     * human personality by day), on whether the player is a wolf too (kin), and, one time in four, on its job.
     */
    public Component line(Player player) {
        boolean npcWolf = this.isWolfForm();
        if (this.random.nextInt(4) == 0) return workLine();
        int personality = npcWolf ? getWolfPersonality() : getHumanPersonality();
        return Personalities.line(this.getUUID(), npcWolf, personality, ModEffects.isWolf(player), this.random);
    }

    public Component workLine() {
        return Lang.tr("dialogue.wolfwalkers.role." + this.getRole().id() + (this.isWolfForm() ? ".wolf" : ".human"));
    }

    /** Says it in the chat (used when a wolf-form player writes there). */
    public void talk(Player player) {
        boolean npcWolf = this.isWolfForm();
        Personalities.say(player, this, this.getDisplayName(), line(player), npcWolf,
                npcWolf ? getWolfPersonality() : getHumanPersonality(), this.getAmbientSound(), this.getVoicePitch());
    }

    /** Says a line in this villager's voice (used by the welcome greetings). */
    public void speak(Player player, Component line, boolean npcWolf, int personality) {
        Personalities.say(player, this, this.getDisplayName(), line, npcWolf, personality,
                this.getAmbientSound(), this.getVoicePitch());
    }

    /** Better prices for wolf-form players, for those the village adores and for whoever has done it favours. */
    private void applyDiscounts(Player player) {
        boolean wolf = ModEffects.isWolf(player);
        boolean adored = this.level() instanceof ServerLevel server
                && VillageStanding.isAdored(VillageStanding.of(server, player.getUUID(), this.blockPosition()));
        int goodwill = this.getPersistentData().getInt(GOODWILL + player.getUUID());
        for (MerchantOffer offer : this.getOffers()) {
            offer.resetSpecialPriceDiff();
            int discount = goodwill / 20 + (adored ? 2 : 0);
            if (wolf) discount += Math.max(1, offer.getBaseCostA().getCount() / 4);
            if (discount > 0) offer.addToSpecialPriceDiff(-discount);
        }
    }

    private static final String GOODWILL = "WwGoodwill_";

    public void addGoodwill(UUID player, int amount) {
        String key = GOODWILL + player;
        this.getPersistentData().putInt(key, Math.min(40, this.getPersistentData().getInt(key) + amount));
    }

    public void clearGoodwill(UUID player) {
        this.getPersistentData().remove(GOODWILL + player);
    }

    @Override
    protected void updateTrades() {
        MerchantOffers offers = this.getOffers();
        ItemStack emerald = new ItemStack(Items.EMERALD);
        switch (this.getRole()) {
            case FORAGER -> {
                offer(offers, new ItemStack(Items.SWEET_BERRIES, 10), emerald.copy(), 16);
                offer(offers, new ItemStack(Items.BROWN_MUSHROOM, 8), emerald.copy(), 12);
                offer(offers, emerald.copy(), new ItemStack(ModItems.HEALING_SALVE.get(), 2), 12);
                offer(offers, emerald.copy(), new ItemStack(ModItems.SPIRIT_BLOOM.get(), 3), 12);
            }
            case SHAMAN -> {
                offer(offers, new ItemStack(Items.BONE, 6), emerald.copy(), 12);
                offer(offers, new ItemStack(Items.EMERALD, 2), new ItemStack(ModItems.PEACE_SOUP.get()), 8);
                offer(offers, new ItemStack(Items.EMERALD, 4), new ItemStack(Items.EXPERIENCE_BOTTLE, 3), 8);
                offers.add(new MerchantOffer(new ItemStack(Items.EMERALD, 8), new ItemStack(Items.GOLD_INGOT),
                        new ItemStack(ModItems.BROOCH.get()), 3, 10, 0.05F));
            }
            case HUNTER -> {
                offer(offers, new ItemStack(Items.LEATHER, 6), emerald.copy(), 12);
                offer(offers, emerald.copy(), new ItemStack(Items.ARROW, 12), 16);
                offer(offers, emerald.copy(), new ItemStack(Items.COOKED_PORKCHOP, 4), 12);
                offer(offers, new ItemStack(Items.EMERALD, 4), new ItemStack(Items.BOW), 6);
            }
            case WOODSMAN -> {
                offer(offers, new ItemStack(Items.OAK_LOG, 16), emerald.copy(), 16);
                offer(offers, emerald.copy(), new ItemStack(Items.STICK, 16), 16);
                offer(offers, new ItemStack(Items.EMERALD, 2), new ItemStack(Items.CAMPFIRE), 6);
                offer(offers, new ItemStack(Items.EMERALD, 6), new ItemStack(Items.IRON_AXE), 4);
            }
            case SHEPHERD -> {
                offer(offers, new ItemStack(Items.WHITE_WOOL, 12), emerald.copy(), 12);
                offer(offers, emerald.copy(), new ItemStack(Items.BONE, 8), 16);
                offer(offers, emerald.copy(), new ItemStack(Items.COOKED_MUTTON, 4), 12);
                offer(offers, new ItemStack(Items.EMERALD, 2), new ItemStack(Items.LEAD, 2), 8);
            }
            case HERMIT -> {
                offer(offers, new ItemStack(Items.RED_MUSHROOM, 6), emerald.copy(), 8);
                offer(offers, emerald.copy(), new ItemStack(Items.LANTERN), 8);
                offer(offers, new ItemStack(Items.EMERALD, 3), new ItemStack(Items.NAME_TAG), 4);
                offer(offers, new ItemStack(Items.EMERALD, 12), new ItemStack(ModItems.SPIRIT_WOLF_SPAWN_EGG.get()), 2);
            }
            case GUARD -> {
                offer(offers, new ItemStack(Items.IRON_INGOT, 6), emerald.copy(), 12);
                offer(offers, emerald.copy(), new ItemStack(Items.ARROW, 16), 16);
                offer(offers, new ItemStack(Items.EMERALD, 4), new ItemStack(ModItems.LEATHER_WOLF_ARMOR.get()), 3);
                offer(offers, new ItemStack(Items.EMERALD, 6), new ItemStack(ModItems.COPPER_WOLF_ARMOR.get()), 3);
                offer(offers, new ItemStack(Items.EMERALD, 9), new ItemStack(ModItems.IRON_WOLF_ARMOR.get()), 2);
                offer(offers, new ItemStack(Items.EMERALD, 14), new ItemStack(ModItems.GOLD_WOLF_ARMOR.get()), 2);
                offer(offers, new ItemStack(Items.EMERALD, 24), new ItemStack(ModItems.DIAMOND_WOLF_ARMOR.get()), 1);
            }
            case BAKER -> {
                offer(offers, new ItemStack(Items.WHEAT, 12), emerald.copy(), 16);
                offer(offers, new ItemStack(Items.SUGAR, 8), emerald.copy(), 12);
                offer(offers, emerald.copy(), new ItemStack(Items.BREAD, 8), 24);                          // daily bread
                offer(offers, new ItemStack(Items.EMERALD, 2), new ItemStack(ModItems.PAN_DE_PASCUA.get()), 16);   // Christmas fruit bread (a whole 6-slice loaf)
                offer(offers, emerald.copy(), new ItemStack(ModItems.GINGERBREAD_COOKIE.get(), 6), 16);
                offer(offers, new ItemStack(Items.EMERALD, 3), new ItemStack(Items.CAKE), 4);
            }
        }
    }

    private static void offer(MerchantOffers offers, ItemStack cost, ItemStack result, int maxUses) {
        offers.add(new MerchantOffer(cost, result, maxUses, 4, 0.05F));
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            int amount = 3 + this.random.nextInt(4);
            this.level().addFreshEntity(new ExperienceOrb(this.level(), this.getX(), this.getY() + 0.5D, this.getZ(), amount));
        }
    }

    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) { }
    @Override public boolean showProgressBar() { return false; }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return this.isWolfForm() ? SoundEvents.WOLF_PANT : SoundEvents.VILLAGER_YES;
    }

    // ---------------------------------------------------------------- misc
    @Override
    protected Component getTypeName() {
        return Lang.tr("role.wolfwalkers." + this.getRole().id());
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isWolfForm() ? SoundEvents.WOLF_AMBIENT : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return this.isWolfForm() ? SoundEvents.WOLF_HURT : SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return this.isWolfForm() ? SoundEvents.WOLF_DEATH : SoundEvents.VILLAGER_DEATH;
    }
}
