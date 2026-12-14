package com.example.wolfwalkers.event;

import com.example.wolfwalkers.util.Lang;
import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.item.WolfArmorItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

import java.util.List;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Putting wolf armor on a tamed wolf, taking it off with shears, and wearing it down when the wolf is hurt. */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public class WolfArmorEvents {

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getTarget() instanceof Wolf wolf)) return;
        Player player = event.getEntity();
        ItemStack held = player.getItemInHand(event.getHand());
        boolean armor = held.getItem() instanceof WolfArmorItem;
        boolean shears = held.getItem() instanceof ShearsItem;
        if (!armor && !shears) return;
        if (!wolf.isTame() || !wolf.isOwnedBy(player) || wolf.isBaby()) return;
        ItemStack worn = wolf.getItemBySlot(EquipmentSlot.CHEST);
        boolean wearing = worn.getItem() instanceof WolfArmorItem;
        if (shears && !wearing) return;

        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
        if (player.level().isClientSide) return;

        if (armor) {
            ItemStack placed = held.copy();
            placed.setCount(1);
            wolf.setItemSlot(EquipmentSlot.CHEST, placed);
            wolf.setDropChance(EquipmentSlot.CHEST, 2.0F);          // above 1.0 = always dropped, undamaged
            if (!player.getAbilities().instabuild) held.shrink(1);
            if (wearing) give(player, worn);                          // swapping: the old one comes back to you
            wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.ARMOR_EQUIP_GENERIC, SoundSource.NEUTRAL, 1.0F, 1.0F);
            player.displayClientMessage(Lang.tr("message.wolfwalkers.wolf_armor.equipped", wolf.getDisplayName()), true);
        } else {
            wolf.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            give(player, worn);
            held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(InteractionHand.MAIN_HAND));
            wolf.level().playSound(null, wolf.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 1.0F, 1.0F);
            player.displayClientMessage(Lang.tr("message.wolfwalkers.wolf_armor.removed", wolf.getDisplayName()), true);
        }
    }

    private static void give(Player player, ItemStack stack) {
        if (stack.isEmpty()) return;
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    /** The armor takes a quarter of the damage as wear (at least 1) and breaks when it runs out. */
    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof Wolf || entity instanceof WolfwalkerNpc)) return;
        ItemStack stack = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (!(stack.getItem() instanceof WolfArmorItem) || event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        int wear = Math.max(1, (int) (event.getAmount() / 4.0F));
        stack.hurtAndBreak(wear, entity, e -> e.broadcastBreakEvent(EquipmentSlot.CHEST));
    }

    /**
     * Mending. Vanilla only repairs what the player wears, and a wolf never touches an orb, so the player's experience mends the
     * wolves: when an orb is picked up and the player has no worn item that needs mending (vanilla takes care of those first), one
     * tamed wolf of theirs within 16 blocks that wears damaged Mending armor gets it repaired, 1 point of durability per point of
     * experience (vanilla gives 2 to the player's own gear). The experience itself still goes to the player.
     */
    @SubscribeEvent
    public static void onXpPickup(PlayerXpEvent.PickupXp event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (EnchantmentHelper.getRandomItemWith(Enchantments.MENDING, player, ItemStack::isDamaged) != null) return;   // null = nothing to mend
        ExperienceOrb orb = event.getOrb();
        List<Wolf> wolves = player.level().getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(16.0D),
                w -> w.isAlive() && w.isTame() && w.isOwnedBy(player) && needsMending(w.getItemBySlot(EquipmentSlot.CHEST)));
        if (wolves.isEmpty()) return;
        Wolf wolf = wolves.get(player.getRandom().nextInt(wolves.size()));
        ItemStack stack = wolf.getItemBySlot(EquipmentSlot.CHEST);
        int repaired = Math.min(orb.getValue(), stack.getDamageValue());
        stack.setDamageValue(stack.getDamageValue() - repaired);
    }

    private static boolean needsMending(ItemStack stack) {
        return stack.getItem() instanceof WolfArmorItem && stack.isDamaged()
                && EnchantmentHelper.getTagEnchantmentLevel(Enchantments.MENDING, stack) > 0;
    }
}
