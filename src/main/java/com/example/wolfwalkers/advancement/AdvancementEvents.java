package com.example.wolfwalkers.advancement;

import com.example.wolfwalkers.WolfwalkersMod;
import com.example.wolfwalkers.entity.WolfwalkerNpc;
import com.example.wolfwalkers.registry.ModBlocks;
import com.example.wolfwalkers.registry.ModItems;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Feeds the mod's advancement triggers from the events that already exist in the game. It adds no mechanic of its own.
 * (The raid, reputation and staff triggers are fired from WolfwalkerRaid, ReputationEvents and WolfGuide.)
 */
@Mod.EventBusSubscriber(modid = WolfwalkersMod.MODID)
public final class AdvancementEvents {
    private static final ResourceLocation TOTEM_ADVANCEMENT = new ResourceLocation(WolfwalkersMod.MODID, "alpha_omega");

    private AdvancementEvents() { }

    // ---------------------------------------------------------------- 1. killing a wolfwalker
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof WolfwalkerNpc)) return;
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            ModTriggers.KILLED_WOLFWALKER.trigger(player);
        }
    }

    // ---------------------------------------------------------------- 4 and 5. crafting
    @SubscribeEvent
    public static void onCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Item item = event.getCrafting().getItem();
        if (item == ModItems.PACK_STAFF.get() || item == ModItems.BROOCH.get()) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id != null) ModTriggers.CRAFTED.trigger(player, id);
        }
    }

    // ---------------------------------------------------------------- 6. the totem ritual
    /** The totem was placed: look at the structure a tick later, when the block is surely in the world. */
    @SubscribeEvent
    public static void onTotemPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!event.getPlacedBlock().is(ModBlocks.PACK_TOTEM.get())) return;
        BlockPos pos = event.getPos().immutable();
        MinecraftServer server = level.getServer();
        server.tell(new TickTask(server.getTickCount() + 1, () -> checkRitual(player, level, pos)));
    }

    /** The totem was already there (the water or the brick came later): touching it checks the structure again. */
    @SubscribeEvent
    public static void onTotemUsed(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.getBlockState(event.getPos()).is(ModBlocks.PACK_TOTEM.get())) return;
        checkRitual(player, level, event.getPos());
    }

    private static void checkRitual(ServerPlayer player, ServerLevel level, BlockPos totem) {
        if (!player.isAlive() || has(player, TOTEM_ADVANCEMENT)) return;
        if (!level.getBlockState(totem).is(ModBlocks.PACK_TOTEM.get())) return;
        if (TotemRitual.isBuilt(level, totem)) ModTriggers.TOTEM_RITUAL.trigger(player);
    }

    private static boolean has(ServerPlayer player, ResourceLocation id) {
        Advancement advancement = player.server.getAdvancements().getAdvancement(id);
        return advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone();
    }
}
