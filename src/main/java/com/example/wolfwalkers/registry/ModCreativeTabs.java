package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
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
                        out.accept(ModItems.MOON_BOOK.get());
                        out.accept(ModItems.BROOCH.get());
                        out.accept(ModItems.HEALING_SALVE.get());
                        out.accept(ModItems.SPIRIT_BLOOM.get());
                        out.accept(ModItems.PEACE_SOUP.get());
                        out.accept(ModItems.GINGERBREAD_COOKIE.get());
                        out.accept(ModItems.PAN_DE_PASCUA.get());
                        out.accept(ModItems.WILD_WOLF_SPAWN_EGG.get());
                        out.accept(ModItems.WOLFWALKER_SPAWN_EGG.get());
                        out.accept(ModItems.SPIRIT_WOLF_SPAWN_EGG.get());
                        out.accept(ModItems.DISC_STONES_BENEATH_THE_BROOK.get());
                        out.accept(ModItems.DISC_TALES_BY_THE_HEARTH.get());
                        out.accept(ModItems.DISC_BREATH_OF_THE_ANCIENT_GROVE.get());
                    })
                    .build());
}
