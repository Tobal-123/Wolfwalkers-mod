package com.example.wolfwalkers.pack;

import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.pack.WolfPackData.Pack;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Wires the pack and needs systems into the game: AI goals, bookkeeping, protection, feeding, alerts, commands. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class PackEvents {

    // ------------------------------------------------------------------ goals & bookkeeping
    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Wolf wolf)) return;
        if (com.example.wolfwalkers.village.WolfFury.isSummoned(wolf)) return;   // fury wolves: no packs, no needs
        boolean has = wolf.goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.getGoal() instanceof PackWanderGoal);
        if (!has) {
            // vanilla "follow owner" is replaced by one that obeys orders (same parameters as vanilla)
            for (WrappedGoal g : new ArrayList<>(wolf.goalSelector.getAvailableGoals())) {
                if (g.getGoal() instanceof FollowOwnerGoal) wolf.goalSelector.removeGoal(g.getGoal());
            }
            wolf.goalSelector.addGoal(3, new RecoverGoal(wolf));
            wolf.goalSelector.addGoal(4, new GuidedGoal(wolf));
            wolf.goalSelector.addGoal(5, new SeekWaterGoal(wolf));
            wolf.goalSelector.addGoal(5, new SeekFoodGoal(wolf));
            wolf.goalSelector.addGoal(6, new OrderedFollowGoal(wolf));
            wolf.goalSelector.addGoal(6, new HomeWanderGoal(wolf));
            wolf.goalSelector.addGoal(6, new UseBedGoal(wolf));
            wolf.goalSelector.addGoal(6, new HearthRestGoal(wolf));
            wolf.goalSelector.addGoal(6, new PackRestGoal(wolf, true));
            wolf.goalSelector.addGoal(7, new PackRestGoal(wolf, false));
            wolf.goalSelector.addGoal(7, new PackWanderGoal(wolf));
        }
        WolfPackData.get(level).onJoin(wolf);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Wolf wolf)) return;
        WolfPackData data = WolfPackData.get(level);
        data.onLeave(wolf);
        if (wolf.getRemovalReason() != null && wolf.getRemovalReason().shouldDestroy()) {
            data.removeMember(wolf.getUUID());      // removed for good, not just unloaded with its chunk
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            if (event.getEntity() instanceof Wolf wolf) {
                if (wolf.isTame() && wolf.getOwnerUUID() != null) {
                    WolfPackData.get(level).recordFallen(wolf.getOwnerUUID(), wolf);   // the totem can call it back
                }
                WolfPackData.get(level).removeMember(wolf.getUUID());
            }
            // a successful hunt feeds the hunter, and shares with the pack
            if (event.getSource().getEntity() instanceof Wolf hunter && event.getEntity() instanceof Animal) {
                WolfNeeds.addHunger(hunter, 35);
                Pack pack = WolfPackData.get(level).packOf(hunter.getUUID());
                if (pack != null) {
                    for (Wolf mate : pack.loadedWolves()) {
                        if (mate != hunter && mate.distanceToSqr(hunter) < 144.0D) WolfNeeds.addHunger(mate, 15);
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        PackBrain.tick(level);
    }

    // ------------------------------------------------------------------ protection & alerts
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Wolf wolf) || !(wolf.level() instanceof ServerLevel level)) return;
        Entity source = event.getSource().getEntity();
        if (source instanceof LivingEntity attacker) {
            PackBrain.onMemberHurt(level, wolf, attacker);
        }
    }

    /** The wolf has just dropped to gravely wounded: tell the player and call the pack. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent event) {
        if (!(event.getEntity() instanceof Wolf wolf) || !(wolf.level() instanceof ServerLevel level)) return;
        float max = wolf.getMaxHealth();
        float after = wolf.getHealth() - event.getAmount();
        if (after > 0 && after <= max * WolfNeeds.WOUNDED && wolf.getHealth() > max * WolfNeeds.WOUNDED) {
            PackBrain.alertWounded(level, wolf);
        }
    }

    /** PROTECT: when a monster picks the owner or a packmate as target, the protecting wolves engage it. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)
                || !(mob.level() instanceof ServerLevel level)) return;
        LivingEntity victim = event.getNewTarget();
        Pack pack = null;
        if (victim instanceof Player player) {
            pack = WolfPackData.get(level).packOfOwner(player.getUUID());
        } else if (victim instanceof Wolf w && w.isTame()) {
            pack = WolfPackData.get(level).packOf(w.getUUID());
        }
        if (pack == null) return;
        for (Wolf wolf : pack.loadedWolves()) {
            if (wolf.isTame() && wolf.isAlive() && wolf.getTarget() == null && !wolf.isOrderedToSit()
                    && WolfOrder.of(wolf) == WolfOrder.PROTECT && !WolfNeeds.isWounded(wolf)
                    && wolf.distanceToSqr(mob) < 24.0D * 24.0D) {
                wolf.setTarget(mob);
            }
        }
    }

    // ------------------------------------------------------------------ giving water by hand
    /** Right-click your own tamed wolf with a water bucket or a water bottle: it drinks and its thirst bar goes up. */
    @SubscribeEvent
    public static void onGiveWater(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Wolf wolf) || !wolf.isTame() || !wolf.isOwnedBy(player)) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        boolean bucket = stack.is(net.minecraft.world.item.Items.WATER_BUCKET);
        boolean bottle = stack.is(net.minecraft.world.item.Items.POTION)
                && net.minecraft.world.item.alchemy.PotionUtils.getPotion(stack) == net.minecraft.world.item.alchemy.Potions.WATER;
        if (!bucket && !bottle) return;
        if (WolfNeeds.thirst(wolf) >= 95) return;
        WolfNeeds.addThirst(wolf, bucket ? 70.0F : 40.0F);
        if (bottle && !player.getAbilities().instabuild) {
            stack.shrink(1);
            ItemStack empty = new ItemStack(net.minecraft.world.item.Items.GLASS_BOTTLE);
            if (!player.getInventory().add(empty)) player.drop(empty, false);
        }
        wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.8F, 1.2F);
        if (wolf.level() instanceof ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, wolf.getX(), wolf.getEyeY(), wolf.getZ(), 8, 0.2D, 0.1D, 0.2D, 0.02D);
            com.example.wolfwalkers.totem.WolfBinding.snapshot(sl, wolf);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------ feeding
    /** Feeding a tamed wolf its meat now also feeds its hunger. Only intercepts when it is actually hungry. */
    @SubscribeEvent
    public static void onFeed(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getTarget() instanceof Wolf wolf) || !wolf.isTame() || !wolf.isOwnedBy(player)) return;
        ItemStack stack = player.getItemInHand(event.getHand());
        if (stack.isEmpty() || !wolf.isFood(stack) || WolfNeeds.hunger(wolf) >= 90) return;   // otherwise vanilla (breeding)
        FoodProperties props = stack.getFoodProperties(wolf);
        int nutrition = props == null ? 2 : props.getNutrition();
        WolfNeeds.addHunger(wolf, nutrition * 5.0F);
        wolf.heal(nutrition);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.8F, 1.0F);
        wolf.level().broadcastEntityEvent(wolf, (byte) 7);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------ the Pack Staff
    @SubscribeEvent
    public static void onStaffBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof com.example.wolfwalkers.item.PackStaffItem)
                || !(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof com.example.wolfwalkers.totem.PackTotemBlock)) return;
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player
                && event.getLevel().getBlockEntity(event.getPos()) instanceof com.example.wolfwalkers.totem.PackTotemBlockEntity be) {
            com.example.wolfwalkers.item.PackStaffItem.useOnTotem(player, stack, event.getPos(), be);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);      // the totem menu does not open: the staff attunes
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onStaffWolf(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof Wolf wolf)) return;
        ItemStack stack = event.getEntity().getMainHandItem();
        if (!(stack.getItem() instanceof com.example.wolfwalkers.item.PackStaffItem)) return;
        if (event.getEntity() instanceof ServerPlayer player) {
            com.example.wolfwalkers.item.PackStaffItem.useOnWolf(player, stack, wolf);
        }
        event.setCancellationResult(InteractionResult.SUCCESS);      // the wolf does not sit down: the staff binds it
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------ menu
    /**
     * Right-click an empty hand on your own tamed wolf: opens its menu (sitting is the "stay" button there).
     * Sneak + right-click keeps the vanilla behaviour (sit / stand), and wolf-form talking is untouched.
     */
    @SubscribeEvent
    public static void onOpenMenu(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;
        if (!(event.getTarget() instanceof Wolf wolf) || !wolf.isTame() || !wolf.isOwnedBy(player)) return;
        Pack pack = WolfPackData.get(player.serverLevel()).packOf(wolf.getUUID());
        com.example.wolfwalkers.network.ModNetwork.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                com.example.wolfwalkers.network.WolfMenuDataPacket.of(wolf, pack));
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    // ------------------------------------------------------------------ commands
    private static final String[] ORDERS = Arrays.stream(WolfOrder.values()).map(o -> o.name().toLowerCase()).toArray(String[]::new);

    private static List<Wolf> ownedNearby(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(16.0D),
                w -> w.isAlive() && w.isOwnedBy(player));
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var d = event.getDispatcher();

        // /wolfpack : packs of this dimension (operators; for testing)
        d.register(Commands.literal("wolfpack").requires(src -> src.hasPermission(2)).executes(ctx -> {
            ServerLevel level = ctx.getSource().getLevel();
            WolfPackData data = WolfPackData.get(level);
            long now = level.getGameTime();
            ctx.getSource().sendSuccess(() -> Lang.tr("command.wolfwalkers.pack.summary",
                    data.packs().size(), data.looseCount()), false);
            for (Pack pack : data.packs()) {
                ctx.getSource().sendSuccess(() -> Lang.tr("command.wolfwalkers.pack.entry",
                        pack.id.toString().substring(0, 8), pack.size(), pack.loadedCount(),
                        pack.owner == null ? "wild" : "tamed", pack.isResting(now) ? "resting" : "active",
                        pack.territory.getX(), pack.territory.getY(), pack.territory.getZ()), false);
            }
            return Command.SINGLE_SUCCESS;
        }));

        // /wolforder <follow|stay|protect|wander|return> : orders every wolf of yours within 16 blocks
        d.register(Commands.literal("wolforder").then(Commands.argument("order", StringArgumentType.word())
                .suggests((c, b) -> SharedSuggestionProvider.suggest(ORDERS, b))
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    String name = StringArgumentType.getString(ctx, "order").toUpperCase();
                    WolfOrder order;
                    try {
                        order = WolfOrder.valueOf(name);
                    } catch (IllegalArgumentException e) {
                        ctx.getSource().sendFailure(Lang.tr("command.wolfwalkers.order.unknown", name.toLowerCase()));
                        return 0;
                    }
                    List<Wolf> wolves = ownedNearby(player);
                    for (Wolf w : wolves) WolfOrder.apply(w, order);
                    ctx.getSource().sendSuccess(() -> Lang.tr("command.wolfwalkers.order.done",
                            wolves.size(), order.name().toLowerCase()), false);
                    return wolves.size();
                })));

        // /wolfstatus : needs of your wolves within 16 blocks
        d.register(Commands.literal("wolfstatus").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            List<Wolf> wolves = ownedNearby(player);
            CommandSourceStack src = ctx.getSource();
            if (wolves.isEmpty()) {
                src.sendSuccess(() -> Lang.tr("command.wolfwalkers.status.none"), false);
                return 0;
            }
            WolfPackData data = WolfPackData.get(player.serverLevel());
            for (Wolf w : wolves) {
                Pack pack = data.packOf(w.getUUID());
                src.sendSuccess(() -> Lang.tr("command.wolfwalkers.status.entry", w.getDisplayName(),
                        Math.round(w.getHealth()), Math.round(w.getMaxHealth()), WolfNeeds.hunger(w), WolfNeeds.thirst(w),
                        WolfNeeds.energy(w), WolfNeeds.company(w), WolfOrder.of(w).name().toLowerCase(),
                        pack == null ? "-" : pack.size() + ""), false);
            }
            return wolves.size();
        }));
    }
}
