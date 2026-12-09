package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.util.Season;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, WolfwalkersMod.MODID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.wolfwalkers"))
                    .icon(() -> new ItemStack(ModItems.BROOCH.get()))
                    .displayItems((params, out) -> {
                        out.accept(ModItems.BROOCH.get());
                        out.accept(ModItems.HEALING_SALVE.get());
                        out.accept(ModItems.SPIRIT_BLOOM.get());
                        out.accept(ModItems.PEACE_SOUP.get());
                        if (Season.isChristmas()) {
                            out.accept(ModItems.CANDY_CANE.get());
                            out.accept(ModItems.GINGERBREAD_WOLF.get());
                            out.accept(ModItems.GIFT_BOX.get());
                            out.accept(ModItems.PAN_DE_PASCUA.get());
                            out.accept(ModItems.BAUBLE_RED.get());
                            out.accept(ModItems.BAUBLE_GOLD.get());
                            out.accept(ModItems.BAUBLE_BLUE.get());
                            out.accept(ModItems.CHRISTMAS_CANDLES.get());
                            out.accept(ModItems.CHRISTMAS_GARLAND.get());
                            out.accept(ModItems.STOCKING_RED.get());
                            out.accept(ModItems.STOCKING_GREEN.get());
                            out.accept(ModItems.NUTCRACKER.get());
                            out.accept(ModItems.WOODEN_HORSE.get());
                            out.accept(ModItems.WOODEN_TRAIN.get());
                            out.accept(ModItems.WOODEN_BLOCKS.get());
                        }
                        out.accept(ModItems.WILD_WOLF_SPAWN_EGG.get());
                        out.accept(ModItems.WOLFWALKER_SPAWN_EGG.get());
                        out.accept(ModItems.SPIRIT_WOLF_SPAWN_EGG.get());
                    })
                    .build());
}
