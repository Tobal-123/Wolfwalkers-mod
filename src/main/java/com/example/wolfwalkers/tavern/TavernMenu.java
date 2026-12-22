package com.example.wolfwalkers.tavern;

import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.entity.WolfwalkerRole;
import com.example.wolfwalkers.registry.ModBlocks;
import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * La carta y las llaves del tabernero (el carnicero en la taberna aldeana, la panadera en la Wolfwalker). Se completa
 * justo antes de comerciar, así que también llega a las tabernas generadas con versiones anteriores.
 *
 * Farmer's Delight es opcional: sus objetos se buscan por nombre en el registro y solo si el mod está cargado.
 */
public final class TavernMenu {
    private static final String RESTOCK_DAY = "WwTavernRestock";
    private static final String FARMERS = "farmersdelight";

    private TavernMenu() { }

    public static void prepare(ServerLevel level, AbstractVillager villager) {
        if (!TavernResidents.isResident(villager)) return;
        MerchantOffers offers = villager.getOffers();
        // si se quitó un mod, sus ofertas guardadas quedan vacías: se retiran
        offers.removeIf(o -> o.getResult().isEmpty() || o.getBaseCostA().isEmpty());

        // sin IA no hay reposición vanilla: se repone una vez al día
        CompoundTag data = villager.getPersistentData();
        long today = level.getDayTime() / 24000L;
        if (!data.contains(RESTOCK_DAY) || data.getLong(RESTOCK_DAY) != today) {
            data.putLong(RESTOCK_DAY, today);
            offers.forEach(MerchantOffer::resetUses);
        }

        if (villager instanceof Villager v && v.getVillagerData().getProfession() == VillagerProfession.BUTCHER) {
            villagerMenu(level, v, offers);
        } else if (villager instanceof WolfwalkerNpc npc && npc.getRole() == WolfwalkerRole.BAKER) {
            wolfMenu(level, npc, offers);
        }
    }

    private static void villagerMenu(ServerLevel level, AbstractVillager keeper, MerchantOffers offers) {
        // llaves solo si la taberna tiene ese tipo de habitación (las antiguas no tienen)
        if (hasRoom(level, keeper.blockPosition(), true)) key(offers, Items.EMERALD, 4, ModItems.TAVERN_KEY_FINE.get());
        if (hasRoom(level, keeper.blockPosition(), false)) key(offers, Items.EMERALD, 1, ModItems.TAVERN_KEY.get());
        add(offers, 1, Items.BAKED_POTATO, 5, 12);
        add(offers, 1, Items.PUMPKIN_PIE, 3, 8);
        add(offers, 2, Items.RABBIT_STEW, 1, 4);
        farmers(offers, "apple_cider", 2, 8);
        farmers(offers, "hot_cocoa", 2, 8);
        farmers(offers, "beef_stew", 3, 6);
        farmers(offers, "vegetable_soup", 2, 6);
        farmers(offers, "apple_pie_slice", 1, 12);
    }

    private static void wolfMenu(ServerLevel level, AbstractVillager keeper, MerchantOffers offers) {
        if (hasRoom(level, keeper.blockPosition(), false)) key(offers, Items.IRON_INGOT, 4, ModItems.TAVERN_KEY.get());
        add(offers, 1, Items.MUSHROOM_STEW, 1, 8);
        add(offers, 1, Items.COOKED_SALMON, 3, 8);
        add(offers, 1, Items.COOKED_RABBIT, 3, 8);
        farmers(offers, "melon_juice", 1, 8);
        farmers(offers, "fish_stew", 2, 6);
        farmers(offers, "chicken_soup", 2, 6);
        farmers(offers, "barbecue_stick", 1, 10);
    }

    private static boolean hasRoom(ServerLevel level, BlockPos around, boolean fine) {
        for (BlockPos p : BlockPos.betweenClosed(around.offset(-16, -2, -16), around.offset(16, 1, 16))) {
            BlockState state = level.getBlockState(p);
            if (state.is(ModBlocks.TAVERN_ROOM_FLOOR.get()) && state.getValue(TavernRoomFloorBlock.FINE) == fine) return true;
        }
        return false;
    }

    private static void key(MerchantOffers offers, Item money, int price, Item key) {
        offer(offers, new ItemStack(money, price), new ItemStack(key), 6);
    }

    private static void add(MerchantOffers offers, int emeralds, Item food, int count, int maxUses) {
        offer(offers, new ItemStack(Items.EMERALD, emeralds), new ItemStack(food, count), maxUses);
    }

    private static void farmers(MerchantOffers offers, String name, int emeralds, int maxUses) {
        if (!ModList.get().isLoaded(FARMERS)) return;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(FARMERS, name));
        if (item == null || item == Items.AIR) return;       // otra versión del mod sin ese objeto
        add(offers, emeralds, item, 1, maxUses);
    }

    private static void offer(MerchantOffers offers, ItemStack cost, ItemStack result, int maxUses) {
        if (offers.stream().anyMatch(o -> o.getResult().is(result.getItem()) && o.getBaseCostA().is(cost.getItem()))) return;
        offers.add(new MerchantOffer(cost, result, maxUses, 2, 0.05F));
    }
}
