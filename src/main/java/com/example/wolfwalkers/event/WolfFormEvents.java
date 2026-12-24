package com.example.wolfwalkers.event;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.Personalities;
import com.example.wolfwalkers.registry.ModEffects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import com.example.wolfwalkers.util.WolfForm;
import com.example.wolfwalkers.util.WolfLook;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** All gameplay rules for wolf form: stealth, pack bonuses, taming, weaknesses. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class WolfFormEvents {
    /** Wounds above this share of max health count as superficial and heal fast in wolf form. */
    public static final float SUPERFICIAL = 0.4F;


    /** STEALTH: mobs notice a wolf from far less away; sneaking makes you nearly invisible to them. */
    @SubscribeEvent
    public static void onVisibility(LivingEvent.LivingVisibilityEvent event) {
        LivingEntity entity = event.getEntity();
        if (ModEffects.isWolf(entity)) {
            event.modifyVisibility(entity.isCrouching() ? 0.15D : 0.7D);
        }
    }

    /**
     * HITBOX SAFETY: actualizamos las dimensiones al comienzo del tick, tanto en servidor como en cliente.
     * Esto evita que el movimiento y las colisiones de ese tick se calculen con la caja humana después
     * de aplicar el efecto de transformación.
     */
    @SubscribeEvent
    public static void onPlayerTickStart(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;

        Player player = event.player;
        if (ModEffects.isWolf(player)) {
            WolfForm.ensureWolfSize(player);
        }
    }

    /** Night vision + PACK bonus, refreshed once per second on the server. */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.side.isClient()) return;
        Player player = event.player;
        if (!ModEffects.isWolf(player) || player.tickCount % 20 != 0) return;

        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));

        // FAST HEALING: superficial wounds (health at 40% or more) close quickly; deep wounds do not.
        float max = player.getMaxHealth();
        float hp = player.getHealth();
        if (hp < max && hp >= max * SUPERFICIAL && player.getFoodData().getFoodLevel() >= 6) {
            player.heal(1.0F);
            player.causeFoodExhaustion(0.25F);
            if (player.level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 0.4D, player.getZ(),
                        3, 0.25D, 0.2D, 0.25D, 0.0D);
            }
        }

        List<Wolf> wolves = player.level().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(12),
                w -> w.isAlive() && w.isOwnedBy(player));
        List<Player> packmates = player.level().getEntitiesOfClass(Player.class, player.getBoundingBox().inflate(12),
                p -> p != player && ModEffects.isWolf(p));

        int packSize = wolves.size() + packmates.size();
        if (packSize <= 0) return;

        int amplifier = Math.min(packSize / 2, 2); // Strength I..III
        MobEffectInstance strength = new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, amplifier, true, false, true);
        player.addEffect(strength);
        if (packSize >= 3) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
        }
        for (Wolf wolf : wolves) {
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, amplifier, true, false, false));
        }
    }

    /** Wolves land better than people. */
    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        LivingEntity entity = event.getEntity();
        if (ModEffects.isWolf(entity)) {
            Vec3 m = entity.getDeltaMovement();
            entity.setDeltaMovement(m.x * 1.1D, m.y * 1.3D, m.z * 1.1D);
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (ModEffects.isWolf(event.getEntity())) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.4F);
        }
    }

    /** WEAKNESS: iron weapons and iron golems hurt a wolf-walker 50% more. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!ModEffects.isWolf(event.getEntity())) return;
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
            event.setAmount(event.getAmount() * 0.75F);     // tougher against creeper blasts
        }
        Entity source = event.getSource().getEntity();
        if (source instanceof IronGolem) {
            event.setAmount(event.getAmount() * 1.5F);
        } else if (source instanceof LivingEntity attacker
                && attacker.getMainHandItem().getItem() instanceof TieredItem tiered
                && tiered.getTier() == Tiers.IRON) {
            event.setAmount(event.getAmount() * 1.5F);
        }
    }

    /**
     * PACK: in wolf form a wolf-walker understands every wolf (vanilla wolves, wild wolves, spirit wolves) as if
     * they spoke normally. With an empty hand:
     *   - right-click a calm wild wolf: it becomes your friend and greets you;
     *   - right-click a wolf that is not yours (angry, or tamed by someone else): you talk to it;
     *   - sneak + right-click any wolf: you talk to it (even your own, which otherwise would sit down);
     *   - writing in the chat makes the wolves and wolfwalkers nearby answer (see WolfChatEvents).
     */
    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (player.level().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!ModEffects.isWolf(player) || !player.getMainHandItem().isEmpty()) return;

        if (event.getTarget() instanceof Wolf wolf) {
            if (player.isShiftKeyDown()) {
                Personalities.wolfSays(player, wolf);
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            } else if (!wolf.isTame() && !wolf.isAngry()) {
                wolf.tame(player);
                wolf.setTarget(null);
                wolf.setOrderedToSit(false);
                wolf.level().broadcastEntityEvent(wolf, (byte) 7); // hearts
                Personalities.wolfSays(player, wolf);
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            } else if (!wolf.isOwnedBy(player)) {
                Personalities.wolfSays(player, wolf);
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
        }
    }

    /**
     * HITBOX: in wolf form the player is exactly as big as the wolf that is drawn (so what you see is what can be hit)
     * and the camera sits at wolf eye height. The client has to re-measure too: see WolfFormClient.onClientTick.
     */
    @SubscribeEvent
    public static void onSize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) return;
        Pose pose = event.getPose();
        if (pose != Pose.STANDING && pose != Pose.CROUCHING) return;
        boolean wolf;
        try {
            wolf = ModEffects.isWolf(player);
        } catch (NullPointerException e) {
            return; // the player is still being constructed, effects do not exist yet
        }
        if (!wolf) return;
        event.setNewSize(WolfForm.WOLF_SIZE);
        event.setNewEyeHeight(pose == Pose.CROUCHING ? WolfForm.WOLF_EYES_SNEAKING : WolfForm.WOLF_EYES);
    }

    /**
     * POSE FIX (camera dropping to the floor and slow movement in tight places). Vanilla decides between standing,
     * crouching and crawling by testing whether the HUMAN boxes (1.8, 1.5 and 0.6 tall) fit, and that test never goes
     * through EntityEvent.Size. So a wolf-walker (0.85 tall) in a passage lower than 1.8 blocks was forced into the
     * crouch pose (slow, camera lowered) and in one lower than 1.5 into the crawl pose (camera at 0.4), even though the
     * wolf fits perfectly well. Vanilla picks the pose at the end of the player's tick; right after it (this runs both
     * on the server and on the client, for every player) we replace a FORCED pose with the one the player really asked
     * for, as long as the wolf box fits there. Real swimming, gliding, sleeping, etc. are left alone.
     */
    @SubscribeEvent
    public static void onPlayerPose(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (ModEffects.isWolf(player)) {
            WolfForm.ensureWolfSize(player);   // red de seguridad: nunca hitbox humana en forma de lobo
        }
        Pose pose = player.getPose();
        if (pose != Pose.CROUCHING && pose != Pose.SWIMMING) return;
        if (player.isSwimming() || player.isSleeping() || player.isFallFlying() || player.isAutoSpinAttack()
                || player.isPassenger() || player.isSpectator()) return;
        if (!ModEffects.isWolf(player)) return;

        Pose wanted = player.isShiftKeyDown() && !player.getAbilities().flying ? Pose.CROUCHING : Pose.STANDING;
        if (pose == wanted) return;
        AABB wolfBox = WolfForm.WOLF_SIZE.makeBoundingBox(player.position()).deflate(1.0E-7D);
        if (player.level().noCollision(player, wolfBox)) {
            player.setPose(wanted);
        }
    }

    /**
     * HUMAN FORM NEEDS ROOM. Every way of losing the wolf-form effect (the brooch, milk, /effect clear, other mods)
     * goes through LivingEntity#removeEffect / removeAllEffects, which fire MobEffectEvent.Remove on the server before
     * anything changes. If the 0.6 x 1.8 human box does not fit where the player stands, the removal is cancelled, so
     * the player stays a wolf instead of being stuck inside blocks. WolfLook#set (which removes and re-adds the effect
     * in the same tick to change the look) runs inside WolfForm.withoutHumanGuard and is not affected.
     */
    @SubscribeEvent
    public static void onWolfFormRemove(MobEffectEvent.Remove event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getEffect() != ModEffects.WOLF_FORM.get()) return;
        if (WolfForm.blocksHumanForm(entity)) {
            event.setCanceled(true);
        }
    }

    /** PEACE SOUP: wolves will not pick you as a target while the effect lasts. */
    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Wolf
                && event.getNewTarget() instanceof Player player
                && ModEffects.hasPeace(player)
                && !com.example.wolfwalkers.village.WolfFury.isHunting(event.getEntity(), player)) {
            event.setNewTarget(null);
        }
    }

    /** Keep the chosen look after dying, and tell the client what it is on login. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag now = event.getEntity().getPersistentData();
        if (old.contains(WolfLook.COAT_KEY)) now.putInt(WolfLook.COAT_KEY, old.getInt(WolfLook.COAT_KEY));
        if (old.contains(WolfLook.EYES_KEY)) now.putInt(WolfLook.EYES_KEY, old.getInt(WolfLook.EYES_KEY));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WolfLook.set(player, WolfLook.coat(player), WolfLook.eyes(player)); // re-encodes a saved effect and syncs
            player.refreshDimensions(); // wolf form saved from a previous session
        }
    }
}
