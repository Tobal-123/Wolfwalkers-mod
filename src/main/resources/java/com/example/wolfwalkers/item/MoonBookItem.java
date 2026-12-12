package com.example.wolfwalkers.item;

import com.example.wolfwalkers.client.MoonBookScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** "The Book of the Moon": the guide to the mod. Right-click to read it. Craft: bone + book. */
public class MoonBookItem extends Item {
    public MoonBookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> MoonBookScreen::open);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
