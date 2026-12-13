package com.example.wolfwalkers.item;

import net.minecraft.world.item.DyeableLeatherItem;

/** The leather wolf armor: it can be dyed in the crafting grid like any leather armor. */
public class DyeableWolfArmorItem extends WolfArmorItem implements DyeableLeatherItem {
    public DyeableWolfArmorItem(WolfArmorTier tier) {
        super(tier);
    }
}
