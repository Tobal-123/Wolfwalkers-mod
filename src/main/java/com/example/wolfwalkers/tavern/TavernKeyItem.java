package com.example.wolfwalkers.tavern;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** El vale de una noche: se usa en la puerta o la cama de una habitación de su categoría y se gasta. */
public class TavernKeyItem extends Item {
    private final boolean fine;

    public TavernKeyItem(boolean fine, Properties properties) {
        super(properties);
        this.fine = fine;
    }

    public boolean fine() { return fine; }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.wolfwalkers.tavern_key").withStyle(ChatFormatting.GRAY));
    }
}
