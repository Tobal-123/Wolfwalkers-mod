package com.example.wolfwalkers.village;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WildWolf;
import com.example.wolfwalkers.registry.ModEffects;
import com.example.wolfwalkers.registry.ModEntities;
import com.example.wolfwalkers.util.Lang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * "Furia de lobos": a wolf community (a WILD or CAVE wolfwalker village, never a vanilla village nor a ruin) whose
 * standing for the player falls to {@link VillageStanding#HATED_AT} or lower turns all its wolves against them.
 *
 *  - The untamed wolves around join the hunt, and new ones are summoned so there are always at least {@link #MIN_PACK}.
 *  - Every hunter the player (or the player's own wolf) kills brings {@link #PER_KILL} more, up to {@link #MAX_WOLVES}
 *    hunting at once.
 *  - It only ends when the player dies. Summoned wolves then vanish and the natural ones calm down.
 *  - After that death the village does not rage again, so the player can make amends with favours. It can only happen
 *    again if the standing recovers above the threshold and falls once more, or if the player hurts its people again.
 *
 * The active fury is saved on the player (leaving and rejoining does not end it). Summoned wolves are never kept in the
 * world: they are removed on logout and summoned again on return.
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class WolfFury {
    public static final int MAX_WOLVES = 30;
    private static final int MIN_PACK = 4;
    private static final int PER_KILL = 2;
    private static final double DRAFT_RANGE = 32.0D;
    private static final double LOSE_RANGE = 40.0D;

    private static final String STATE = "WwFury";            // on the player, lost on death
    private static final String SPENT = "WwFurySpent";       // on the player, in the data that survives death
    private static final String SUMMONED = "WwFuryWolf";     // on a summoned wolf: the hunted player's UUID
    private static final String DRAFTED = "WwFuryDraft";     // on a natural wolf that joined: the same
    private static final UUID SPEED_ID = UUID.fromString("3f0b7c52-8a1d-4d6e-b7a9-0c5e2f914a63");
    private static final UUID RANGE_ID = UUID.fromString("a92d4e18-5c63-4f0a-9b7e-61d3c8f2a540");

    /** Hunted player -> its hunters (runtime only). */
    private static final Map<UUID, Map<UUID, Wolf>> PACKS = new HashMap<>();

    private WolfFury() { }

    public static boolean isActive(Player player) {
        return player.getPersistentData().contains(STATE, Tag.TAG_COMPOUND);
    }

    public static boolean isSummoned(Entity entity) {
        return entity.getPersistentData().hasUUID(SUMMONED);
    }

    /** Is this wolf hunting this player? (Peace Soup does not stop a furious community.) */
    public static boolean isHunting(Entity wolf, Player player) {
        CompoundTag data = wolf.getPersistentData();
        String key = data.hasUUID(SUMMONED) ? SUMMONED : data.hasUUID(DRAFTED) ? DRAFTED : null;
        return key != null && data.getUUID(key).equals(player.getUUID()) && isActive(player);
    }

    // ---------------------------------------------------------------- start and end
    private static ListTag spent(ServerPlayer player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG, Tag.TAG_COMPOUND)) root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag kept = root.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(SPENT, Tag.TAG_LIST)) kept.put(SPENT, new ListTag());
        return kept.getList(SPENT, Tag.TAG_STRING);
    }

    private static String id(ServerLevel level, String village) {
        return level.dimension().location() + "|" + village;
    }

    /** The player wronged this community again: a fury that was already paid for may start once more. */
    public static void provoke(ServerPlayer player, ServerLevel level, BlockPos pos) {
        String id = id(level, VillageStanding.villageKey(level, pos));
        spent(player).removeIf(t -> t.getAsString().equals(id));
    }

    private static void check(ServerPlayer player, ServerLevel level) {
        Long village = VillageKeeper.wolfVillageAt(level, player.blockPosition());
        if (village == null) return;
        String key = "v" + village;
        String id = id(level, key);
        int standing = VillageStanding.get(level).value(player.getUUID(), key, level.getGameTime());
        if (!VillageStanding.isHated(standing)) {
            spent(player).removeIf(t -> t.getAsString().equals(id));
            return;
        }
        if (spent(player).stream().anyMatch(t -> t.getAsString().equals(id))) return;
        CompoundTag state = new CompoundTag();
        state.putString("Id", id);
        state.putString("Dim", level.dimension().location().toString());
        player.getPersistentData().put(STATE, state);
        player.sendSystemMessage(Lang.tr("fury.wolfwalkers.start").withStyle(ChatFormatting.DARK_RED));
        howl(level, player);
    }

    private static void end(ServerPlayer player) {
        CompoundTag state = player.getPersistentData().getCompound(STATE);
        spent(player).add(StringTag.valueOf(state.getString("Id")));
        standDown(player.getUUID());
        player.getPersistentData().remove(STATE);
        player.removeEffect(ModEffects.WOLF_FURY.get());
    }

    /** Every hunter lets go: the summoned ones vanish, the natural ones calm down. */
    private static void standDown(UUID player) {
        Map<UUID, Wolf> pack = PACKS.remove(player);
        if (pack == null) return;
        for (Wolf wolf : new ArrayList<>(pack.values())) release(wolf);
    }

    private static void release(Wolf wolf) {
        if (isSummoned(wolf)) {
            if (wolf.level() instanceof ServerLevel level) {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, wolf.getX(), wolf.getY() + 0.4D, wolf.getZ(),
                        8, 0.2D, 0.2D, 0.2D, 0.02D);
            }
            wolf.discard();
            return;
        }
        wolf.getPersistentData().remove(DRAFTED);
        for (WrappedGoal goal : new ArrayList<>(wolf.goalSelector.getAvailableGoals())) {
            if (goal.getGoal() instanceof SurroundGoal) wolf.goalSelector.removeGoal(goal.getGoal());
        }
        boost(wolf, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.0D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        boost(wolf, Attributes.FOLLOW_RANGE, RANGE_ID, 0.0D, AttributeModifier.Operation.ADDITION);
        wolf.setTarget(null);
        wolf.stopBeingAngry();
    }

    private static void boost(Wolf wolf, Attribute attribute, UUID id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = wolf.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0.0D) instance.addTransientModifier(new AttributeModifier(id, "Wolf fury", amount, operation));
    }

    private static void enlist(Wolf wolf, Map<UUID, Wolf> pack) {
        boost(wolf, Attributes.MOVEMENT_SPEED, SPEED_ID, 0.15D, AttributeModifier.Operation.MULTIPLY_TOTAL);
        boost(wolf, Attributes.FOLLOW_RANGE, RANGE_ID, 48.0D, AttributeModifier.Operation.ADDITION);
        wolf.goalSelector.addGoal(4, new SurroundGoal(wolf, pack.size()));
        pack.put(wolf.getUUID(), wolf);
    }

    // ---------------------------------------------------------------- twice a second
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 10 != 4 || !player.isAlive()) return;
        ServerLevel level = player.serverLevel();
        boolean safe = player.isCreative() || player.isSpectator();
        if (!isActive(player)) {
            if (safe) return;
            check(player, level);
            if (!isActive(player)) return;
        }
        if (!player.hasEffect(ModEffects.WOLF_FURY.get())) {      // milk or /effect do not get you out of this
            MobEffectInstance fury = new MobEffectInstance(ModEffects.WOLF_FURY.get(), MobEffectInstance.INFINITE_DURATION,
                    0, false, true, true);
            fury.setCurativeItems(new ArrayList<>());
            player.addEffect(fury);
        }
        CompoundTag state = player.getPersistentData().getCompound(STATE);
        if (safe || !state.getString("Dim").equals(level.dimension().location().toString())) {
            standDown(player.getUUID());          // no wolves here; they are back when the player is
            return;
        }
        hunt(player, level, state);
    }

    private static void hunt(ServerPlayer player, ServerLevel level, CompoundTag state) {
        Map<UUID, Wolf> pack = PACKS.computeIfAbsent(player.getUUID(), k -> new LinkedHashMap<>());

        for (Wolf wolf : new ArrayList<>(pack.values())) {
            if (wolf.isRemoved() || !wolf.isAlive() || wolf.level() != level || wolf.isTame()) {
                pack.remove(wolf.getUUID());
                if (!wolf.isRemoved() && wolf.isAlive()) release(wolf);
            } else if (wolf.distanceToSqr(player) > LOSE_RANGE * LOSE_RANGE) {
                BlockPos spot = isSummoned(wolf) ? findSpot(level, player, wolf) : null;
                if (spot != null) {
                    wolf.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, wolf.getYRot(), 0.0F);
                    wolf.getNavigation().stop();
                } else if (!isSummoned(wolf)) {
                    pack.remove(wolf.getUUID());
                    release(wolf);
                }
            }
        }

        for (Wolf wolf : level.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(DRAFT_RANGE, 12.0D, DRAFT_RANGE),
                w -> w.isAlive() && !w.isTame() && !w.isBaby() && !w.isNoAi() && !isSummoned(w) && !pack.containsKey(w.getUUID()))) {
            if (pack.size() >= MAX_WOLVES) break;
            CompoundTag data = wolf.getPersistentData();
            if (data.hasUUID(DRAFTED) && !data.getUUID(DRAFTED).equals(player.getUUID())) continue;   // hunting someone else
            data.putUUID(DRAFTED, player.getUUID());
            enlist(wolf, pack);
        }

        int owed = state.getInt("Owed");
        while (pack.size() < MAX_WOLVES && (owed > 0 || pack.size() < MIN_PACK)) {
            if (!summon(player, level, pack)) break;          // no room right now: try again later
            if (owed > 0) owed--;
        }
        state.putInt("Owed", pack.size() >= MAX_WOLVES ? 0 : owed);

        for (Wolf wolf : pack.values()) {
            wolf.setOrderedToSit(false);
            wolf.setInSittingPose(false);
            wolf.setPersistentAngerTarget(player.getUUID());
            wolf.setRemainingPersistentAngerTime(600);
            wolf.setTarget(player);
        }
    }

    private static boolean summon(ServerPlayer player, ServerLevel level, Map<UUID, Wolf> pack) {
        WildWolf wolf = ModEntities.WILD_WOLF.get().create(level);
        if (wolf == null) return false;
        BlockPos spot = findSpot(level, player, wolf);
        if (spot == null) return false;
        wolf.moveTo(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D, level.random.nextFloat() * 360.0F, 0.0F);
        wolf.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null, null);
        wolf.setEyes(4);                        // red (see WolfEyes.IDS)
        wolf.getPersistentData().putUUID(SUMMONED, player.getUUID());
        enlist(wolf, pack);                    // before joining the world, so the join check lets it in
        if (!level.addFreshEntity(wolf)) {
            pack.remove(wolf.getUUID());
            return false;
        }
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.ANGRY_VILLAGER, wolf.getX(), wolf.getY() + 0.8D, wolf.getZ(),
                3, 0.3D, 0.2D, 0.3D, 0.0D);
        return true;
    }

    /** A free floor near the player: 10-18 blocks away, or closer when a cave leaves no room. */
    private static BlockPos findSpot(ServerLevel level, ServerPlayer player, Wolf wolf) {
        RandomSource random = level.random;
        for (int attempt = 0; attempt < 32; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2.0D;
            double radius = attempt < 20 ? 10.0D + random.nextDouble() * 8.0D : 4.0D + random.nextDouble() * 6.0D;
            int x = (int) Math.floor(player.getX() + Math.cos(angle) * radius);
            int z = (int) Math.floor(player.getZ() + Math.sin(angle) * radius);
            for (int dy = 6; dy >= -8; dy--) {
                BlockPos pos = new BlockPos(x, player.getBlockY() + dy, z);
                if (!level.hasChunkAt(pos)) break;
                if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
                if (!level.getFluidState(pos).isEmpty()) continue;
                wolf.moveTo(x + 0.5D, pos.getY(), z + 0.5D, 0.0F, 0.0F);
                if (level.noCollision(wolf)) return pos;
            }
        }
        return null;
    }

    private static void howl(ServerLevel level, ServerPlayer player) {
        level.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 2.0F, 0.7F);
    }

    // ---------------------------------------------------------------- deaths
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (isActive(player)) end(player);
            return;
        }
        if (!(event.getEntity() instanceof Wolf wolf) || !(wolf.level() instanceof ServerLevel level)) return;
        Entity source = event.getSource().getEntity();
        ServerPlayer killer = source instanceof ServerPlayer p ? p
                : source instanceof Wolf pet && pet.getOwner() instanceof ServerPlayer owner ? owner : null;
        if (killer == null || !isHunting(wolf, killer)) return;
        Map<UUID, Wolf> pack = PACKS.get(killer.getUUID());
        if (pack == null || pack.remove(wolf.getUUID()) == null) return;
        CompoundTag state = killer.getPersistentData().getCompound(STATE);
        state.putInt("Owed", state.getInt("Owed") + PER_KILL);
        killer.displayClientMessage(Lang.tr("fury.wolfwalkers.more").withStyle(ChatFormatting.RED), true);
        howl(level, killer);
    }

    /** Summoned wolves give nothing: the multiplication must not become a farm. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (isSummoned(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        if (isSummoned(event.getEntity())) event.setCanceled(true);
    }

    /** No befriending, taming or breeding a wolf in the middle of the hunt. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || !(event.getTarget() instanceof Wolf wolf)) return;
        if (isHunting(wolf, event.getEntity())) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- loading and leaving
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Wolf wolf)) return;
        CompoundTag data = wolf.getPersistentData();
        if (data.hasUUID(SUMMONED)) {
            Map<UUID, Wolf> pack = PACKS.get(data.getUUID(SUMMONED));
            if (pack == null || pack.get(wolf.getUUID()) != wolf) event.setCanceled(true);   // a leftover: it vanishes
        } else if (data.hasUUID(DRAFTED)) {
            // a natural wolf saved in the middle of a hunt: it is calm again until the hunt drafts it anew
            calmIfOver(wolf, data.getUUID(DRAFTED));
        }
    }

    private static void calmIfOver(Wolf wolf, UUID hunted) {
        var server = ServerLifecycleHooks.getCurrentServer();
        ServerPlayer player = server == null ? null : server.getPlayerList().getPlayer(hunted);
        if (player == null || !isActive(player)) {
            wolf.getPersistentData().remove(DRAFTED);
            wolf.stopBeingAngry();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        standDown(event.getEntity().getUUID());
    }

    public static void clearAll() { PACKS.clear(); }

    // ---------------------------------------------------------------- coordination
    /** Each hunter runs to its own side of the player, so the pack closes a circle instead of queueing in a line. */
    private static final class SurroundGoal extends Goal {
        private final Wolf wolf;
        private final double angle;

        SurroundGoal(Wolf wolf, int index) {
            this.wolf = wolf;
            this.angle = index * 2.399963D;          // golden angle: any number of wolves spreads evenly
            this.setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!(this.wolf.getTarget() instanceof Player target)) return false;
            double distance = this.wolf.distanceToSqr(target);
            return distance > 25.0D && distance < 400.0D;
        }

        @Override
        public void tick() {
            if (this.wolf.getTarget() == null || this.wolf.tickCount % 5 != 0) return;
            var target = this.wolf.getTarget();
            this.wolf.getNavigation().moveTo(target.getX() + Math.cos(this.angle) * 3.0D, target.getY(),
                    target.getZ() + Math.sin(this.angle) * 3.0D, 1.25D);
        }
    }
}
