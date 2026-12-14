package com.example.wolfwalkers.item;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;

import java.util.function.Supplier;

/** The six wolf armors. Values are for a wolf (8 hearts of health at most), so a few points go a long way. */
public enum WolfArmorTier {
    LEATHER("leather", 3, 0.0F, 0.0F, 80, 15, () -> Items.LEATHER, Rarity.COMMON, false),
    COPPER("copper", 4, 0.0F, 0.0F, 120, 8, () -> Items.COPPER_INGOT, Rarity.COMMON, false),
    IRON("iron", 6, 0.0F, 0.0F, 170, 9, () -> Items.IRON_INGOT, Rarity.COMMON, false),
    GOLD("gold", 5, 1.0F, 0.0F, 110, 25, () -> Items.GOLD_INGOT, Rarity.UNCOMMON, false),
    DIAMOND("diamond", 9, 2.0F, 0.0F, 360, 10, () -> Items.DIAMOND, Rarity.RARE, false),
    NETHERITE("netherite", 11, 3.0F, 0.15F, 480, 15, () -> Items.NETHERITE_INGOT, Rarity.EPIC, true);

    private final String id;
    private final int armor;
    private final float toughness;
    private final float knockbackResistance;
    private final int durability;
    private final int enchantability;
    private final Supplier<Item> repairItem;
    private final Rarity rarity;
    private final boolean fireResistant;
    private final ResourceLocation texture;
    private final ResourceLocation overlay;

    WolfArmorTier(String id, int armor, float toughness, float knockbackResistance, int durability,
                  int enchantability, Supplier<Item> repairItem, Rarity rarity, boolean fireResistant) {
        this.id = id;
        this.armor = armor;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
        this.durability = durability;
        this.enchantability = enchantability;
        this.repairItem = repairItem;
        this.rarity = rarity;
        this.fireResistant = fireResistant;
        this.texture = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf_armor/" + id + ".png");
        this.overlay = new ResourceLocation(WolfwalkersMod.MODID, "textures/entity/wolf_armor/" + id + "_overlay.png");
    }

    public String id() { return id; }
    public int armor() { return armor; }
    public float toughness() { return toughness; }
    public float knockbackResistance() { return knockbackResistance; }
    public int durability() { return durability; }
    /** Like vanilla armor: how good the enchantments from an enchanting table get (gold is the best, copper the worst). */
    public int enchantability() { return enchantability; }
    public Item repairItem() { return repairItem.get(); }
    public Rarity rarity() { return rarity; }
    public boolean fireResistant() { return fireResistant; }
    public ResourceLocation texture() { return texture; }
    /** Only leather has an undyed layer (fur trim, belts); the others have none. */
    public ResourceLocation overlay() { return overlay; }
    public boolean dyeable() { return this == LEATHER; }
}
