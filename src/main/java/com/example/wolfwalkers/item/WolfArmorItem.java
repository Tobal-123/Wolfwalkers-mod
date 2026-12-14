package com.example.wolfwalkers.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Armor for wolves. It lives in the wolf's chest equipment slot (so it is saved, synced and dropped by vanilla code)
 * and gives the wolf its armor attributes through the normal equipment-modifier mechanism.
 * Equip: right-click your tamed wolf with it. Remove: right-click with shears (see WolfArmorEvents).
 */
public class WolfArmorItem extends Item {
    private static final UUID MODIFIER_ID = UUID.fromString("c1a7e9d4-6b25-4f3a-8d1e-7a90b4c2f613");

    private final WolfArmorTier tier;
    private final Multimap<Attribute, AttributeModifier> modifiers;

    public WolfArmorItem(WolfArmorTier tier) {
        super(properties(tier));
        this.tier = tier;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ARMOR, new AttributeModifier(MODIFIER_ID, "Wolf armor",
                tier.armor(), AttributeModifier.Operation.ADDITION));
        if (tier.toughness() > 0.0F) {
            builder.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(MODIFIER_ID, "Wolf armor toughness",
                    tier.toughness(), AttributeModifier.Operation.ADDITION));
        }
        if (tier.knockbackResistance() > 0.0F) {
            builder.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(MODIFIER_ID, "Wolf armor knockback resistance",
                    tier.knockbackResistance(), AttributeModifier.Operation.ADDITION));
        }
        this.modifiers = builder.build();
    }

    private static Item.Properties properties(WolfArmorTier tier) {
        Item.Properties props = new Item.Properties().durability(tier.durability()).rarity(tier.rarity());
        return tier.fireResistant() ? props.fireResistant() : props;
    }

    public WolfArmorTier tier() { return tier; }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.CHEST ? this.modifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return repair.is(this.tier.repairItem());
    }

    /** Enchantability of the tier. It has to be above 0 for the enchanting table to accept the armor. */
    @Override
    public int getEnchantmentValue() {
        return this.tier.enchantability();
    }

    /**
     * Wolf armor is not an ArmorItem, so vanilla's enchantment categories would reject it. Forge asks the item itself (enchanting
     * table, anvil with books, ...), so here it accepts what a chestplate takes: protection (all four kinds), thorns, unbreaking,
     * mending and the curse of vanishing. Helmet, boots and leggings enchantments (respiration, feather falling, ...) are left out,
     * and the vanilla incompatibilities (protections among themselves) still apply because they live in the enchantment.
     */
    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        EnchantmentCategory category = enchantment.category;
        return category == EnchantmentCategory.ARMOR || category == EnchantmentCategory.ARMOR_CHEST
                || category == EnchantmentCategory.BREAKABLE || category == EnchantmentCategory.VANISHABLE;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.wolfwalkers.wolf_armor.stat", this.tier.armor())
                .withStyle(ChatFormatting.BLUE));
        lines.add(Component.translatable("tooltip.wolfwalkers.wolf_armor.hint").withStyle(ChatFormatting.GRAY));
    }
}
