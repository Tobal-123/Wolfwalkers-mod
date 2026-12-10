package com.example.wolfwalkers.entity;

import com.example.wolfwalkers.client.NpcMenuScreen;
import com.example.wolfwalkers.registry.ModEffects;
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A wild villager. By day it is a person; at night it turns into a wolf (a wolfwalker).
 * You can trade with it, and talk to it (sneak + right-click), in either form, as a human or as a wolf.
 */
public class WolfwalkerNpc extends AbstractVillager {
    private static final EntityDataAccessor<Integer> ROLE =
            SynchedEntityData.defineId(WolfwalkerNpc.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> WOLF_FORM =
            SynchedEntityData.defineId(WolfwalkerNpc.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDimensions WOLF_DIMENSIONS = EntityDimensions.scalable(0.6F, 0.7F);
    private static final UUID WOLF_HEALTH_ID = UUID.fromString("0c8e4f7b-3a21-4d5e-9f60-b2a1d7c3e805");
    private static final UUID WOLF_SPEED_ID = UUID.fromString("5b3f8e1a-2c7d-4a96-b1e0-9d4c6a7f2e11");

    @Nullable
    private BlockPos home;

    public WolfwalkerNpc(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        if (this.getNavigation() instanceof GroundPathNavigation navigation) {
            navigation.setCanOpenDoors(true);
        }
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 24.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 0.55D));
        this.goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3D, true));
        this.goalSelector.addGoal(4, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 0.45D));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.4D));
        this.goalSelector.addGoal(9, new InteractGoal(this, Player.class, 3.0F, 1.0F));
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Mob.class, 8.0F));
        this.goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        // Only as wolves: defend the village from monsters.
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 20, true, false,
                target -> this.isWolfForm()));
    }

    // ---------------------------------------------------------------- data
    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ROLE, 0);
        this.entityData.define(WOLF_FORM, false);
    }

    public WolfwalkerRole getRole() { return WolfwalkerRole.byId(this.entityData.get(ROLE)); }
    public void setRole(WolfwalkerRole role) { this.entityData.set(ROLE, role.ordinal()); }
    public boolean isWolfForm() { return this.entityData.get(WOLF_FORM); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (WOLF_FORM.equals(key)) {
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.isWolfForm() ? WOLF_DIMENSIONS : super.getDimensions(pose);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", this.entityData.get(ROLE));
        tag.putBoolean("WolfForm", this.isWolfForm());
        if (this.home != null) {
            tag.putInt("HomeX", this.home.getX());
            tag.putInt("HomeY", this.home.getY());
            tag.putInt("HomeZ", this.home.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Role")) {
            this.entityData.set(ROLE, Math.floorMod(tag.getInt("Role"), WolfwalkerRole.COUNT));
        }
        this.applyForm(tag.getBoolean("WolfForm"));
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
            this.setRole(WolfwalkerRole.byId(this.random.nextInt(WolfwalkerRole.COUNT)));
        }
        this.home = this.blockPosition();
        this.restrictTo(this.home, 28);
        this.applyForm(isNightNow());
        this.setHealth(this.getMaxHealth());
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return null;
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
        // wolves are tougher: +10 max health (saved with the entity, so a reload does not lose it)
        AttributeInstance health = this.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            boolean has = health.getModifier(WOLF_HEALTH_ID) != null;
            if (wolf && !has) {
                health.addPermanentModifier(new AttributeModifier(WOLF_HEALTH_ID, "Wolfwalker health",
                        10.0D, AttributeModifier.Operation.ADDITION));
            } else if (!wolf && has) {
                health.removeModifier(WOLF_HEALTH_ID);
                if (this.getHealth() > this.getMaxHealth()) this.setHealth(this.getMaxHealth());
            }
        }
        this.refreshDimensions();
    }

    private void transform(boolean wolf) {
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
            for (MerchantOffer offer : this.getOffers()) {
                offer.resetUses(); // goods are restocked every dawn
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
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
        if (this.tickCount % 20 == 0 && !this.isTrading()) {
            boolean night = isNightNow();
            if (night != this.isWolfForm()) {
                this.transform(night);
            }
        }
    }

    // ---------------------------------------------------------------- talking & trading
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof SpawnEggItem || !this.isAlive() || this.isTrading() || this.isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide) {
            if (!player.isShiftKeyDown()) {
                // right-click opens a small menu: Talk or Trade (sneak + right-click still talks directly)
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NpcMenuScreen.open(this));
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            this.talk(player);
        }
        return InteractionResult.CONSUME;
    }

    /** Called by the menu (through NpcActionPacket) when the player picks "Trade". */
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

    /** What is said depends on this villager's form, your form, and its job. */
    public void talk(Player player) {
        boolean npcWolf = this.isWolfForm();
        boolean playerWolf = ModEffects.isWolf(player);
        Component line;
        if (this.random.nextInt(3) == 0) {
            line = Component.translatable("dialogue.wolfwalkers.role." + this.getRole().id()
                    + (npcWolf ? ".wolf" : ".human"));
        } else {
            String combo = (npcWolf ? "w" : "h") + (playerWolf ? "w" : "h");
            line = Component.translatable("dialogue.wolfwalkers." + combo + "." + this.random.nextInt(4));
        }
        player.sendSystemMessage(Component.literal("<").append(this.getDisplayName()).append("> ").append(line));
        SoundEvent sound = this.getAmbientSound();
        if (sound != null) {
            this.playSound(sound, 1.0F, this.getVoicePitch());
        }
    }

    /** Wolf-form players get better prices: wolfwalkers trust their own kind. */
    private void applyDiscounts(Player player) {
        boolean wolf = ModEffects.isWolf(player);
        for (MerchantOffer offer : this.getOffers()) {
            offer.resetSpecialPriceDiff();
            if (wolf) {
                offer.addToSpecialPriceDiff(-Math.max(1, offer.getBaseCostA().getCount() / 4));
            }
        }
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
            case BAKER -> {
                offer(offers, new ItemStack(Items.WHEAT, 12), emerald.copy(), 16);
                offer(offers, emerald.copy(), new ItemStack(Items.BREAD, 6), 16);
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
        return Component.translatable("role.wolfwalkers." + this.getRole().id());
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
