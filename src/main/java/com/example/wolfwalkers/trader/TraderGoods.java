package com.example.wolfwalkers.trader;

import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * La mercancía de cada comerciante. Cada uno lleva unas pocas ofertas fijas (las que definen a su cultura) y tres o
 * cuatro más sacadas al azar de una reserva, así que dos comerciantes del mismo tipo no venden lo mismo.
 */
public final class TraderGoods {
    private TraderGoods() { }

    private static MerchantOffer offer(Item costItem, int cost, Item result, int count, int maxUses) {
        return new MerchantOffer(new ItemStack(costItem, cost), new ItemStack(result, count), maxUses, 6, 0.05F);
    }

    private static void fill(MerchantOffers offers, List<MerchantOffer> fixed, List<MerchantOffer> pool, int extra, RandomSource random) {
        offers.addAll(fixed);
        List<MerchantOffer> copy = new ArrayList<>(pool);
        Collections.shuffle(copy, new java.util.Random(random.nextLong()));
        for (int i = 0; i < Math.min(extra, copy.size()); i++) offers.add(copy.get(i));
    }

    /** El comerciante aldeano que viaja a las aldeas Wolfwalker: bienes de aldea, y el ajedrez de las dos culturas. */
    public static void villagerTrader(MerchantOffers offers, RandomSource random) {
        List<MerchantOffer> fixed = List.of(
                // el tablero de ajedrez: solo lo vende él
                new MerchantOffer(new ItemStack(Items.EMERALD, 24), new ItemStack(ModItems.CHESS_BOARD.get()), 1, 20, 0.0F),
                // lo que le interesa de la tierra de los lobos
                offer(ModItems.SPIRIT_BLOOM.get(), 3, Items.EMERALD, 1, 12),
                offer(ModItems.PAN_DE_PASCUA.get(), 1, Items.EMERALD, 2, 4));
        List<MerchantOffer> pool = List.of(
                offer(Items.EMERALD, 1, Items.BREAD, 6, 16),
                offer(Items.EMERALD, 2, Items.GOLDEN_CARROT, 3, 12),
                offer(Items.EMERALD, 3, Items.LEAD, 2, 8),
                offer(Items.EMERALD, 5, Items.NAME_TAG, 1, 4),
                offer(Items.EMERALD, 6, Items.BELL, 1, 2),
                offer(Items.EMERALD, 8, Items.SADDLE, 1, 2),
                offer(Items.EMERALD, 12, Items.SPYGLASS, 1, 2),
                offer(Items.EMERALD, 2, Items.LANTERN, 2, 8),
                offer(Items.WHEAT, 20, Items.EMERALD, 1, 12),
                offer(Items.PAPER, 24, Items.EMERALD, 1, 12),
                offer(Items.IRON_INGOT, 4, Items.EMERALD, 1, 12),
                offer(Items.WHITE_WOOL, 16, Items.EMERALD, 1, 8),
                offer(Items.STRING, 20, Items.EMERALD, 1, 8),
                offer(Items.COAL, 24, Items.EMERALD, 1, 8));
        fill(offers, fixed, pool, 4, random);
    }

    /** El comerciante Wolfwalker que viaja a las aldeas vanilla: cultura y objetos del mundo Wolfwalkers. */
    public static void wolfwalkerTrader(MerchantOffers offers, RandomSource random) {
        List<MerchantOffer> fixed = List.of(
                offer(Items.EMERALD, 2, ModItems.HEALING_SALVE.get(), 2, 12),
                offer(Items.EMERALD, 1, ModItems.SPIRIT_BLOOM.get(), 3, 12),
                offer(Items.BONE, 8, Items.EMERALD, 1, 12));
        List<MerchantOffer> pool = List.of(
                offer(Items.EMERALD, 3, ModItems.PEACE_SOUP.get(), 1, 6),
                offer(Items.EMERALD, 3, ModItems.STRAW_BED.get(), 1, 6),
                offer(Items.EMERALD, 1, ModItems.GINGERBREAD_COOKIE.get(), 6, 16),
                offer(Items.EMERALD, 3, ModItems.PAN_DE_PASCUA.get(), 1, 6),
                offer(Items.EMERALD, 6, ModItems.MOON_BOOK.get(), 1, 2),
                offer(Items.EMERALD, 5, ModItems.LEATHER_WOLF_ARMOR.get(), 1, 3),
                offer(Items.EMERALD, 8, ModItems.COPPER_WOLF_ARMOR.get(), 1, 2),
                offer(Items.EMERALD, 12, ModItems.IRON_WOLF_ARMOR.get(), 1, 2),
                offer(Items.EMERALD, 22, ModItems.MUSIC_DISC_TALES_BY_THE_HEARTH.get(), 1, 1),
                offer(Items.EMERALD, 22, ModItems.MUSIC_DISC_STONES_BENEATH_THE_BROOK.get(), 1, 1),
                offer(Items.EMERALD, 22, ModItems.MUSIC_DISC_BREATH_OF_THE_ANCIENT_GROVE.get(), 1, 1),
                offer(Items.LEATHER, 8, Items.EMERALD, 1, 12),
                offer(Items.BEEF, 10, Items.EMERALD, 1, 8),
                offer(Items.MUTTON, 10, Items.EMERALD, 1, 8),
                offer(Items.EMERALD, 2, Items.ARROW, 12, 12));
        fill(offers, fixed, pool, 4, random);
    }
}
