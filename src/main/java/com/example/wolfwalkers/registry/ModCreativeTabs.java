package com.example.wolfwalkers.registry;

import com.example.wolfwalkers.WolfwalkersMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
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
                        out.accept(ModItems.CHESS_BOARD.get());
                        out.accept(ModItems.TAVERN_KEY.get());
                        out.accept(ModItems.TAVERN_KEY_FINE.get());
                        out.accept(ModItems.PACK_TOTEM.get());
                        out.accept(ModItems.STRAW_BED.get());
                        out.accept(ModItems.PACK_STAFF.get());
                        out.accept(ModItems.WILD_WOLF_SPAWN_EGG.get());
                        out.accept(ModItems.GOOSE_SPAWN_EGG.get());
                        out.accept(ModItems.WOLFWALKER_SPAWN_EGG.get());
                        out.accept(ModItems.SPIRIT_WOLF_SPAWN_EGG.get());
                        out.accept(ModItems.WOLF_HUNTER_SPAWN_EGG.get());
                        out.accept(ModItems.TRAVELING_VILLAGER_SPAWN_EGG.get());
                        out.accept(ModItems.WOLFWALKER_TRADER_SPAWN_EGG.get());
                        out.accept(guardEgg());
                        out.accept(ModItems.LEATHER_WOLF_ARMOR.get());
                        out.accept(ModItems.COPPER_WOLF_ARMOR.get());
                        out.accept(ModItems.IRON_WOLF_ARMOR.get());
                        out.accept(ModItems.GOLD_WOLF_ARMOR.get());
                        out.accept(ModItems.DIAMOND_WOLF_ARMOR.get());
                        out.accept(ModItems.NETHERITE_WOLF_ARMOR.get());
                        out.accept(ModItems.MUSIC_DISC_STONES_BENEATH_THE_BROOK.get());
                        out.accept(ModItems.MUSIC_DISC_TALES_BY_THE_HEARTH.get());
                        out.accept(ModItems.MUSIC_DISC_BREATH_OF_THE_ANCIENT_GROVE.get());
                        com.example.wolfwalkers.christmas.ChristmasContent.TAB.forEach(item -> out.accept(item.get()));
                    })
                    .build());

    /** A wolfwalker spawn egg that always hatches a guard (the role travels in the egg's EntityTag). */
    private static ItemStack guardEgg() {
        ItemStack egg = new ItemStack(ModItems.WOLFWALKER_SPAWN_EGG.get());
        CompoundTag entity = new CompoundTag();
        entity.putInt("Role", com.example.wolfwalkers.entity.WolfwalkerRole.GUARD.ordinal());
        egg.getOrCreateTag().put("EntityTag", entity);
        egg.setHoverName(Component.translatable("item.wolfwalkers.wolfwalker_guard_spawn_egg")
                .withStyle(style -> style.withItalic(false)));
        return egg;
    }
}
